package com.example.ui.screens.friends

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.ContactsContract
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.FriendActivityNotification
import com.example.R
import com.example.StudyVerseFriendNotificationBus
import com.example.calling.CallMediaType
import com.example.calling.CallSessionDoc
import com.example.core.media.ChatMediaKind
import com.example.core.media.CloudinaryMediaUploader
import com.example.core.media.MediaUploadResult
import com.example.core.media.MediaValidationHelper
import com.example.core.media.MediaValidationResult
import com.example.core.model.AuthSessionState
import com.example.core.model.ChatMessageDoc
import com.example.core.model.ChatThemePreset
import com.example.core.model.ConversationDoc
import com.example.core.model.FriendRequestDoc
import com.example.core.model.PRESENCE_ACTIVE_WINDOW_MS
import com.example.core.model.PublicUserDirectory
import com.example.core.model.ThemePreference
import com.example.core.model.USER_NOTE_EXPIRY_MS
import com.example.core.model.USER_NOTE_MAX_CHARS
import com.example.core.model.UserNoteDoc
import com.example.core.model.deterministicPairId
import com.example.core.model.updateConversationChatThemeInFirestore
import com.example.core.security.ChatLockManager
import com.example.data.repository.FriendsAndChatRepository
import com.example.data.repository.UserProfileRepository
import com.example.data.repository.copyPickedUriToAppCacheFile
import com.example.data.repository.isMissedOrCancelledCallStatus
import com.example.notifications.StoryDeepLinkBus
import com.example.ui.components.EmptyModuleStateCard
import com.example.ui.components.ServiceStatusNoticeCard
import com.example.ui.components.StatusPill
import com.example.ui.screens.profile.SnapchatMyProfileSheet
import com.example.ui.theme.StudyVerseTheme
import com.example.ui.viewmodel.FriendsInboxUiState
import com.example.ui.viewmodel.FriendsViewModel
import com.example.ui.viewmodel.HomeUiState
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val SnapWhite = Color(0xFFFFFFFF)
private val SnapOffWhite = Color(0xFFF9FAFB)
private val SnapLightGray = Color(0xFFF2F3F5)
private val SnapHairline = Color(0xFFE5E7EB)
private val SnapRowDivider = Color(0xFFF1F2F4)
private val SnapCharcoal = Color(0xFF16181C)
private val SnapMutedText = Color(0xFF6B7280)
private val SnapRed = Color(0xFFF23C57)
private val SnapBlue = Color(0xFF0FADFF)
private val SnapYellow = Color(0xFFFFFC00)
private val SnapOnlineGreen = Color(0xFF10B981)
private val SnapStreakAmber = Color(0xFFF59E0B)
private val SnapCallTeal = Color(0xFF0891B2)
private val SnapActiveTabDark = Color(0xFF111827)

internal const val ACTIVITY_RETENTION_WINDOW_MS: Long = 24L * 60L * 60L * 1000L

internal data class InboxCallDisplay(
    val label: String,
    val isMissedStyle: Boolean,
    val isVideo: Boolean,
    val callTimeMs: Long
)

private enum class NotificationActivityTab(val label: String) {
    ALL("All"),
    REQUESTS("Requests"),
    CALLS("Calls"),
    OTHER("Other")
}

private enum class ChatLockSecurityMode(val prefValue: String) {
    /** Mode A: Separate 4-digit StudyVerse App PIN ONLY (device screen lock & fingerprint never unlock). */
    PIN_ONLY("pin_only"),
    /** Mode B: Device Fingerprint (pure biometric, no phone screen-PIN fallback) + 4-digit App PIN. */
    BIOMETRIC_PLUS_PIN("biometric_plus_pin")
}

private const val CHAT_LOCK_MODE_PREFS = "studyverse_chat_lock_mode_prefs"
private const val KEY_CHAT_LOCK_MODE = "chat_lock_security_mode"
private const val NOTIF_DISMISSED_PREFS_PREFIX = "studyverse_activity_dismissed_"
private const val KEY_DISMISSED_IDS = "dismissed_activity_ids"
private const val KEY_CLEARED_BEFORE_MS = "cleared_before_ms"

private fun readChatLockMode(context: Context): ChatLockSecurityMode {
    val raw = context.applicationContext
        .getSharedPreferences(CHAT_LOCK_MODE_PREFS, Context.MODE_PRIVATE)
        .getString(KEY_CHAT_LOCK_MODE, ChatLockSecurityMode.PIN_ONLY.prefValue)
    return if (raw == ChatLockSecurityMode.BIOMETRIC_PLUS_PIN.prefValue) {
        ChatLockSecurityMode.BIOMETRIC_PLUS_PIN
    } else {
        ChatLockSecurityMode.PIN_ONLY
    }
}

private fun saveChatLockMode(context: Context, mode: ChatLockSecurityMode) {
    context.applicationContext
        .getSharedPreferences(CHAT_LOCK_MODE_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_CHAT_LOCK_MODE, mode.prefValue)
        .apply()
}

private fun canAuthenticatePureBiometric(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
        BiometricManager.BIOMETRIC_SUCCESS
}

private fun authenticatePureBiometricOnly(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onUsePinInstead: () -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED -> Unit
                    else -> onUsePinInstead()
                }
            }
        }
    )
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        .setNegativeButtonText("Use 4-Digit PIN")
        .build()
    runCatching {
        prompt.authenticate(promptInfo)
    }.onFailure {
        onUsePinInstead()
    }
}

private fun readDismissedActivityIds(context: Context, uid: String): Set<String> {
    if (uid.isBlank()) return emptySet()
    val prefs = context.applicationContext
        .getSharedPreferences("$NOTIF_DISMISSED_PREFS_PREFIX$uid", Context.MODE_PRIVATE)
    return prefs.getStringSet(KEY_DISMISSED_IDS, emptySet())?.toSet().orEmpty()
}

private fun readActivityClearedBeforeMs(context: Context, uid: String): Long {
    if (uid.isBlank()) return 0L
    val prefs = context.applicationContext
        .getSharedPreferences("$NOTIF_DISMISSED_PREFS_PREFIX$uid", Context.MODE_PRIVATE)
    return prefs.getLong(KEY_CLEARED_BEFORE_MS, 0L)
}

private fun saveDismissedActivityIds(context: Context, uid: String, ids: Set<String>) {
    if (uid.isBlank()) return
    context.applicationContext
        .getSharedPreferences("$NOTIF_DISMISSED_PREFS_PREFIX$uid", Context.MODE_PRIVATE)
        .edit()
        .putStringSet(KEY_DISMISSED_IDS, ids.take(400).toSet())
        .apply()
}

private fun saveActivityClearedBeforeMs(context: Context, uid: String, clearedAtMs: Long) {
    if (uid.isBlank()) return
    context.applicationContext
        .getSharedPreferences("$NOTIF_DISMISSED_PREFS_PREFIX$uid", Context.MODE_PRIVATE)
        .edit()
        .putLong(KEY_CLEARED_BEFORE_MS, clearedAtMs)
        .apply()
}

private fun matchesInboxPeerQuery(
    displayName: String,
    username: String,
    extraText: String,
    phoneContacts: List<DevicePhoneContact>,
    rawQuery: String,
    strippedAtQuery: String,
    queryDigits: String
): Boolean {
    if (rawQuery.isBlank()) return true
    val lowerName = displayName.lowercase(Locale.getDefault())
    val lowerUser = username.lowercase(Locale.getDefault())
    val lowerExtra = extraText.lowercase(Locale.getDefault())
    if (lowerName.contains(rawQuery) ||
        (strippedAtQuery.isNotBlank() && (lowerName.contains(strippedAtQuery) || lowerUser.contains(strippedAtQuery))) ||
        lowerExtra.contains(rawQuery)
    ) {
        return true
    }
    if (queryDigits.length >= 3) {
        val nameDigits = displayName.filter { it.isDigit() }
        val userDigits = username.filter { it.isDigit() }
        if (nameDigits.contains(queryDigits) || userDigits.contains(queryDigits)) {
            return true
        }
        if (phoneContacts.isNotEmpty()) {
            val peerNameTokens = lowerName.split(Regex("\\s+")).filter { it.length >= 3 }
            return phoneContacts.any { contact ->
                val contactDigits = contact.phoneNumber.filter { it.isDigit() }
                if (!contactDigits.contains(queryDigits)) {
                    false
                } else {
                    val contactLower = contact.displayName.lowercase(Locale.getDefault())
                    val contactTokens = contactLower.split(Regex("\\s+")).filter { it.length >= 3 }
                    (lowerName.isNotBlank() && (contactLower.contains(lowerName) || lowerName.contains(contactLower))) ||
                        (lowerUser.isNotBlank() && contactLower.contains(lowerUser)) ||
                        (peerNameTokens.isNotEmpty() && peerNameTokens.any { token -> token in contactTokens })
                }
            }
        }
    }
    return false
}

internal fun resolveInboxCallDisplay(
    call: CallSessionDoc?,
    lastMessageMs: Long
): InboxCallDisplay? {
    if (call == null) return null
    val callMs = (call.updatedAt ?: call.createdAt)?.toDate()?.time ?: 0L
    if (callMs <= 0L || callMs <= lastMessageMs) return null
    val isVideo = call.resolveMediaType() == CallMediaType.VIDEO
    val isMissedStyle = isMissedOrCancelledCallStatus(call.status) ||
        call.status == CallSessionDoc.STATUS_DECLINED
    val label = when {
        isMissedStyle && isVideo -> "Missed Video Call"
        isMissedStyle -> "Missed Audio Call"
        isVideo -> "Video Call"
        else -> "Audio Call"
    }
    return InboxCallDisplay(
        label = label,
        isMissedStyle = isMissedStyle,
        isVideo = isVideo,
        callTimeMs = callMs
    )
}

internal fun filterTimestampWithin24Hours(
    timestampMs: Long?,
    nowMs: Long = System.currentTimeMillis()
): Boolean {
    if (timestampMs == null || timestampMs <= 0L) return false
    return (nowMs - timestampMs) <= ACTIVITY_RETENTION_WINDOW_MS
}

internal fun filterRecentCalls24h(
    calls: List<CallSessionDoc>,
    nowMs: Long = System.currentTimeMillis()
): List<CallSessionDoc> = calls.filter { call ->
    call.status != CallSessionDoc.STATUS_CALLING &&
        call.status != CallSessionDoc.STATUS_RINGING &&
        filterTimestampWithin24Hours((call.updatedAt ?: call.createdAt)?.toDate()?.time, nowMs)
}

internal fun filterRecentConversations24h(
    conversations: List<ConversationDoc>,
    nowMs: Long = System.currentTimeMillis()
): List<ConversationDoc> = conversations.filter { convo ->
    filterTimestampWithin24Hours((convo.lastMessageAt ?: convo.updatedAt)?.toDate()?.time, nowMs)
}

internal fun filterRecentAcceptedRequests24h(
    requests: List<FriendRequestDoc>,
    nowMs: Long = System.currentTimeMillis()
): List<FriendRequestDoc> = requests.filter { req ->
    filterTimestampWithin24Hours((req.updatedAt ?: req.createdAt)?.toDate()?.time, nowMs)
}

internal fun resolveCallActivityStatusLabel(
    call: CallSessionDoc,
    currentUserId: String
): String {
    return when {
        isMissedOrCancelledCallStatus(call.status) -> "Missed"
        call.status == CallSessionDoc.STATUS_DECLINED -> "Declined"
        call.callerUid == currentUserId -> "Outgoing"
        else -> "Incoming"
    }
}

internal fun formatCallDurationLabel(call: CallSessionDoc): String {
    if (isMissedOrCancelledCallStatus(call.status) ||
        call.status == CallSessionDoc.STATUS_DECLINED ||
        call.status == CallSessionDoc.STATUS_CALLING ||
        call.status == CallSessionDoc.STATUS_RINGING
    ) {
        return "00:00 (Unanswered)"
    }
    val startMs = call.createdAt?.toDate()?.time
    val endMs = call.updatedAt?.toDate()?.time
    if (startMs != null && endMs != null && endMs > startMs) {
        val totalSeconds = ((endMs - startMs) / 1_000L).coerceAtLeast(0L)
        return String.format(Locale.US, "%02d:%02d", totalSeconds / 60L, totalSeconds % 60L)
    }
    return "00:00"
}

private data class DevicePhoneContact(
    val id: String,
    val displayName: String,
    val phoneNumber: String
)

private enum class SnapRowStatusKind {
    NEW_CHAT,
    RECEIVED,
    DELIVERED,
    TAP_TO_CHAT,
    BLOCKED
}

private enum class PinDialogMode {
    CREATE,
    VERIFY
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

private suspend fun loadDevicePhoneContacts(context: Context): List<DevicePhoneContact> = withContext(Dispatchers.IO) {
    val result = mutableListOf<DevicePhoneContact>()
    val seenKeys = HashSet<String>()
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER
    )
    runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && result.size < 60) {
                val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                val number = if (numberIdx >= 0) cursor.getString(numberIdx)?.trim().orEmpty() else ""
                if (name.isBlank() || number.isBlank()) continue
                val normalizedNumber = number.replace(Regex("[^0-9+]"), "")
                val dedupeKey = "${name.lowercase(Locale.getDefault())}_$normalizedNumber"
                if (!seenKeys.add(dedupeKey)) continue
                result.add(
                    DevicePhoneContact(
                        id = id.ifBlank { "${result.size}_$normalizedNumber" },
                        displayName = name,
                        phoneNumber = number
                    )
                )
            }
        }
    }
    result
}

private fun launchStudyVerseInviteShareSheet(
    context: Context,
    recipientName: String? = null,
    inviterUsername: String? = null
) {
    val handleText = inviterUsername?.takeIf { it.isNotBlank() }?.let { " (@$it)" }.orEmpty()
    val greeting = recipientName?.takeIf { it.isNotBlank() }?.let { "Hey $it! " }.orEmpty()
    val message = "${greeting}Join me on StudyVerse$handleText for AI doubt solving, exam reels, and live study group chats. Install StudyVerse and add me as a friend!"
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Join me on StudyVerse")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Invite via WhatsApp, SMS, or Apps"))
}

private fun formatRelativeSnapTime(timestampMs: Long?): String {
    if (timestampMs == null || timestampMs <= 0L) return ""
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1L -> "now"
        minutes < 60L -> "${minutes}m"
        hours < 24L -> "${hours}h"
        days < 7L -> "${days}d"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMs))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsInboxScreen(
    sessionState: AuthSessionState,
    userProfileRepository: UserProfileRepository,
    friendsChatRepository: FriendsAndChatRepository,
    onNavigateBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onStartCallBack: (String, CallMediaType) -> Unit = { convoId, _ -> onOpenConversation(convoId) },
    homeUiState: HomeUiState = HomeUiState(sessionState = sessionState),
    themePreference: ThemePreference = ThemePreference.DARK,
    onThemePreferenceChange: (ThemePreference) -> Unit = {},
    onToggleNotifyWithChatPreview: () -> Unit = {},
    onUpdateProfileAndPrivacy: (
        displayName: String,
        username: String,
        showOnlineStatus: Boolean,
        showLastSeen: Boolean,
        allowFriendRequests: Boolean,
        bio: String?,
        photoUrl: String?,
        coverPhotoUrl: String?
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onClearProfileMessage: () -> Unit = {},
    onSignOut: (Context) -> Unit = {},
    modifier: Modifier = Modifier
) {
    when (sessionState) {
        AuthSessionState.Unauthenticated -> {
            UnauthenticatedFriendsGate(
                onNavigateBack = onNavigateBack,
                onOpenAuth = onOpenAuth,
                modifier = modifier
            )
        }

        is AuthSessionState.Authenticated -> {
            key(sessionState.uid) {
                val friendsViewModel: FriendsViewModel = viewModel(
                    key = sessionState.uid,
                    factory = FriendsViewModel.factory(
                        currentUserId = sessionState.uid,
                        userProfileRepository = userProfileRepository,
                        friendsChatRepository = friendsChatRepository
                    )
                )
                val uiState by friendsViewModel.inboxUiState.collectAsStateWithLifecycle()
                val inboxLifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(inboxLifecycleOwner, friendsViewModel) {
                    friendsViewModel.setActiveConversation(null)
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            friendsViewModel.setActiveConversation(null)
                        }
                    }
                    inboxLifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        inboxLifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                AuthenticatedFriendsInboxContent(
                    uiState = uiState,
                    homeUiState = homeUiState,
                    friendsChatRepository = friendsChatRepository,
                    themePreference = themePreference,
                    onThemePreferenceChange = onThemePreferenceChange,
                    onToggleNotifyWithChatPreview = onToggleNotifyWithChatPreview,
                    onUpdateProfileAndPrivacy = onUpdateProfileAndPrivacy,
                    onClearProfileMessage = onClearProfileMessage,
                    onSignOut = onSignOut,
                    onNavigateBack = onNavigateBack,
                    onSearchQueryChange = friendsViewModel::onSearchQueryChange,
                    onRefreshDirectory = { friendsViewModel.refreshDirectoryUsers() },
                    onOpenConversation = { convo ->
                        onOpenConversation(convo.id)
                    },
                    onOpenPeerConversation = { peer ->
                        friendsViewModel.openConversationWithPeer(peer) { createdConvoId ->
                            friendsViewModel.setActiveConversation(null)
                            onOpenConversation(createdConvoId)
                        }
                    },
                    onStartCallBack = { convoId, peerProfile, callType ->
                        val existingConvo = uiState.conversations.firstOrNull { it.id == convoId }
                        if (existingConvo != null) {
                            onStartCallBack(existingConvo.id, callType)
                        } else if (peerProfile != null) {
                            friendsViewModel.openConversationWithPeer(peerProfile) { createdConvoId ->
                                friendsViewModel.setActiveConversation(null)
                                onStartCallBack(createdConvoId, callType)
                            }
                        } else {
                            onStartCallBack(convoId, callType)
                        }
                    },
                    onSendQuickReply = { convo, replyText, onSent ->
                        friendsViewModel.sendQuickReply(convo, replyText, onSent)
                    },
                    onSendFriendRequest = friendsViewModel::sendFriendRequest,
                    onAcceptFriendRequest = { req ->
                        friendsViewModel.acceptFriendRequest(req) { convoId ->
                            onOpenConversation(convoId)
                        }
                    },
                    onRejectFriendRequest = friendsViewModel::rejectFriendRequest,
                    onUnblockUser = friendsViewModel::unblockUser,
                    onUnfriendPeer = friendsViewModel::unfriendPeer,
                    onTemporaryDeleteChat = friendsViewModel::temporaryDeleteChat,
                    onToggleArchiveConversation = { convo, explicitArchive ->
                        friendsViewModel.toggleArchiveConversation(convo, explicitArchive)
                    },
                    onToggleLockConversation = { convo ->
                        friendsViewModel.toggleLockConversation(convo)
                    },
                    onToggleMuteConversation = friendsViewModel::toggleMuteConversation,
                    onDeleteCallHistoryEntry = friendsViewModel::deleteCallHistoryEntry,
                    onClearCallHistoryEntries = friendsViewModel::clearCallHistoryEntries,
                    onSaveUserNote = friendsViewModel::saveUserNote,
                    onDeleteUserNote = friendsViewModel::deleteUserNote,
                    onDismissNoteAlert = friendsViewModel::dismissNoteAlert,
                    onDismissMessages = friendsViewModel::dismissMessages,
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
private fun UnauthenticatedFriendsGate(
    onNavigateBack: () -> Unit,
    onOpenAuth: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = SnapWhite,
        topBar = {
            SnapInboxTopBar(
                title = "Chat",
                currentUserProfile = null,
                unreadAlertsCount = 0,
                pendingRequestsCount = 0,
                onNavigateBack = onNavigateBack,
                onOpenMyProfile = null,
                onOpenNotifications = null,
                onOpenAddFriends = null
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SnapWhite)
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ServiceStatusNoticeCard(
                        title = "Friends & Inbox Protected by Firebase Rules",
                        description = "To protect learner privacy, Firestore blocks unauthenticated reads and writes. Sign in with Google to search peers, accept friend requests, and message in real time.",
                        badgeLabel = "Zero-Trust Rules"
                    )
                }
                item {
                    EmptyModuleStateCard(
                        icon = Icons.Rounded.LockOpen,
                        title = "Sign In to Access Friends & Inbox",
                        message = "Peer messaging is separate from AI Tutor. Your conversations, blocked list, and friend requests sync securely under your verified StudyVerse account.",
                        actionLabel = "Sign In with Google",
                        onActionClick = onOpenAuth
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedFriendsInboxContent(
    uiState: FriendsInboxUiState,
    homeUiState: HomeUiState,
    friendsChatRepository: FriendsAndChatRepository,
    themePreference: ThemePreference,
    onThemePreferenceChange: (ThemePreference) -> Unit,
    onToggleNotifyWithChatPreview: () -> Unit,
    onUpdateProfileAndPrivacy: (
        displayName: String,
        username: String,
        showOnlineStatus: Boolean,
        showLastSeen: Boolean,
        allowFriendRequests: Boolean,
        bio: String?,
        photoUrl: String?,
        coverPhotoUrl: String?
    ) -> Unit,
    onClearProfileMessage: () -> Unit,
    onSignOut: (Context) -> Unit,
    onNavigateBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefreshDirectory: () -> Unit,
    onOpenConversation: (ConversationDoc) -> Unit,
    onOpenPeerConversation: (PublicUserDirectory) -> Unit,
    onStartCallBack: (String, PublicUserDirectory?, CallMediaType) -> Unit,
    onSendQuickReply: (ConversationDoc, String, () -> Unit) -> Unit,
    onSendFriendRequest: (PublicUserDirectory) -> Unit,
    onAcceptFriendRequest: (FriendRequestDoc) -> Unit,
    onRejectFriendRequest: (String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onUnfriendPeer: (String, String) -> Unit,
    onTemporaryDeleteChat: (String) -> Unit,
    onToggleArchiveConversation: (ConversationDoc, Boolean?) -> Unit,
    onToggleLockConversation: (ConversationDoc) -> Unit,
    onToggleMuteConversation: (ConversationDoc) -> Unit,
    onDeleteCallHistoryEntry: (String) -> Unit = {},
    onClearCallHistoryEntries: (List<String>) -> Unit = {},
    onSaveUserNote: suspend (
        authorName: String,
        authorPhotoUrl: String?,
        noteText: String,
        songTitle: String?,
        songArtist: String?,
        audioUrl: String?,
        clipStartMs: Long,
        durationSeconds: Int
    ) -> Result<Unit> = { _, _, _, _, _, _, _, _ -> Result.success(Unit) },
    onDeleteUserNote: suspend () -> Result<Unit> = { Result.success(Unit) },
    onDismissNoteAlert: () -> Unit = {},
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val presenceNowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(30_000L)
            value = System.currentTimeMillis()
        }
    }
    val allRecentCalls by produceState<List<CallSessionDoc>>(
        initialValue = emptyList(),
        key1 = uiState.currentUserId
    ) {
        val uid = uiState.currentUserId
        if (uid.isBlank()) {
            value = emptyList()
            return@produceState
        }
        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        db.collection("calls")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val deletedBy = (doc.get("deletedBy") as? List<*>)
                        ?.filterIsInstance<String>()
                        .orEmpty()
                    if (uid in deletedBy) {
                        null
                    } else {
                        doc.toObject(
                            CallSessionDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                    .filter { call ->
                        call.id.isNotBlank() &&
                            call.status != CallSessionDoc.STATUS_CALLING &&
                            call.status != CallSessionDoc.STATUS_RINGING
                    }
                    .sortedByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
                    .take(40)
            }
            .catch { emit(emptyList()) }
            .collect { value = it }
    }

    var showMyProfileSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showAddFriendsSheet by remember { mutableStateOf(false) }
    var showArchivedSheet by remember { mutableStateOf(false) }
    var showLockedVaultSheet by remember { mutableStateOf(false) }
    var alertsAcknowledgedAtMs by remember { mutableLongStateOf(0L) }
    var dismissedActivityKeys by remember(uiState.currentUserId) {
        mutableStateOf(readDismissedActivityIds(context, uiState.currentUserId))
    }
    var activityClearedBeforeMs by remember(uiState.currentUserId) {
        mutableLongStateOf(readActivityClearedBeforeMs(context, uiState.currentUserId))
    }
    var actionTargetConvo by remember { mutableStateOf<ConversationDoc?>(null) }
    var deleteConfirmConvo by remember { mutableStateOf<ConversationDoc?>(null) }
    var unfriendConfirmTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var archivedUndoEvent by remember { mutableStateOf<Pair<Long, ConversationDoc>?>(null) }
    var pinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    var isChangingExistingPin by remember { mutableStateOf(false) }
    var pendingVaultAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingAuthTitle by remember { mutableStateOf("Unlock Locked Chats") }
    var pendingAuthSubtitle by remember { mutableStateOf("Use Fingerprint or your 4-Digit App PIN") }
    var chatLockMode by remember { mutableStateOf(readChatLockMode(context)) }
    var hasCustomPinConfigured by remember { mutableStateOf(ChatLockManager.hasPinConfigured(context)) }
    val pureBiometricAvailable = remember(context) { canAuthenticatePureBiometric(context) }
    var inspectedPeer by remember { mutableStateOf<PublicUserDirectory?>(null) }
    var hasContactsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var contactsDeniedNotice by remember { mutableStateOf(false) }
    var phoneContacts by remember { mutableStateOf<List<DevicePhoneContact>>(emptyList()) }
    var isLoadingContacts by remember { mutableStateOf(false) }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        contactsDeniedNotice = !granted
    }

    LaunchedEffect(Unit) {
        if (uiState.searchResults.isEmpty()) {
            onRefreshDirectory()
        }
    }

    LaunchedEffect(archivedUndoEvent) {
        val current = archivedUndoEvent ?: return@LaunchedEffect
        delay(4_000L)
        if (archivedUndoEvent?.first == current.first) {
            archivedUndoEvent = null
        }
    }

    LaunchedEffect(hasContactsPermission) {
        if (hasContactsPermission) {
            isLoadingContacts = true
            phoneContacts = loadDevicePhoneContacts(context)
            isLoadingContacts = false
        }
    }

    val incomingRequests = remember(uiState.friendRequests, uiState.currentUserId) {
        uiState.friendRequests.filter {
            it.status == "pending" && it.receiverUid == uiState.currentUserId
        }
    }
    val outgoingRequests = remember(uiState.friendRequests, uiState.currentUserId) {
        uiState.friendRequests.filter {
            it.status == "pending" && it.senderUid == uiState.currentUserId
        }
    }
    val acceptedRequests = remember(uiState.friendRequests, uiState.currentUserId) {
        uiState.friendRequests.filter {
            it.status == "accepted" &&
                (it.senderUid == uiState.currentUserId || it.receiverUid == uiState.currentUserId)
        }.take(12)
    }
    val blockedUids = remember(uiState.blockedUsers) {
        uiState.blockedUsers.map { it.blockedUid }.toSet()
    }
    val friendUids = remember(uiState.friendships, uiState.currentUserId) {
        uiState.friendships.mapNotNull { fs ->
            when (uiState.currentUserId) {
                fs.userAUid -> fs.userBUid
                fs.userBUid -> fs.userAUid
                else -> null
            }
        }.toSet()
    }
    val activeNotes = remember(uiState.activeNotes, presenceNowMs) {
        uiState.activeNotes.filter { it.isActive(presenceNowMs) }
    }
    val myActiveNote = remember(activeNotes, uiState.currentUserId) {
        activeNotes.firstOrNull { it.authorUid == uiState.currentUserId }
    }
    val friendActiveNotes = remember(activeNotes, uiState.currentUserId, blockedUids) {
        activeNotes.filter { it.authorUid != uiState.currentUserId && it.authorUid !in blockedUids }
    }
    var showShareNoteSheet by remember { mutableStateOf(false) }
    var selectedFriendNote by remember { mutableStateOf<UserNoteDoc?>(null) }

    LaunchedEffect(uiState.latestNoteAlert?.id) {
        val alert = uiState.latestNoteAlert ?: return@LaunchedEffect
        val actionResult = snackbarHostState.showSnackbar(
            message = "${alert.title}: ${alert.message}",
            actionLabel = "View",
            duration = SnackbarDuration.Short
        )
        if (actionResult == SnackbarResult.ActionPerformed) {
            val targetUid = alert.senderUid.orEmpty()
            val matchingNote = activeNotes.firstOrNull { it.authorUid == targetUid }
            val fallbackPeer = uiState.peerProfiles[targetUid]
            selectedFriendNote = matchingNote ?: UserNoteDoc(
                id = targetUid,
                authorUid = targetUid,
                authorName = fallbackPeer?.displayName?.takeIf { it.isNotBlank() } ?: "Friend",
                authorPhotoUrl = fallbackPeer?.photoUrl?.takeIf { it.isNotBlank() } ?: alert.senderPhotoUrl,
                noteText = alert.message,
                noteExpiresAt = Timestamp(Date(alert.timestampMs + USER_NOTE_EXPIRY_MS)),
                createdAt = Timestamp(Date(alert.timestampMs))
            )
        }
        onDismissNoteAlert()
    }
    val suggestedLearners = remember(uiState.searchResults, uiState.currentUserId, blockedUids, friendUids) {
        uiState.searchResults.filter { peer ->
            peer.uid != uiState.currentUserId &&
                peer.uid !in blockedUids &&
                peer.uid !in friendUids
        }
    }
    val filteredPhoneContacts = remember(phoneContacts, uiState.searchQuery) {
        val raw = uiState.searchQuery.trim().lowercase(Locale.getDefault())
        val digits = raw.filter { it.isDigit() }
        if (raw.isEmpty()) {
            phoneContacts
        } else {
            phoneContacts.filter { contact ->
                val contactDigits = contact.phoneNumber.filter { it.isDigit() }
                contact.displayName.lowercase(Locale.getDefault()).contains(raw) ||
                    contact.phoneNumber.contains(raw) ||
                    (digits.length >= 3 && contactDigits.contains(digits))
            }
        }
    }
    val visibleConversations = remember(uiState.conversations, uiState.currentUserId) {
        uiState.conversations.filterNot { it.isHiddenFor(uiState.currentUserId) }
    }
    val hiddenConversations = remember(uiState.conversations, uiState.currentUserId) {
        uiState.conversations.filter {
            it.isHiddenFor(uiState.currentUserId) && !it.isLockedBy(uiState.currentUserId)
        }
    }
    val lockedConversations = remember(visibleConversations, uiState.currentUserId) {
        visibleConversations.filter { it.isLockedBy(uiState.currentUserId) }
    }
    val archivedConversations = remember(visibleConversations, uiState.currentUserId) {
        visibleConversations.filter {
            !it.isLockedBy(uiState.currentUserId) && it.isArchivedBy(uiState.currentUserId)
        }
    }
    val mainInboxConversations = remember(visibleConversations, uiState.currentUserId) {
        visibleConversations.filter {
            !it.isLockedBy(uiState.currentUserId) && !it.isArchivedBy(uiState.currentUserId)
        }
    }
    val unreadIncomingChats = remember(mainInboxConversations, uiState.currentUserId) {
        mainInboxConversations.filter { convo ->
            convo.lastMessageText.isNotBlank() &&
                convo.lastMessageSenderUid.isNotBlank() &&
                convo.lastMessageSenderUid != uiState.currentUserId
        }
    }
    val latestCallByPeerUid = remember(allRecentCalls, uiState.currentUserId) {
        val map = LinkedHashMap<String, CallSessionDoc>()
        allRecentCalls.forEach { call ->
            val peerUid = if (call.callerUid == uiState.currentUserId) call.calleeUid else call.callerUid
            if (peerUid.isNotBlank() && !map.containsKey(peerUid)) {
                map[peerUid] = call
            }
        }
        map
    }
    val latestCallByConvoId = remember(allRecentCalls) {
        val map = LinkedHashMap<String, CallSessionDoc>()
        allRecentCalls.forEach { call ->
            if (call.conversationId.isNotBlank() && !map.containsKey(call.conversationId)) {
                map[call.conversationId] = call
            }
        }
        map
    }
    val recentCalls24h = remember(allRecentCalls, presenceNowMs, dismissedActivityKeys, activityClearedBeforeMs) {
        filterRecentCalls24h(allRecentCalls, presenceNowMs)
            .filter { call ->
                val ts = (call.updatedAt ?: call.createdAt)?.toDate()?.time ?: 0L
                "call_${call.id}" !in dismissedActivityKeys && ts >= activityClearedBeforeMs
            }
            .take(20)
    }
    val unreadChats24h = remember(unreadIncomingChats, presenceNowMs, dismissedActivityKeys, activityClearedBeforeMs) {
        filterRecentConversations24h(unreadIncomingChats, presenceNowMs)
            .filter { convo ->
                val ts = (convo.lastMessageAt ?: convo.updatedAt)?.toDate()?.time ?: 0L
                val key = "chat_${convo.id}_$ts"
                key !in dismissedActivityKeys && ts >= activityClearedBeforeMs
            }
    }
    val acceptedRequests24h = remember(acceptedRequests, presenceNowMs, dismissedActivityKeys, activityClearedBeforeMs) {
        filterRecentAcceptedRequests24h(acceptedRequests, presenceNowMs)
            .filter { req ->
                val ts = (req.updatedAt ?: req.createdAt)?.toDate()?.time ?: 0L
                "accepted_${req.id}" !in dismissedActivityKeys && ts >= activityClearedBeforeMs
            }
    }
    val rawFriendActivityNotifications by StudyVerseFriendNotificationBus.notifications.collectAsStateWithLifecycle()
    val storyNoteAlerts24h = remember(
        rawFriendActivityNotifications,
        blockedUids,
        dismissedActivityKeys,
        activityClearedBeforeMs,
        uiState.currentUserId
    ) {
        rawFriendActivityNotifications.filter { item ->
            item.recipientId == uiState.currentUserId &&
                item.senderId != uiState.currentUserId &&
                item.senderId !in blockedUids &&
                !item.isRead &&
                "notif_${item.id}" !in dismissedActivityKeys &&
                item.createdAtMs >= activityClearedBeforeMs
        }
    }
    val unreadAlertsCount = remember(
        incomingRequests,
        acceptedRequests24h,
        recentCalls24h,
        unreadChats24h,
        storyNoteAlerts24h,
        alertsAcknowledgedAtMs,
        uiState.currentUserId
    ) {
        val passiveAccepted = acceptedRequests24h.count { req ->
            val ts = (req.updatedAt ?: req.createdAt)?.toDate()?.time ?: 0L
            req.senderUid == uiState.currentUserId && ts > alertsAcknowledgedAtMs
        }
        val passiveCalls = recentCalls24h.count { call ->
            val ts = (call.updatedAt ?: call.createdAt)?.toDate()?.time ?: 0L
            val isIncomingMissedOrDeclined = call.calleeUid == uiState.currentUserId &&
                (isMissedOrCancelledCallStatus(call.status) || call.status == CallSessionDoc.STATUS_DECLINED)
            isIncomingMissedOrDeclined && ts > alertsAcknowledgedAtMs
        }
        val passiveChats = unreadChats24h.count { convo ->
            val ts = (convo.lastMessageAt ?: convo.updatedAt)?.toDate()?.time ?: 0L
            ts > alertsAcknowledgedAtMs
        }
        val passiveStoryNotes = storyNoteAlerts24h.count { item ->
            item.createdAtMs > alertsAcknowledgedAtMs
        }
        incomingRequests.size + passiveAccepted + passiveCalls + passiveChats + passiveStoryNotes
    }

    val rawSearchQuery = uiState.searchQuery.trim().lowercase(Locale.getDefault())
    val strippedAtSearchQuery = rawSearchQuery.removePrefix("@")
    val searchQueryDigits = rawSearchQuery.filter { it.isDigit() }

    val filteredConversations = remember(
        mainInboxConversations,
        rawSearchQuery,
        strippedAtSearchQuery,
        searchQueryDigits,
        phoneContacts,
        uiState.currentUserId,
        uiState.peerProfiles,
        uiState.searchResults
    ) {
        if (rawSearchQuery.isEmpty()) {
            mainInboxConversations
        } else {
            mainInboxConversations.filter { convo ->
                val peerUid = convo.peerUid(uiState.currentUserId)
                val peerProfile = uiState.peerProfiles[peerUid]
                    ?: uiState.searchResults.firstOrNull { it.uid == peerUid }
                val peerName = peerProfile?.displayName?.takeIf { it.isNotBlank() }
                    ?: convo.peerName(uiState.currentUserId)
                val username = peerProfile?.username.orEmpty()
                matchesInboxPeerQuery(
                    displayName = peerName,
                    username = username,
                    extraText = convo.lastMessageText,
                    phoneContacts = phoneContacts,
                    rawQuery = rawSearchQuery,
                    strippedAtQuery = strippedAtSearchQuery,
                    queryDigits = searchQueryDigits
                )
            }
        }
    }

    val filteredHiddenConversations = remember(
        hiddenConversations,
        rawSearchQuery,
        strippedAtSearchQuery,
        searchQueryDigits,
        phoneContacts,
        uiState.currentUserId,
        uiState.peerProfiles,
        uiState.searchResults
    ) {
        if (rawSearchQuery.isEmpty()) {
            emptyList()
        } else {
            hiddenConversations.filter { convo ->
                val peerUid = convo.peerUid(uiState.currentUserId)
                val peerProfile = uiState.peerProfiles[peerUid]
                    ?: uiState.searchResults.firstOrNull { it.uid == peerUid }
                val peerName = peerProfile?.displayName?.takeIf { it.isNotBlank() }
                    ?: convo.peerName(uiState.currentUserId)
                val username = peerProfile?.username.orEmpty()
                matchesInboxPeerQuery(
                    displayName = peerName,
                    username = username,
                    extraText = convo.lastMessageText,
                    phoneContacts = phoneContacts,
                    rawQuery = rawSearchQuery,
                    strippedAtQuery = strippedAtSearchQuery,
                    queryDigits = searchQueryDigits
                )
            }
        }
    }

    val existingConvoPeerIds = remember(uiState.conversations, uiState.currentUserId) {
        uiState.conversations.map { it.peerUid(uiState.currentUserId) }.toSet()
    }
    val friendsWithoutConvo = remember(uiState.friendships, uiState.currentUserId, existingConvoPeerIds, blockedUids, uiState.peerProfiles) {
        uiState.friendships.mapNotNull { fs ->
            val otherUid = if (fs.userAUid == uiState.currentUserId) fs.userBUid else fs.userAUid
            if (otherUid !in existingConvoPeerIds && otherUid !in blockedUids) {
                uiState.peerProfiles[otherUid]
            } else {
                null
            }
        }
    }
    val filteredFriendsWithoutConvo = remember(
        friendsWithoutConvo,
        rawSearchQuery,
        strippedAtSearchQuery,
        searchQueryDigits,
        phoneContacts
    ) {
        if (rawSearchQuery.isEmpty()) {
            friendsWithoutConvo
        } else {
            friendsWithoutConvo.filter { peer ->
                matchesInboxPeerQuery(
                    displayName = peer.displayName,
                    username = peer.username,
                    extraText = "",
                    phoneContacts = phoneContacts,
                    rawQuery = rawSearchQuery,
                    strippedAtQuery = strippedAtSearchQuery,
                    queryDigits = searchQueryDigits
                )
            }
        }
    }

    fun requestChatLockAuth(
        title: String,
        subtitle: String,
        onAuthorized: () -> Unit
    ) {
        pendingAuthTitle = title
        pendingAuthSubtitle = subtitle
        val pinReady = ChatLockManager.hasPinConfigured(context)
        hasCustomPinConfigured = pinReady
        if (!pinReady) {
            isChangingExistingPin = false
            pendingVaultAction = onAuthorized
            pinDialogMode = PinDialogMode.CREATE
            return
        }
        // Mode A (Custom App PIN Only): NEVER allow phone screen lock or device fingerprint!
        if (chatLockMode == ChatLockSecurityMode.PIN_ONLY) {
            pendingVaultAction = onAuthorized
            pinDialogMode = PinDialogMode.VERIFY
            return
        }
        // Mode B (Fingerprint + App PIN): Pure biometric prompt only (no DEVICE_CREDENTIAL fallback),
        // with "Use 4-Digit PIN" button falling back to the custom 4-digit StudyVerse PIN.
        val activity = context.findFragmentActivity()
        if (activity != null && canAuthenticatePureBiometric(context)) {
            authenticatePureBiometricOnly(
                activity = activity,
                title = title,
                subtitle = subtitle,
                onSuccess = onAuthorized,
                onUsePinInstead = {
                    pendingVaultAction = onAuthorized
                    pinDialogMode = PinDialogMode.VERIFY
                }
            )
        } else {
            pendingVaultAction = onAuthorized
            pinDialogMode = PinDialogMode.VERIFY
        }
    }

    fun openPeerConversationSafely(peer: PublicUserDirectory) {
        val existingConvo = uiState.conversations.firstOrNull {
            it.peerUid(uiState.currentUserId) == peer.uid
        }
        if (existingConvo != null) {
            if (existingConvo.isLockedBy(uiState.currentUserId)) {
                requestChatLockAuth(
                    title = "Unlock Chat",
                    subtitle = if (chatLockMode == ChatLockSecurityMode.BIOMETRIC_PLUS_PIN) {
                        "Use Fingerprint or 4-Digit App PIN to open ${peer.displayName}"
                    } else {
                        "Enter your 4-Digit StudyVerse PIN to open ${peer.displayName}"
                    }
                ) {
                    onOpenConversation(existingConvo)
                }
            } else {
                onOpenConversation(existingConvo)
            }
        } else {
            onOpenPeerConversation(peer)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = SnapWhite,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            SnapInboxTopBar(
                title = "Chat",
                currentUserProfile = uiState.currentUserProfile ?: homeUiState.publicProfile,
                unreadAlertsCount = unreadAlertsCount,
                pendingRequestsCount = incomingRequests.size,
                onNavigateBack = onNavigateBack,
                onOpenMyProfile = { showMyProfileSheet = true },
                onOpenNotifications = { showNotificationsSheet = true },
                onOpenAddFriends = {
                    onRefreshDirectory()
                    showAddFriendsSheet = true
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SnapWhite)
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize()
                    .background(SnapWhite)
                    .testTag("friends_inbox_list"),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (uiState.isBusy) {
                    item {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = SnapBlue,
                            trackColor = SnapLightGray
                        )
                    }
                }

                if (uiState.errorMessage != null || uiState.statusBanner != null) {
                    val isError = uiState.errorMessage != null
                    val message = uiState.errorMessage ?: uiState.statusBanner.orEmpty()
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isError) SnapRed.copy(alpha = 0.1f) else SnapOnlineGreen.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                if (isError) SnapRed.copy(alpha = 0.25f) else SnapOnlineGreen.copy(alpha = 0.25f)
                            )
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
                                        imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isError) SnapRed else SnapOnlineGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = message,
                                        fontSize = 13.sp,
                                        color = SnapCharcoal
                                    )
                                }
                                IconButton(
                                    onClick = onDismissMessages,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss",
                                        tint = SnapMutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. Clean Light-Gray Pill Search Bar
                item {
                    SnapPillSearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                // 1b. Instagram-Style Horizontal Notes + Music Strip
                if (uiState.searchQuery.isBlank()) {
                    item(key = "notes_music_strip") {
                        NotesStripRow(
                            currentUserProfile = uiState.currentUserProfile ?: homeUiState.publicProfile,
                            myNote = myActiveNote,
                            friendNotes = friendActiveNotes,
                            peerProfiles = uiState.peerProfiles,
                            onTapYourNote = { showShareNoteSheet = true },
                            onTapFriendNote = { note -> selectedFriendNote = note }
                        )
                    }
                }

                // 2. Subtle "Added Me" section ONLY when there are pending incoming friend requests
                if (incomingRequests.isNotEmpty() && uiState.searchQuery.isBlank()) {
                    item(key = "added_me_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ADDED ME (${incomingRequests.size})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = SnapMutedText
                            )
                            if (incomingRequests.size > 2) {
                                Text(
                                    text = "See all",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SnapBlue,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showAddFriendsSheet = true }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    items(incomingRequests.take(3), key = { "inbox_added_me_${it.id}" }) { req ->
                        val senderProfile = uiState.peerProfiles[req.senderUid] ?: PublicUserDirectory(
                            uid = req.senderUid,
                            displayName = req.senderName,
                            username = req.senderUsername,
                            photoUrl = req.senderPhotoUrl
                        )
                        SnapAddedMeRow(
                            request = req,
                            onViewProfile = { inspectedPeer = senderProfile },
                            onAccept = { onAcceptFriendRequest(req) },
                            onReject = { onRejectFriendRequest(req.id) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                            thickness = 0.6.dp,
                            color = SnapRowDivider
                        )
                    }
                }

                // 3. Locked Chats & Archived Folders
                if ((lockedConversations.isNotEmpty() || hasCustomPinConfigured) && uiState.searchQuery.isBlank()) {
                    item(key = "locked_chats_banner") {
                        InboxFolderBannerRow(
                            icon = Icons.Rounded.Lock,
                            iconTint = SnapBlue,
                            title = "Locked Chats",
                            subtitle = if (chatLockMode == ChatLockSecurityMode.BIOMETRIC_PLUS_PIN) {
                                "Fingerprint + 4-Digit App PIN"
                            } else {
                                "Custom 4-Digit App PIN only"
                            },
                            count = lockedConversations.size,
                            onClick = {
                                requestChatLockAuth(
                                    title = "Unlock Locked Chats",
                                    subtitle = if (chatLockMode == ChatLockSecurityMode.BIOMETRIC_PLUS_PIN) {
                                        "Use Fingerprint or your 4-Digit App PIN"
                                    } else {
                                        "Enter your 4-Digit StudyVerse PIN"
                                    }
                                ) {
                                    showLockedVaultSheet = true
                                }
                            },
                            modifier = Modifier.testTag("locked_chats_banner")
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                            thickness = 0.6.dp,
                            color = SnapRowDivider
                        )
                    }
                }

                if (archivedConversations.isNotEmpty() && uiState.searchQuery.isBlank()) {
                    item(key = "archived_chats_banner") {
                        InboxFolderBannerRow(
                            icon = Icons.Rounded.Archive,
                            iconTint = SnapCharcoal,
                            title = "Archived",
                            subtitle = "Tap to view or unarchive chats",
                            count = archivedConversations.size,
                            onClick = { showArchivedSheet = true },
                            modifier = Modifier.testTag("archived_chats_banner")
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                            thickness = 0.6.dp,
                            color = SnapRowDivider
                        )
                    }
                }

                // 4. Active Conversations
                if (filteredConversations.isEmpty() && filteredFriendsWithoutConvo.isEmpty()) {
                    if (uiState.searchQuery.isBlank()) {
                        item {
                            val emptyTitle = if (archivedConversations.isNotEmpty() || lockedConversations.isNotEmpty()) {
                                "No active chats in Inbox"
                            } else {
                                "No friend chats yet"
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(SnapLightGray),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = null,
                                        tint = SnapCharcoal,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text(
                                    text = emptyTitle,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SnapCharcoal,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Tap the yellow Add Friend button to find StudyVerse learners or invite phone contacts.",
                                    fontSize = 13.5.sp,
                                    color = SnapMutedText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        onRefreshDirectory()
                                        showAddFriendsSheet = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SnapYellow,
                                        contentColor = SnapCharcoal
                                    ),
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("empty_inbox_add_friends_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Friends", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(filteredConversations, key = { it.id }) { convo ->
                        val peerUid = convo.peerUid(uiState.currentUserId)
                        val peerProfile = uiState.peerProfiles[peerUid]
                        val fallbackPeer = PublicUserDirectory(
                            uid = peerUid,
                            displayName = convo.peerName(uiState.currentUserId).ifBlank { "Study Peer" }
                        )
                        val isPeerBlocked = peerUid in blockedUids
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { targetValue ->
                                when (targetValue) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        onToggleArchiveConversation(convo, true)
                                        archivedUndoEvent = System.nanoTime() to convo
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        deleteConfirmConvo = convo
                                    }
                                    SwipeToDismissBoxValue.Settled -> Unit
                                }
                                false
                            },
                            positionalThreshold = { totalDistance -> totalDistance * 0.30f }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = true,
                            enableDismissFromEndToStart = true,
                            backgroundContent = {
                                val isSwipingRight = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
                                val bgGradientColors = if (isSwipingRight) {
                                    listOf(
                                        Color(0xFF0F766E),
                                        Color(0xFF0284C7)
                                    )
                                } else {
                                    listOf(
                                        Color(0xFFB91C1C),
                                        Color(0xFFDC2626)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(colors = bgGradientColors))
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = if (isSwipingRight) {
                                        Alignment.CenterStart
                                    } else {
                                        Alignment.CenterEnd
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSwipingRight) {
                                                Icons.Rounded.Archive
                                            } else {
                                                Icons.Rounded.DeleteOutline
                                            },
                                            contentDescription = if (isSwipingRight) "Archive chat" else "Mark chat as delete",
                                            tint = SnapWhite,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = if (isSwipingRight) "Archive" else "Mark as Delete",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SnapWhite
                                        )
                                    }
                                }
                            }
                        ) {
                            SnapChatInboxRow(
                                conversation = convo,
                                currentUserId = uiState.currentUserId,
                                peerProfile = peerProfile,
                                latestCall = latestCallByConvoId[convo.id] ?: latestCallByPeerUid[peerUid],
                                presenceNowMs = presenceNowMs,
                                isBlocked = isPeerBlocked,
                                onClick = { onOpenConversation(convo) },
                                onLongClick = { actionTargetConvo = convo },
                                onViewProfile = { inspectedPeer = peerProfile ?: fallbackPeer }
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                            thickness = 0.6.dp,
                            color = SnapRowDivider
                        )
                    }

                    if (filteredFriendsWithoutConvo.isNotEmpty()) {
                        item(key = "my_friends_header") {
                            Text(
                                text = "MY FRIENDS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = SnapMutedText,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                            )
                        }
                        items(filteredFriendsWithoutConvo, key = { "friend_${it.uid}" }) { peer ->
                            SnapNewFriendRow(
                                peer = peer,
                                presenceNowMs = presenceNowMs,
                                onClick = { onOpenPeerConversation(peer) },
                                onViewProfile = { inspectedPeer = peer }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                thickness = 0.6.dp,
                                color = SnapRowDivider
                            )
                        }
                    }
                }

                // 5. Searchable Temporarily-Deleted Chats & Inline Directory / Phone Search Results
                if (uiState.searchQuery.isNotBlank()) {
                    if (filteredHiddenConversations.isNotEmpty()) {
                        item(key = "search_hidden_chats_header") {
                            Text(
                                text = "PREVIOUS CHATS (TAP TO REOPEN)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = SnapMutedText,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                            )
                        }
                        items(filteredHiddenConversations, key = { "hidden_convo_${it.id}" }) { convo ->
                            val peerUid = convo.peerUid(uiState.currentUserId)
                            val peerProfile = uiState.peerProfiles[peerUid]
                            val fallbackPeer = PublicUserDirectory(
                                uid = peerUid,
                                displayName = convo.peerName(uiState.currentUserId).ifBlank { "Study Peer" }
                            )
                            Column(modifier = Modifier.fillMaxWidth()) {
                                SnapChatInboxRow(
                                    conversation = convo,
                                    currentUserId = uiState.currentUserId,
                                    peerProfile = peerProfile,
                                    latestCall = latestCallByConvoId[convo.id] ?: latestCallByPeerUid[peerUid],
                                    presenceNowMs = presenceNowMs,
                                    isBlocked = peerUid in blockedUids,
                                    onClick = { onOpenConversation(convo) },
                                    onLongClick = { actionTargetConvo = convo },
                                    onViewProfile = { inspectedPeer = peerProfile ?: fallbackPeer }
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                thickness = 0.6.dp,
                                color = SnapRowDivider
                            )
                        }
                    }

                    val shownConvoPeerUids = (filteredConversations + filteredHiddenConversations)
                        .map { it.peerUid(uiState.currentUserId) }
                        .toSet()
                    val searchDirectoryMatches = suggestedLearners.filter { peer ->
                        peer.uid !in shownConvoPeerUids &&
                            matchesInboxPeerQuery(
                                displayName = peer.displayName,
                                username = peer.username,
                                extraText = "",
                                phoneContacts = phoneContacts,
                                rawQuery = rawSearchQuery,
                                strippedAtQuery = strippedAtSearchQuery,
                                queryDigits = searchQueryDigits
                            )
                    }
                    if (searchDirectoryMatches.isNotEmpty()) {
                        item(key = "search_add_friends_header") {
                            Text(
                                text = "FIND ON STUDYVERSE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = SnapMutedText,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                            )
                        }
                        items(searchDirectoryMatches.take(10), key = { "search_peer_${it.uid}" }) { peer ->
                            val incomingReq = incomingRequests.firstOrNull { it.senderUid == peer.uid }
                            val outgoingReq = outgoingRequests.firstOrNull { it.receiverUid == peer.uid }
                            PeerDirectoryRow(
                                peer = peer,
                                presenceNowMs = presenceNowMs,
                                isFriend = false,
                                incomingRequest = incomingReq,
                                outgoingRequest = outgoingReq,
                                onViewProfile = { inspectedPeer = peer },
                                onSendRequest = { onSendFriendRequest(peer) },
                                onAcceptRequest = { incomingReq?.let(onAcceptFriendRequest) },
                                onOpenChat = { openPeerConversationSafely(peer) }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                thickness = 0.6.dp,
                                color = SnapRowDivider
                            )
                        }
                    }

                    val matchingSearchContacts = if (hasContactsPermission && filteredPhoneContacts.isNotEmpty()) {
                        filteredPhoneContacts.take(6)
                    } else {
                        emptyList()
                    }
                    if (matchingSearchContacts.isNotEmpty()) {
                        item(key = "search_phone_contacts_header") {
                            Text(
                                text = "PHONE CONTACTS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = SnapMutedText,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                            )
                        }
                        items(matchingSearchContacts, key = { "search_contact_${it.displayName}_${it.phoneNumber}" }) { contact ->
                            val matchedConvo = uiState.conversations.firstOrNull { convo ->
                                !convo.isLockedBy(uiState.currentUserId) &&
                                    (uiState.peerProfiles[convo.peerUid(uiState.currentUserId)]?.displayName
                                        ?: convo.peerName(uiState.currentUserId))
                                        .equals(contact.displayName, ignoreCase = true)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (matchedConvo != null) {
                                            onOpenConversation(matchedConvo)
                                        } else {
                                            launchStudyVerseInviteShareSheet(
                                                context = context,
                                                recipientName = contact.displayName,
                                                inviterUsername = uiState.currentUserProfile?.username
                                            )
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PeerAvatar(name = contact.displayName, photoUrl = null, size = 44.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.displayName,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SnapCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = contact.phoneNumber,
                                        fontSize = 12.5.sp,
                                        color = SnapMutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (matchedConvo != null) "Open Chat" else "Invite",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SnapBlue
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                thickness = 0.6.dp,
                                color = SnapRowDivider
                            )
                        }
                    }

                    if (filteredConversations.isEmpty() &&
                        filteredFriendsWithoutConvo.isEmpty() &&
                        filteredHiddenConversations.isEmpty() &&
                        searchDirectoryMatches.isEmpty() &&
                        matchingSearchContacts.isEmpty()
                    ) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                EmptyModuleStateCard(
                                    icon = Icons.Rounded.PersonSearch,
                                    title = "No results for \"${uiState.searchQuery}\"",
                                    message = "Try searching another name, @username, or phone number, or invite friends from Phone Contacts.",
                                    actionLabel = "Open Add Friends",
                                    onActionClick = { showAddFriendsSheet = true }
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = archivedUndoEvent != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                val archivedConvo = archivedUndoEvent?.second
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SnapCharcoal,
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("inbox_archive_undo_toast")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = null,
                            tint = SnapBlue,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Moved to Archived",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = SnapWhite
                        )
                        TextButton(
                            onClick = {
                                if (archivedConvo != null) {
                                    onToggleArchiveConversation(archivedConvo, false)
                                }
                                archivedUndoEvent = null
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("inbox_archive_undo_button")
                        ) {
                            Text(
                                text = "Undo",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SnapBlue
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMyProfileSheet) {
        SnapchatMyProfileSheet(
            homeUiState = homeUiState,
            currentUserProfile = uiState.currentUserProfile,
            friendsCount = friendUids.size,
            blockedUsers = uiState.blockedUsers,
            peerProfiles = uiState.peerProfiles,
            themePreference = themePreference,
            onThemePreferenceChange = onThemePreferenceChange,
            onToggleNotifyWithChatPreview = onToggleNotifyWithChatPreview,
            onUpdateProfileAndPrivacy = onUpdateProfileAndPrivacy,
            onClearProfileMessage = onClearProfileMessage,
            onUnblockUser = onUnblockUser,
            onSignOut = onSignOut,
            onOpenFriendsList = { showMyProfileSheet = false },
            onDismiss = { showMyProfileSheet = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsActivitySheet(
            currentUserId = uiState.currentUserId,
            incomingRequests = incomingRequests,
            acceptedRequests = acceptedRequests24h,
            recentCalls = recentCalls24h,
            unreadIncomingChats = unreadChats24h,
            storyNoteAlerts = storyNoteAlerts24h,
            peerProfiles = uiState.peerProfiles,
            onAcceptRequest = { req -> onAcceptFriendRequest(req) },
            onRejectRequest = { reqId -> onRejectFriendRequest(reqId) },
            onOpenConversationById = { convoId ->
                showNotificationsSheet = false
                val targetConvo = uiState.conversations.firstOrNull { it.id == convoId }
                if (targetConvo != null) {
                    if (targetConvo.isLockedBy(uiState.currentUserId)) {
                        requestChatLockAuth(
                            title = "Unlock Chat",
                            subtitle = "Authenticate to view locked chat"
                        ) {
                            onOpenConversation(targetConvo)
                        }
                    } else {
                        onOpenConversation(targetConvo)
                    }
                } else {
                    onOpenConversation(
                        ConversationDoc(
                            id = convoId,
                            participantUids = listOf(uiState.currentUserId)
                        )
                    )
                }
            },
            onOpenPeerChat = { peer ->
                showNotificationsSheet = false
                openPeerConversationSafely(peer)
            },
            onCallBackPeer = { convoId, peerProfile, callType ->
                showNotificationsSheet = false
                onStartCallBack(convoId, peerProfile, callType)
            },
            onSendQuickReply = onSendQuickReply,
            onViewProfile = { peer -> inspectedPeer = peer },
            onDeleteCallItem = { call ->
                val updated = dismissedActivityKeys + "call_${call.id}"
                dismissedActivityKeys = updated
                saveDismissedActivityIds(context, uiState.currentUserId, updated)
                onDeleteCallHistoryEntry(call.id)
            },
            onDeleteChatAlert = { convo ->
                val ts = (convo.lastMessageAt ?: convo.updatedAt)?.toDate()?.time ?: 0L
                val updated = dismissedActivityKeys + "chat_${convo.id}_$ts"
                dismissedActivityKeys = updated
                saveDismissedActivityIds(context, uiState.currentUserId, updated)
            },
            onDeleteAcceptedAlert = { req ->
                val updated = dismissedActivityKeys + "accepted_${req.id}"
                dismissedActivityKeys = updated
                saveDismissedActivityIds(context, uiState.currentUserId, updated)
            },
            onOpenStoryNoteAlert = { item ->
                val updated = dismissedActivityKeys + "notif_${item.id}"
                dismissedActivityKeys = updated
                saveDismissedActivityIds(context, uiState.currentUserId, updated)
                StudyVerseFriendNotificationBus.markNotificationRead(context, item.id)
                showNotificationsSheet = false
                if (item.type == "story_like") {
                    StoryDeepLinkBus.requestOpenStory(
                        statusId = item.statusId.orEmpty(),
                        authorUid = uiState.currentUserId,
                        openViewersSheet = true
                    )
                    onNavigateBack()
                } else {
                    val matchingNote = activeNotes.firstOrNull { it.authorUid == item.senderId }
                    val fallbackPeer = uiState.peerProfiles[item.senderId]
                    selectedFriendNote = matchingNote ?: UserNoteDoc(
                        id = item.senderId,
                        authorUid = item.senderId,
                        authorName = fallbackPeer?.displayName?.takeIf { it.isNotBlank() }
                            ?: item.senderName.ifBlank { "Friend" },
                        authorPhotoUrl = fallbackPeer?.photoUrl?.takeIf { it.isNotBlank() }
                            ?: item.senderPhoto,
                        noteText = item.previewText,
                        noteExpiresAt = Timestamp(Date(item.createdAtMs + USER_NOTE_EXPIRY_MS)),
                        createdAt = Timestamp(Date(item.createdAtMs))
                    )
                }
            },
            onDismissStoryNoteAlert = { item ->
                val updated = dismissedActivityKeys + "notif_${item.id}"
                dismissedActivityKeys = updated
                saveDismissedActivityIds(context, uiState.currentUserId, updated)
                StudyVerseFriendNotificationBus.markNotificationRead(context, item.id)
            },
            onClearAllActivity = {
                val nowMs = System.currentTimeMillis()
                val callIdsToClear = (recentCalls24h.map { it.id } + allRecentCalls.map { it.id }).distinct()
                val newKeys = buildSet {
                    addAll(dismissedActivityKeys)
                    callIdsToClear.forEach { add("call_$it") }
                    unreadChats24h.forEach { convo ->
                        val ts = (convo.lastMessageAt ?: convo.updatedAt)?.toDate()?.time ?: 0L
                        add("chat_${convo.id}_$ts")
                    }
                    acceptedRequests24h.forEach { add("accepted_${it.id}") }
                    storyNoteAlerts24h.forEach { add("notif_${it.id}") }
                }
                dismissedActivityKeys = newKeys
                activityClearedBeforeMs = nowMs
                alertsAcknowledgedAtMs = nowMs
                saveDismissedActivityIds(context, uiState.currentUserId, newKeys)
                saveActivityClearedBeforeMs(context, uiState.currentUserId, nowMs)
                StudyVerseFriendNotificationBus.markAllRead(context)
                if (callIdsToClear.isNotEmpty()) {
                    onClearCallHistoryEntries(callIdsToClear)
                }
            },
            onMarkAlertsRead = {
                alertsAcknowledgedAtMs = System.currentTimeMillis()
                StudyVerseFriendNotificationBus.markAllRead(context)
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showAddFriendsSheet) {
        AddFriendsAndContactsSheet(
            searchQuery = uiState.searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            isSearchingUsers = uiState.isSearchingUsers,
            incomingRequests = incomingRequests,
            outgoingRequests = outgoingRequests,
            suggestedLearners = suggestedLearners,
            peerProfiles = uiState.peerProfiles,
            presenceNowMs = presenceNowMs,
            hasContactsPermission = hasContactsPermission,
            permissionDeniedNotice = contactsDeniedNotice,
            isLoadingContacts = isLoadingContacts,
            contacts = filteredPhoneContacts,
            onRequestContactsPermission = {
                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            },
            onInviteContact = { contact ->
                launchStudyVerseInviteShareSheet(
                    context = context,
                    recipientName = contact.displayName,
                    inviterUsername = uiState.currentUserProfile?.username
                )
            },
            onShareGeneralInvite = {
                launchStudyVerseInviteShareSheet(
                    context = context,
                    recipientName = null,
                    inviterUsername = uiState.currentUserProfile?.username
                )
            },
            onAcceptRequest = { req -> onAcceptFriendRequest(req) },
            onRejectRequest = { reqId -> onRejectFriendRequest(reqId) },
            onSendRequest = { peer -> onSendFriendRequest(peer) },
            onViewProfile = { peer -> inspectedPeer = peer },
            onDismiss = { showAddFriendsSheet = false }
        )
    }

    inspectedPeer?.let { targetPeer ->
        val resolvedPeer = uiState.peerProfiles[targetPeer.uid]
            ?: uiState.searchResults.firstOrNull { it.uid == targetPeer.uid }
            ?: targetPeer
        val isFriend = resolvedPeer.uid in friendUids
        val isBlocked = resolvedPeer.uid in blockedUids
        val incomingReq = incomingRequests.firstOrNull { it.senderUid == resolvedPeer.uid }
        val outgoingReq = outgoingRequests.firstOrNull { it.receiverUid == resolvedPeer.uid }
        val existingPeerConvo = uiState.conversations.firstOrNull {
            it.peerUid(uiState.currentUserId) == resolvedPeer.uid
        }

        val friendshipDoc = uiState.friendships.firstOrNull { resolvedPeer.uid in it.participantUids }
        val peerCallConvoId = existingPeerConvo?.id
            ?: deterministicPairId(uiState.currentUserId, resolvedPeer.uid)

        PeerProfileBottomSheet(
            peer = resolvedPeer,
            presenceNowMs = presenceNowMs,
            isSelf = resolvedPeer.uid == uiState.currentUserId,
            isFriend = isFriend,
            friendsSince = friendshipDoc?.createdAt,
            hasIncomingRequest = incomingReq != null,
            hasOutgoingRequest = outgoingReq != null,
            isBlocked = isBlocked,
            currentChatThemeId = existingPeerConvo?.chatTheme ?: ChatThemePreset.DEFAULT.id,
            onSelectChatTheme = existingPeerConvo?.let { convo ->
                { selectedTheme ->
                    coroutineScope.launch {
                        val res = updateConversationChatThemeInFirestore(
                            context = context,
                            conversationId = convo.id,
                            theme = selectedTheme
                        )
                        val msg = if (res.isSuccess) {
                            "Chat theme set to ${selectedTheme.chipLabel}"
                        } else {
                            "Could not update chat theme"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onAudioCallClick = if (!isBlocked && resolvedPeer.uid != uiState.currentUserId) {
                {
                    inspectedPeer = null
                    onStartCallBack(peerCallConvoId, resolvedPeer, CallMediaType.AUDIO)
                }
            } else {
                null
            },
            onVideoCallClick = if (!isBlocked && resolvedPeer.uid != uiState.currentUserId) {
                {
                    inspectedPeer = null
                    onStartCallBack(peerCallConvoId, resolvedPeer, CallMediaType.VIDEO)
                }
            } else {
                null
            },
            onMessageClick = if (!isBlocked) {
                {
                    inspectedPeer = null
                    val existingConvo = uiState.conversations.firstOrNull {
                        it.peerUid(uiState.currentUserId) == resolvedPeer.uid
                    }
                    if (existingConvo != null) {
                        if (existingConvo.isLockedBy(uiState.currentUserId)) {
                            requestChatLockAuth(
                                title = "Unlock Chat",
                                subtitle = "Authenticate to open ${resolvedPeer.displayName}"
                            ) {
                                onOpenConversation(existingConvo)
                            }
                        } else {
                            onOpenConversation(existingConvo)
                        }
                    } else {
                        onOpenPeerConversation(resolvedPeer)
                    }
                }
            } else {
                null
            },
            onAddFriendClick = if (!isFriend && incomingReq == null && outgoingReq == null && !isBlocked) {
                {
                    onSendFriendRequest(resolvedPeer)
                    inspectedPeer = null
                }
            } else {
                null
            },
            onAcceptRequestClick = incomingReq?.let { req ->
                {
                    onAcceptFriendRequest(req)
                    inspectedPeer = null
                }
            },
            onUnfriendClick = if (isFriend) {
                {
                    inspectedPeer = null
                    unfriendConfirmTarget = resolvedPeer.uid to resolvedPeer.displayName.ifBlank { "this user" }
                }
            } else {
                null
            },
            onUnblockClick = if (isBlocked) {
                {
                    onUnblockUser(resolvedPeer.uid)
                    inspectedPeer = null
                }
            } else {
                null
            },
            onDismiss = { inspectedPeer = null }
        )
    }

    actionTargetConvo?.let { target ->
        val resolvedConvo = uiState.conversations.firstOrNull { it.id == target.id } ?: target
        val peerUid = resolvedConvo.peerUid(uiState.currentUserId)
        val peerName = uiState.peerProfiles[peerUid]?.displayName?.takeIf { it.isNotBlank() }
            ?: resolvedConvo.peerName(uiState.currentUserId).ifBlank { "Study Peer" }
        val peerProfile = uiState.peerProfiles[peerUid]
        val isPeerFriend = peerUid in friendUids
        ConversationActionsSheet(
            peerName = peerName,
            peerProfile = peerProfile,
            isFriend = isPeerFriend,
            isArchived = resolvedConvo.isArchivedBy(uiState.currentUserId),
            isLocked = resolvedConvo.isLockedBy(uiState.currentUserId),
            isMuted = resolvedConvo.isMutedBy(uiState.currentUserId),
            onToggleLock = {
                actionTargetConvo = null
                val currentlyLocked = resolvedConvo.isLockedBy(uiState.currentUserId)
                if (currentlyLocked) {
                    requestChatLockAuth(
                        title = "Unlock Chat",
                        subtitle = "Authenticate to remove lock from $peerName"
                    ) {
                        onToggleLockConversation(resolvedConvo)
                    }
                } else {
                    if (ChatLockManager.hasPinConfigured(context)) {
                        hasCustomPinConfigured = true
                        onToggleLockConversation(resolvedConvo)
                    } else {
                        isChangingExistingPin = false
                        pendingVaultAction = { onToggleLockConversation(resolvedConvo) }
                        pinDialogMode = PinDialogMode.CREATE
                    }
                }
            },
            onToggleArchive = {
                actionTargetConvo = null
                onToggleArchiveConversation(resolvedConvo, null)
            },
            onToggleMute = {
                actionTargetConvo = null
                onToggleMuteConversation(resolvedConvo)
            },
            onTemporaryDelete = {
                actionTargetConvo = null
                deleteConfirmConvo = resolvedConvo
            },
            onUnfriend = {
                actionTargetConvo = null
                unfriendConfirmTarget = peerUid to peerName
            },
            onDismiss = { actionTargetConvo = null }
        )
    }

    unfriendConfirmTarget?.let { (targetUid, targetName) ->
        AlertDialog(
            onDismissRequest = { unfriendConfirmTarget = null },
            containerColor = SnapWhite,
            titleContentColor = SnapCharcoal,
            textContentColor = SnapMutedText,
            title = { Text("Unfriend $targetName?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Remove $targetName from friends? You can always send a new friend request later.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnfriendPeer(targetUid, targetName)
                        unfriendConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SnapRed, contentColor = SnapWhite),
                    modifier = Modifier.testTag("confirm_unfriend_button")
                ) {
                    Text("Unfriend", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { unfriendConfirmTarget = null }) {
                    Text("Cancel", color = SnapCharcoal)
                }
            }
        )
    }

    deleteConfirmConvo?.let { targetConvo ->
        val peerName = targetConvo.peerName(uiState.currentUserId).ifBlank { "this chat" }
        AlertDialog(
            onDismissRequest = { deleteConfirmConvo = null },
            containerColor = SnapWhite,
            titleContentColor = SnapCharcoal,
            textContentColor = SnapMutedText,
            title = { Text("Mark chat as deleted?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Messages with $peerName will be cleared for you and the thread will be hidden from your inbox until a new message arrives.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onTemporaryDeleteChat(targetConvo.id)
                        deleteConfirmConvo = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SnapRed, contentColor = SnapWhite),
                    modifier = Modifier.testTag("confirm_mark_delete_chat_button")
                ) {
                    Text("Mark as Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmConvo = null }) {
                    Text("Cancel", color = SnapCharcoal)
                }
            }
        )
    }

    if (showArchivedSheet) {
        ArchivedChatsSheet(
            conversations = archivedConversations,
            currentUserId = uiState.currentUserId,
            peerProfiles = uiState.peerProfiles,
            blockedUids = blockedUids,
            presenceNowMs = presenceNowMs,
            onOpenConversation = { convo ->
                showArchivedSheet = false
                onOpenConversation(convo)
            },
            onUnarchive = { convo -> onToggleArchiveConversation(convo, false) },
            onLongPressConversation = { convo ->
                showArchivedSheet = false
                actionTargetConvo = convo
            },
            onDismiss = { showArchivedSheet = false }
        )
    }

    if (showLockedVaultSheet) {
        LockedChatsVaultSheet(
            conversations = lockedConversations,
            currentUserId = uiState.currentUserId,
            peerProfiles = uiState.peerProfiles,
            blockedUids = blockedUids,
            presenceNowMs = presenceNowMs,
            hasPinConfigured = hasCustomPinConfigured,
            securityMode = chatLockMode,
            biometricAvailable = pureBiometricAvailable,
            onSelectSecurityMode = { nextMode ->
                if (nextMode == ChatLockSecurityMode.BIOMETRIC_PLUS_PIN && !pureBiometricAvailable) {
                    Toast.makeText(
                        context,
                        "Enroll Fingerprint in device settings to enable Mode B.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else if (!hasCustomPinConfigured) {
                    isChangingExistingPin = false
                    pendingVaultAction = {
                        chatLockMode = nextMode
                        saveChatLockMode(context, nextMode)
                    }
                    pinDialogMode = PinDialogMode.CREATE
                } else {
                    chatLockMode = nextMode
                    saveChatLockMode(context, nextMode)
                    Toast.makeText(
                        context,
                        if (nextMode == ChatLockSecurityMode.PIN_ONLY) {
                            "Mode A active: Custom App PIN only"
                        } else {
                            "Mode B active: Fingerprint + App PIN"
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onOpenConversation = { convo ->
                showLockedVaultSheet = false
                onOpenConversation(convo)
            },
            onUnlockConversation = { convo -> onToggleLockConversation(convo) },
            onConfigurePin = {
                isChangingExistingPin = hasCustomPinConfigured
                pendingVaultAction = null
                pinDialogMode = PinDialogMode.CREATE
            },
            onRemoveLockAndPin = {
                ChatLockManager.clearPin(context)
                hasCustomPinConfigured = false
                chatLockMode = ChatLockSecurityMode.PIN_ONLY
                saveChatLockMode(context, ChatLockSecurityMode.PIN_ONLY)
                lockedConversations.forEach { convo ->
                    onToggleLockConversation(convo)
                }
                showLockedVaultSheet = false
                Toast.makeText(context, "Chat Lock & PIN removed.", Toast.LENGTH_SHORT).show()
            },
            onLongPressConversation = { convo ->
                showLockedVaultSheet = false
                actionTargetConvo = convo
            },
            onDismiss = { showLockedVaultSheet = false }
        )
    }

    pinDialogMode?.let { mode ->
        val canRetryFingerprintInModeB = mode == PinDialogMode.VERIFY &&
            chatLockMode == ChatLockSecurityMode.BIOMETRIC_PLUS_PIN &&
            pureBiometricAvailable
        PinVaultDialog(
            mode = mode,
            isChangingExistingPin = isChangingExistingPin,
            onUseFingerprintInstead = if (canRetryFingerprintInModeB) {
                {
                    val activity = context.findFragmentActivity()
                    val nextAction = pendingVaultAction
                    if (activity != null && nextAction != null) {
                        pinDialogMode = null
                        authenticatePureBiometricOnly(
                            activity = activity,
                            title = pendingAuthTitle,
                            subtitle = pendingAuthSubtitle,
                            onSuccess = {
                                pendingVaultAction = null
                                nextAction()
                            },
                            onUsePinInstead = {
                                pendingVaultAction = nextAction
                                pinDialogMode = PinDialogMode.VERIFY
                            }
                        )
                    }
                }
            } else {
                null
            },
            onPinConfirmed = { enteredPin ->
                val ok = when (mode) {
                    PinDialogMode.CREATE -> ChatLockManager.savePin(context, enteredPin).also { saved ->
                        if (saved) {
                            val wasChange = isChangingExistingPin
                            hasCustomPinConfigured = true
                            Toast.makeText(
                                context,
                                if (wasChange) "4-digit StudyVerse PIN updated." else "4-digit StudyVerse PIN set.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    PinDialogMode.VERIFY -> ChatLockManager.verifyPin(context, enteredPin)
                }
                if (ok) {
                    pinDialogMode = null
                    isChangingExistingPin = false
                    val next = pendingVaultAction
                    pendingVaultAction = null
                    next?.invoke()
                }
                ok
            },
            onDismiss = {
                pinDialogMode = null
                isChangingExistingPin = false
                pendingVaultAction = null
            }
        )
    }

    if (showShareNoteSheet) {
        val currentProfile = uiState.currentUserProfile ?: homeUiState.publicProfile
        ShareNoteBottomSheet(
            currentUserProfile = currentProfile,
            existingNote = myActiveNote,
            onDismiss = { showShareNoteSheet = false },
            onSaveNote = { noteText, songTitle, songArtist, audioUrl, clipStartMs, durationSeconds ->
                onSaveUserNote(
                    currentProfile?.displayName.orEmpty(),
                    currentProfile?.photoUrl,
                    noteText,
                    songTitle,
                    songArtist,
                    audioUrl,
                    clipStartMs,
                    durationSeconds
                )
            },
            onDeleteNote = { onDeleteUserNote() },
            onNoteSaved = {
                showShareNoteSheet = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Note shared",
                        duration = SnackbarDuration.Short
                    )
                }
            },
            onNoteDeleted = {
                showShareNoteSheet = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Note removed",
                        duration = SnackbarDuration.Short
                    )
                }
            }
        )
    }

    selectedFriendNote?.let { targetNote ->
        val peerProfile = uiState.peerProfiles[targetNote.authorUid]
            ?: PublicUserDirectory(
                uid = targetNote.authorUid,
                displayName = targetNote.authorName.ifBlank { "Friend" },
                photoUrl = targetNote.authorPhotoUrl
            )
        FriendNoteDetailDialog(
            note = targetNote,
            peerProfile = peerProfile,
            onDismiss = { selectedFriendNote = null },
            onSendQuickReply = { replyText, onSuccess, onFailure ->
                coroutineScope.launch {
                    val existingConvo = uiState.conversations.firstOrNull {
                        it.peerUid(uiState.currentUserId) == targetNote.authorUid
                    }
                    val convoIdResult = if (existingConvo != null) {
                        Result.success(existingConvo.id to existingConvo.participantUids)
                    } else {
                        val myDir = uiState.currentUserProfile ?: homeUiState.publicProfile ?: PublicUserDirectory(
                            uid = uiState.currentUserId,
                            displayName = "StudyVerse Learner"
                        )
                        friendsChatRepository.openOrCreateConversation(myDir, peerProfile)
                            .map { newId -> newId to listOf(uiState.currentUserId, targetNote.authorUid).sorted() }
                    }
                    convoIdResult.fold(
                        onSuccess = { (convoId, participants) ->
                            val previewSource = targetNote.noteText.ifBlank {
                                targetNote.noteSongTitle?.let { "♪ $it" }.orEmpty()
                            }
                            friendsChatRepository.sendMessage(
                                conversationId = convoId,
                                participantUids = participants,
                                text = replyText.trim(),
                                replyPreviewText = if (previewSource.isNotBlank()) "Note: ${previewSource.take(60)}" else null
                            ).fold(
                                onSuccess = {
                                    Toast.makeText(
                                        context,
                                        "Reply sent to ${peerProfile.displayName.substringBefore(' ').ifBlank { "friend" }}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onSuccess()
                                },
                                onFailure = { err ->
                                    onFailure(err.localizedMessage ?: "Could not send reply")
                                }
                            )
                        },
                        onFailure = { err ->
                            onFailure(err.localizedMessage ?: "Could not open chat")
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun SnapInboxTopBar(
    title: String,
    currentUserProfile: PublicUserDirectory?,
    unreadAlertsCount: Int,
    pendingRequestsCount: Int,
    onNavigateBack: () -> Unit,
    onOpenMyProfile: (() -> Unit)?,
    onOpenNotifications: (() -> Unit)?,
    onOpenAddFriends: (() -> Unit)?
) {
    Surface(color = SnapWhite) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            // Left: Back button + Current User's 38.dp Tappable Profile Avatar
            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("friends_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = SnapCharcoal
                    )
                }
                if (onOpenMyProfile != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenMyProfile)
                            .testTag("friends_my_profile_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        PeerAvatar(
                            name = currentUserProfile?.displayName?.ifBlank { "Me" } ?: "Me",
                            photoUrl = currentUserProfile?.photoUrl,
                            size = 38.dp
                        )
                    }
                }
            }

            // Center: Bold "Chat" Title
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = SnapCharcoal,
                maxLines = 1,
                modifier = Modifier.align(Alignment.Center)
            )

            // Right: Notification Bell (#F2F3F5 + red badge) & Yellow Add Friend (#FFFC00 + red badge)
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onOpenNotifications != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenNotifications)
                            .testTag("friends_notifications_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SnapLightGray),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsNone,
                                contentDescription = "Notifications & Activity",
                                tint = SnapCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (unreadAlertsCount > 0) {
                            HeaderRedBadge(
                                count = unreadAlertsCount,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = 2.dp)
                            )
                        }
                    }
                }

                if (onOpenAddFriends != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenAddFriends)
                            .testTag("friends_add_friends_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SnapYellow)
                                .border(0.6.dp, Color(0xFFE5DE00), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = "Add Friends & Contacts",
                                tint = SnapCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (pendingRequestsCount > 0) {
                            HeaderRedBadge(
                                count = pendingRequestsCount,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderRedBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    val label = if (count > 99) "99+" else "$count"
    Box(
        modifier = modifier
            .heightIn(min = 18.dp)
            .widthIn(min = 18.dp)
            .clip(CircleShape)
            .background(SnapRed)
            .border(1.5.dp, SnapWhite, CircleShape)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = SnapWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun SnapPillSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(24.dp),
        color = SnapLightGray
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = SnapMutedText,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search name, @username, or phone",
                        color = SnapMutedText,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = SnapCharcoal,
                        fontSize = 15.sp
                    ),
                    cursorBrush = SolidColor(SnapBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friends_search_input")
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(SnapHairline)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = SnapCharcoal,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SnapAddedMeRow(
    request: FriendRequestDoc,
    onViewProfile: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SnapWhite)
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
            .testTag("added_me_row_${request.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onViewProfile)
        ) {
            PeerAvatar(name = request.senderName, photoUrl = request.senderPhotoUrl, size = 46.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = request.senderName.ifBlank { "StudyVerse Learner" },
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SnapCharcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (request.senderUsername.isNotBlank()) {
                        "@${request.senderUsername} • Added you"
                    } else {
                        "Added you as a friend"
                    },
                    fontSize = 12.5.sp,
                    color = SnapMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SnapYellow,
                    contentColor = SnapCharcoal
                ),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("accept_request_${request.id}")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Accept", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = onReject,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("reject_request_${request.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss request",
                    tint = SnapMutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SnapChatInboxRow(
    conversation: ConversationDoc,
    currentUserId: String,
    peerProfile: PublicUserDirectory?,
    latestCall: CallSessionDoc? = null,
    presenceNowMs: Long,
    isBlocked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onViewProfile: () -> Unit
) {
    val peerName = peerProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: conversation.peerName(currentUserId).ifBlank { "Study Peer" }
    val isMuted = conversation.isMutedBy(currentUserId)
    val isOnline = !isBlocked && peerProfile != null && peerProfile.isActivelyOnline(presenceNowMs)
    val streakDays = peerProfile?.streakDays ?: 0L
    val lastMsgMs = conversation.lastMessageAt?.toDate()?.time
    val callDisplay = remember(latestCall, lastMsgMs, isBlocked) {
        if (isBlocked) null else resolveInboxCallDisplay(latestCall, lastMsgMs ?: 0L)
    }
    val relativeTime = remember(lastMsgMs, callDisplay?.callTimeMs) {
        formatRelativeSnapTime(callDisplay?.callTimeMs ?: lastMsgMs)
    }

    val statusKind = remember(
        isBlocked,
        conversation.lastMessageText,
        conversation.lastMessageSenderUid,
        currentUserId,
        lastMsgMs
    ) {
        when {
            isBlocked -> SnapRowStatusKind.BLOCKED
            conversation.lastMessageText.isBlank() -> SnapRowStatusKind.TAP_TO_CHAT
            conversation.lastMessageSenderUid == currentUserId -> SnapRowStatusKind.DELIVERED
            lastMsgMs != null && (System.currentTimeMillis() - lastMsgMs) <= 86_400_000L ->
                SnapRowStatusKind.NEW_CHAT
            else -> SnapRowStatusKind.RECEIVED
        }
    }

    val statusColor = when (statusKind) {
        SnapRowStatusKind.NEW_CHAT, SnapRowStatusKind.RECEIVED -> SnapRed
        SnapRowStatusKind.DELIVERED, SnapRowStatusKind.TAP_TO_CHAT -> SnapBlue
        SnapRowStatusKind.BLOCKED -> SnapMutedText
    }
    val statusFilled = statusKind == SnapRowStatusKind.NEW_CHAT || statusKind == SnapRowStatusKind.DELIVERED
    val isLastMessageDeliveredToDevice = remember(
        statusKind,
        lastMsgMs,
        peerProfile?.isActivelyOnline(presenceNowMs),
        peerProfile?.updatedAt,
        peerProfile?.lastSeenAt,
        presenceNowMs
    ) {
        if (statusKind != SnapRowStatusKind.DELIVERED) {
            false
        } else {
            val peerUpdatedMs = peerProfile?.updatedAt?.toDate()?.time
            val peerLastSeenMs = peerProfile?.lastSeenAt?.toDate()?.time
            val latestPeerActivityMs = listOfNotNull(peerUpdatedMs, peerLastSeenMs).maxOrNull()
            val isPeerActiveNow = peerProfile?.isActivelyOnline(presenceNowMs) == true &&
                latestPeerActivityMs != null &&
                (presenceNowMs - latestPeerActivityMs) <= PRESENCE_ACTIVE_WINDOW_MS
            val wasSyncedAfterSend = lastMsgMs != null &&
                latestPeerActivityMs != null &&
                latestPeerActivityMs >= lastMsgMs
            isPeerActiveNow || wasSyncedAfterSend
        }
    }
    val baseStatusLabel = when (statusKind) {
        SnapRowStatusKind.NEW_CHAT -> "New Chat"
        SnapRowStatusKind.RECEIVED -> "Received"
        SnapRowStatusKind.DELIVERED -> "Delivered"
        SnapRowStatusKind.TAP_TO_CHAT -> "Tap to chat"
        SnapRowStatusKind.BLOCKED -> "Blocked user"
    }
    val offlineLastSeenHint = when {
        isBlocked || peerProfile == null || isOnline -> null
        else -> peerProfile.formatPresenceLabel(presenceNowMs).takeIf { it.startsWith("Last seen") }
    }
    val activeHeadline = callDisplay?.label ?: baseStatusLabel
    val fullStatusText = buildString {
        append(activeHeadline)
        if (relativeTime.isNotBlank() && (callDisplay != null || statusKind != SnapRowStatusKind.BLOCKED)) {
            append(" • $relativeTime")
        }
        if (offlineLastSeenHint != null) {
            append(" • $offlineLastSeenHint")
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SnapWhite)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 16.dp, end = 6.dp, top = 11.dp, bottom = 11.dp)
            .testTag("conversation_card_${conversation.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Circular Avatar (tappable to inspect peer profile)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(onClick = onViewProfile)
                .testTag("conversation_avatar_${conversation.id}"),
            contentAlignment = Alignment.Center
        ) {
            PeerAvatar(name = peerName, photoUrl = peerProfile?.photoUrl, size = 48.dp)
            if (isOnline) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(SnapOnlineGreen)
                        .border(2.dp, SnapWhite, CircleShape)
                )
            }
        }

        // Bold Name + Call Activity or Square Status Indicator + Streak Badge
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = peerName,
                    fontSize = 16.sp,
                    fontWeight = if (callDisplay?.isMissedStyle == true || statusKind == SnapRowStatusKind.NEW_CHAT) {
                        FontWeight.Bold
                    } else {
                        FontWeight.SemiBold
                    },
                    color = SnapCharcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isMuted) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsOff,
                        contentDescription = "Muted",
                        modifier = Modifier.size(14.dp),
                        tint = SnapMutedText
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (callDisplay != null) {
                    val callTint = if (callDisplay.isMissedStyle) SnapRed else SnapCallTeal
                    Icon(
                        imageVector = when {
                            callDisplay.isVideo -> Icons.Rounded.Videocam
                            callDisplay.isMissedStyle -> Icons.Rounded.CallMissed
                            else -> Icons.Rounded.Call
                        },
                        contentDescription = callDisplay.label,
                        tint = callTint,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = fullStatusText,
                        fontSize = 12.5.sp,
                        fontWeight = if (callDisplay.isMissedStyle) FontWeight.Bold else FontWeight.SemiBold,
                        color = callTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                } else {
                    if (statusKind == SnapRowStatusKind.DELIVERED) {
                        Icon(
                            imageVector = if (isLastMessageDeliveredToDevice) {
                                Icons.Rounded.DoneAll
                            } else {
                                Icons.Rounded.Done
                            },
                            contentDescription = "Delivered",
                            tint = Color(0xFF546E7A),
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        SnapStatusSquareIcon(color = statusColor, filled = statusFilled)
                    }
                    Text(
                        text = fullStatusText,
                        fontSize = 12.5.sp,
                        fontWeight = if (statusKind == SnapRowStatusKind.NEW_CHAT) FontWeight.Bold else FontWeight.Medium,
                        color = if (statusKind == SnapRowStatusKind.NEW_CHAT) SnapRed else SnapMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (isOnline) {
                    Text(
                        text = "•",
                        fontSize = 12.sp,
                        color = SnapMutedText
                    )
                    Text(
                        text = "Online",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SnapOnlineGreen,
                        maxLines = 1
                    )
                }
                if (streakDays > 0L && !isBlocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "•",
                            fontSize = 12.sp,
                            color = SnapMutedText
                        )
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "$streakDays day streak",
                            tint = SnapStreakAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$streakDays",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SnapCharcoal
                        )
                    }
                }
            }
        }

        // Subtle divider + quick Camera button on the right
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(SnapRowDivider)
        )
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("conversation_camera_${conversation.id}")
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = "Open chat with $peerName",
                tint = SnapMutedText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SnapStatusSquareIcon(
    color: Color,
    filled: Boolean
) {
    val shape = RoundedCornerShape(3.dp)
    if (filled) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(shape)
                .background(color)
        )
    } else {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(shape)
                .border(1.8.dp, color, shape)
        )
    }
}

@Composable
private fun SnapNewFriendRow(
    peer: PublicUserDirectory,
    presenceNowMs: Long,
    onClick: () -> Unit,
    onViewProfile: () -> Unit
) {
    val name = peer.displayName.ifBlank { "StudyVerse Learner" }
    val isOnline = peer.isActivelyOnline(presenceNowMs)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SnapWhite)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(onClick = onViewProfile),
            contentAlignment = Alignment.Center
        ) {
            PeerAvatar(name = name, photoUrl = peer.photoUrl, size = 48.dp)
            if (isOnline) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(SnapOnlineGreen)
                        .border(2.dp, SnapWhite, CircleShape)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = name,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = SnapCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SnapStatusSquareIcon(color = SnapBlue, filled = false)
                if (isOnline) {
                    Text(
                        text = "Online",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SnapOnlineGreen,
                        maxLines = 1
                    )
                    Text(
                        text = "• Tap to chat",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = SnapMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    val offlineHint = peer.formatPresenceLabel(presenceNowMs)
                        .takeIf { it.startsWith("Last seen") }
                        ?: "Tap to chat"
                    Text(
                        text = "New Friend • $offlineHint",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = SnapMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(SnapRowDivider)
        )
        IconButton(
            onClick = onClick,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = "Start chat with $name",
                tint = SnapMutedText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}


@Composable
private fun PeerDirectoryRow(
    peer: PublicUserDirectory,
    presenceNowMs: Long,
    isFriend: Boolean,
    incomingRequest: FriendRequestDoc?,
    outgoingRequest: FriendRequestDoc?,
    onViewProfile: () -> Unit,
    onSendRequest: () -> Unit,
    onAcceptRequest: () -> Unit,
    onOpenChat: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SnapWhite)
            .padding(horizontal = 16.dp, vertical = 11.dp)
            .testTag("peer_card_${peer.uid}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PeerIdentityRow(
            peer = peer,
            presenceNowMs = presenceNowMs,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onViewProfile)
                .padding(vertical = 2.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        when {
            isFriend -> FilledTonalButton(
                onClick = onOpenChat,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = SnapLightGray,
                    contentColor = SnapCharcoal
                ),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Chat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            incomingRequest != null -> Button(
                onClick = onAcceptRequest,
                colors = ButtonDefaults.buttonColors(containerColor = SnapBlue, contentColor = SnapWhite),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Accept", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            outgoingRequest != null -> Surface(
                shape = RoundedCornerShape(999.dp),
                color = SnapLightGray
            ) {
                Text(
                    text = "Added",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SnapMutedText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            else -> Button(
                onClick = onSendRequest,
                colors = ButtonDefaults.buttonColors(containerColor = SnapCharcoal, contentColor = SnapWhite),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_friend_${peer.uid}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("Add", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PhoneContactsInviteCard(
    hasPermission: Boolean,
    permissionDeniedNotice: Boolean,
    isLoading: Boolean,
    contacts: List<DevicePhoneContact>,
    totalContactsCount: Int,
    onRequestContactsPermission: () -> Unit,
    onInviteContact: (DevicePhoneContact) -> Unit,
    onShareGeneralInvite: () -> Unit,
    onViewAllContacts: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("phone_contacts_invite_section"),
        shape = RoundedCornerShape(18.dp),
        color = SnapOffWhite,
        border = BorderStroke(1.dp, SnapHairline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SnapBlue.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contacts,
                            contentDescription = null,
                            tint = SnapBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Invite from Phone Contacts",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SnapCharcoal
                        )
                        Text(
                            text = if (hasPermission) {
                                if (totalContactsCount > 0) {
                                    "$totalContactsCount contacts ready to invite"
                                } else {
                                    "Invite study friends via WhatsApp or SMS"
                                }
                            } else {
                                "Connect with friends from your phone contacts"
                            },
                            fontSize = 12.5.sp,
                            color = SnapMutedText
                        )
                    }
                }
                if (hasPermission && onViewAllContacts != null && totalContactsCount > contacts.size) {
                    TextButton(
                        onClick = onViewAllContacts,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("See All", color = SnapBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!hasPermission) {
                if (permissionDeniedNotice) {
                    Text(
                        text = "Contacts permission wasn't granted. You can still share an invite link directly or allow Contacts access anytime.",
                        fontSize = 12.5.sp,
                        color = SnapMutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRequestContactsPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = SnapCharcoal, contentColor = SnapWhite),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("allow_contacts_button"),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contacts,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Find Contacts", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onShareGeneralInvite,
                        border = BorderStroke(1.dp, SnapHairline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SnapWhite,
                            contentColor = SnapCharcoal
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("share_general_invite_button"),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Invite")
                    }
                }
            } else if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = SnapBlue,
                    trackColor = SnapLightGray
                )
            } else if (contacts.isEmpty()) {
                Text(
                    text = "No saved phone contacts found on this device. Share a direct invite link to connect with study buddies.",
                    fontSize = 12.5.sp,
                    color = SnapMutedText
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onShareGeneralInvite,
                    border = BorderStroke(1.dp, SnapHairline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SnapWhite,
                        contentColor = SnapCharcoal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("share_general_invite_button"),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share StudyVerse Invite")
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    contacts.forEach { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_contact_row_${contact.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                PeerAvatar(name = contact.displayName, photoUrl = null, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SnapCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = contact.phoneNumber,
                                        fontSize = 12.sp,
                                        color = SnapMutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { onInviteContact(contact) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = SnapLightGray,
                                    contentColor = SnapCharcoal
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("invite_contact_${contact.id}"),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Invite", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationsActivitySheet(
    currentUserId: String,
    incomingRequests: List<FriendRequestDoc>,
    acceptedRequests: List<FriendRequestDoc>,
    recentCalls: List<CallSessionDoc>,
    unreadIncomingChats: List<ConversationDoc>,
    storyNoteAlerts: List<FriendActivityNotification> = emptyList(),
    peerProfiles: Map<String, PublicUserDirectory>,
    onAcceptRequest: (FriendRequestDoc) -> Unit,
    onRejectRequest: (String) -> Unit,
    onOpenConversationById: (String) -> Unit,
    onOpenPeerChat: (PublicUserDirectory) -> Unit,
    onCallBackPeer: (String, PublicUserDirectory?, CallMediaType) -> Unit,
    onSendQuickReply: (ConversationDoc, String, () -> Unit) -> Unit,
    onViewProfile: (PublicUserDirectory) -> Unit,
    onDeleteCallItem: (CallSessionDoc) -> Unit,
    onDeleteChatAlert: (ConversationDoc) -> Unit,
    onDeleteAcceptedAlert: (FriendRequestDoc) -> Unit,
    onOpenStoryNoteAlert: (FriendActivityNotification) -> Unit = {},
    onDismissStoryNoteAlert: (FriendActivityNotification) -> Unit = {},
    onClearAllActivity: () -> Unit,
    onMarkAlertsRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableStateOf(NotificationActivityTab.ALL) }
    var expandedCallId by remember { mutableStateOf<String?>(null) }
    var expandedReplyConvoId by remember { mutableStateOf<String?>(null) }
    val replyDrafts = remember { mutableStateMapOf<String, String>() }

    val requestsCount = incomingRequests.size
    val callsCount = recentCalls.size
    val otherCount = unreadIncomingChats.size + acceptedRequests.size + storyNoteAlerts.size
    val clearableCount = callsCount + otherCount
    val totalCount = requestsCount + clearableCount

    val showRequestsSection = (selectedTab == NotificationActivityTab.ALL ||
        selectedTab == NotificationActivityTab.REQUESTS) && incomingRequests.isNotEmpty()
    val showCallsSection = (selectedTab == NotificationActivityTab.ALL ||
        selectedTab == NotificationActivityTab.CALLS) && recentCalls.isNotEmpty()
    val showStoryNoteSection = (selectedTab == NotificationActivityTab.ALL ||
        selectedTab == NotificationActivityTab.OTHER) && storyNoteAlerts.isNotEmpty()
    val showChatsSection = (selectedTab == NotificationActivityTab.ALL ||
        selectedTab == NotificationActivityTab.OTHER) && unreadIncomingChats.isNotEmpty()
    val showAcceptedSection = (selectedTab == NotificationActivityTab.ALL ||
        selectedTab == NotificationActivityTab.OTHER) && acceptedRequests.isNotEmpty()
    val hasVisibleItems = showRequestsSection || showCallsSection || showStoryNoteSection || showChatsSection || showAcceptedSection

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SnapWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .testTag("notifications_activity_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Notifications & Activity",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SnapCharcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (clearableCount > 0) {
                        TextButton(
                            onClick = {
                                expandedCallId = null
                                expandedReplyConvoId = null
                                onClearAllActivity()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("notif_clear_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear all activity",
                                tint = SnapRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Clear All", color = SnapRed, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        }
                    } else if (totalCount > 0) {
                        TextButton(
                            onClick = onMarkAlertsRead,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Mark seen", color = SnapBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SnapCharcoal)
                    }
                }
            }

            // Top Filter Tabs: All, Requests, Calls, Other
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotificationActivityTab.entries.forEach { tab ->
                    val count = when (tab) {
                        NotificationActivityTab.ALL -> totalCount
                        NotificationActivityTab.REQUESTS -> requestsCount
                        NotificationActivityTab.CALLS -> callsCount
                        NotificationActivityTab.OTHER -> otherCount
                    }
                    val isSelected = selectedTab == tab
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) SnapActiveTabDark else SnapLightGray,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedTab = tab }
                            .testTag("notif_tab_${tab.name.lowercase(Locale.US)}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${tab.label} ($count)",
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) SnapWhite else SnapCharcoal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (!hasVisibleItems) {
                val emptyTitle = when (selectedTab) {
                    NotificationActivityTab.ALL -> "You're all caught up"
                    NotificationActivityTab.REQUESTS -> "No pending friend requests"
                    NotificationActivityTab.CALLS -> "No calls in the last 24 hours"
                    NotificationActivityTab.OTHER -> "No new chat or connection alerts"
                }
                val emptyBody = when (selectedTab) {
                    NotificationActivityTab.ALL -> "Friend requests, calls, and new message activity from the last 24 hours appear here."
                    NotificationActivityTab.REQUESTS -> "Incoming friend requests remain here until you accept or decline them."
                    NotificationActivityTab.CALLS -> "Missed, incoming, outgoing, and declined calls expire automatically after 24 hours."
                    NotificationActivityTab.OTHER -> "Unread incoming chats and accepted friend connections from the last 24 hours appear here."
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SnapOffWhite,
                    border = BorderStroke(1.dp, SnapHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = SnapMutedText,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = emptyTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SnapCharcoal
                        )
                        Text(
                            text = emptyBody,
                            fontSize = 13.sp,
                            color = SnapMutedText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (showRequestsSection) {
                Text(
                    text = "FRIEND REQUESTS (${incomingRequests.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = SnapMutedText
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SnapOffWhite,
                    border = BorderStroke(1.dp, SnapHairline)
                ) {
                    Column {
                        incomingRequests.forEachIndexed { idx, req ->
                            if (idx > 0) {
                                HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                            }
                            val senderProfile = peerProfiles[req.senderUid] ?: PublicUserDirectory(
                                uid = req.senderUid,
                                displayName = req.senderName,
                                username = req.senderUsername,
                                photoUrl = req.senderPhotoUrl
                            )
                            SnapAddedMeRow(
                                request = req,
                                onViewProfile = { onViewProfile(senderProfile) },
                                onAccept = { onAcceptRequest(req) },
                                onReject = { onRejectRequest(req.id) }
                            )
                        }
                    }
                }
            }

            if (showCallsSection) {
                Text(
                    text = "RECENT CALLS (${recentCalls.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = SnapMutedText
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SnapOffWhite,
                    border = BorderStroke(1.dp, SnapHairline)
                ) {
                    Column {
                        recentCalls.forEachIndexed { idx, call ->
                            if (idx > 0) {
                                HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                            }
                            val isVideo = call.resolveMediaType() == CallMediaType.VIDEO
                            val peerUid = if (call.callerUid == currentUserId) call.calleeUid else call.callerUid
                            val fallbackPeerName = if (call.callerUid == currentUserId) {
                                call.calleeName
                            } else {
                                call.callerName
                            }
                            val peerProfile = peerProfiles[peerUid] ?: PublicUserDirectory(
                                uid = peerUid,
                                displayName = fallbackPeerName.ifBlank { "Study Peer" }
                            )
                            val peerName = peerProfile.displayName.ifBlank { "Study Peer" }
                            val statusLabel = resolveCallActivityStatusLabel(call, currentUserId)
                            val isMissedStyle = statusLabel == "Missed" || statusLabel == "Declined"
                            val relTime = formatRelativeSnapTime((call.updatedAt ?: call.createdAt)?.toDate()?.time)
                            val resolvedConvoId = call.conversationId.ifBlank {
                                if (peerUid.isNotBlank() && currentUserId.isNotBlank()) {
                                    deterministicPairId(currentUserId, peerUid)
                                } else {
                                    ""
                                }
                            }
                            val callTint = when (statusLabel) {
                                "Missed", "Declined" -> SnapRed
                                "Incoming" -> SnapOnlineGreen
                                else -> SnapCallTeal
                            }
                            val directionIcon = when (statusLabel) {
                                "Missed", "Declined" -> Icons.Rounded.CallMissed
                                "Outgoing" -> Icons.Rounded.CallMade
                                else -> Icons.Rounded.CallReceived
                            }

                            val isExpanded = expandedCallId == call.id
                            val callTypeLabel = if (isVideo) "Video Call" else "Audio Call"
                            val callTimeMs = (call.createdAt ?: call.updatedAt)?.toDate()?.time
                            val formattedDateTime = remember(callTimeMs) {
                                if (callTimeMs != null && callTimeMs > 0L) {
                                    SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(callTimeMs))
                                } else {
                                    "Just now"
                                }
                            }
                            val durationLabel = remember(call) { formatCallDurationLabel(call) }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedCallId = if (isExpanded) null else call.id
                                        }
                                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                                        .testTag("notif_call_row_${call.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(modifier = Modifier.size(44.dp)) {
                                        PeerAvatar(
                                            name = peerName,
                                            photoUrl = peerProfile.photoUrl,
                                            size = 42.dp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(SnapWhite)
                                                .border(1.dp, SnapHairline, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = directionIcon,
                                                contentDescription = statusLabel,
                                                tint = callTint,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = peerName,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SnapCharcoal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(statusLabel)
                                                append(" ")
                                                append(callTypeLabel)
                                                if (relTime.isNotBlank()) append(" • $relTime")
                                            },
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isMissedStyle) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isMissedStyle) SnapRed else SnapMutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isExpanded) "Collapse call details" else "Expand call details",
                                        tint = SnapMutedText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (expandedCallId == call.id) expandedCallId = null
                                            onDeleteCallItem(call)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("notif_delete_call_${call.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete call record",
                                            tint = SnapMutedText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = SnapWhite,
                                        border = BorderStroke(1.dp, SnapHairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                                            .testTag("notif_call_details_inline_${call.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CallDetailMetadataRow(label = "Call Type", value = callTypeLabel)
                                            HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                                            CallDetailMetadataRow(label = "Status", value = statusLabel, valueColor = callTint)
                                            HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                                            CallDetailMetadataRow(label = "Date & Time", value = formattedDateTime)
                                            HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                                            CallDetailMetadataRow(label = "Duration", value = durationLabel)

                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        if (resolvedConvoId.isNotBlank()) {
                                                            onCallBackPeer(resolvedConvoId, peerProfile, CallMediaType.AUDIO)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    colors = ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = SnapOnlineGreen.copy(alpha = 0.16f),
                                                        contentColor = SnapOnlineGreen
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("notif_call_audio_${call.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Call,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Audio Call", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Button(
                                                    onClick = {
                                                        if (resolvedConvoId.isNotBlank()) {
                                                            onCallBackPeer(resolvedConvoId, peerProfile, CallMediaType.VIDEO)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = SnapBlue,
                                                        contentColor = SnapWhite
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("notif_call_video_${call.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Videocam,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Video Call", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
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

            if (showChatsSection) {
                Text(
                    text = "NEW CHATS (${unreadIncomingChats.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = SnapMutedText
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SnapOffWhite,
                    border = BorderStroke(1.dp, SnapHairline)
                ) {
                    Column {
                        unreadIncomingChats.take(8).forEachIndexed { idx, convo ->
                            if (idx > 0) {
                                HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                            }
                            val peerUid = convo.peerUid(currentUserId)
                            val peerProfile = peerProfiles[peerUid]
                            val peerName = peerProfile?.displayName?.takeIf { it.isNotBlank() }
                                ?: convo.peerName(currentUserId).ifBlank { "Study Peer" }
                            val relTime = formatRelativeSnapTime(convo.lastMessageAt?.toDate()?.time)
                            val isReplyExpanded = expandedReplyConvoId == convo.id
                            val draftText = replyDrafts[convo.id].orEmpty()

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenConversationById(convo.id) }
                                        .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PeerAvatar(
                                        name = peerName,
                                        photoUrl = peerProfile?.photoUrl,
                                        size = 40.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = peerName,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SnapCharcoal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(convo.lastMessageText.ifBlank { "New message" })
                                                if (relTime.isNotBlank()) append(" • $relTime")
                                            },
                                            fontSize = 12.5.sp,
                                            color = SnapMutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isReplyExpanded) SnapActiveTabDark else SnapBlue.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                expandedReplyConvoId = if (isReplyExpanded) null else convo.id
                                            }
                                            .testTag("notif_reply_toggle_${convo.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isReplyExpanded) "Close" else "Reply",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isReplyExpanded) SnapWhite else SnapBlue
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (expandedReplyConvoId == convo.id) expandedReplyConvoId = null
                                            onDeleteChatAlert(convo)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("notif_delete_chat_${convo.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete chat alert",
                                            tint = SnapMutedText,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isReplyExpanded) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 12.dp, bottom = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = draftText,
                                            onValueChange = { replyDrafts[convo.id] = it },
                                            placeholder = { Text("Write a reply...", fontSize = 13.5.sp) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("notif_reply_input_${convo.id}")
                                        )
                                        Button(
                                            onClick = {
                                                val textToSend = draftText.trim()
                                                if (textToSend.isNotBlank()) {
                                                    onSendQuickReply(convo, textToSend) {
                                                        replyDrafts.remove(convo.id)
                                                        if (expandedReplyConvoId == convo.id) {
                                                            expandedReplyConvoId = null
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = draftText.isNotBlank(),
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SnapBlue,
                                                contentColor = SnapWhite
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("notif_reply_send_${convo.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Send reply",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Send", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showAcceptedSection) {
                Text(
                    text = "ACCEPTED REQUESTS (${acceptedRequests.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = SnapMutedText
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SnapOffWhite,
                    border = BorderStroke(1.dp, SnapHairline)
                ) {
                    Column {
                        acceptedRequests.forEachIndexed { idx, req ->
                            if (idx > 0) {
                                HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                            }
                            val isOutgoingAccepted = req.senderUid == currentUserId
                            val otherUid = if (isOutgoingAccepted) req.receiverUid else req.senderUid
                            val otherName = peerProfiles[otherUid]?.displayName?.takeIf { it.isNotBlank() }
                                ?: if (isOutgoingAccepted) req.receiverName else req.senderName
                            val otherUsername = peerProfiles[otherUid]?.username?.takeIf { it.isNotBlank() }
                                ?: if (isOutgoingAccepted) req.receiverUsername else req.senderUsername
                            val peerObj = peerProfiles[otherUid] ?: PublicUserDirectory(
                                uid = otherUid,
                                displayName = otherName,
                                username = otherUsername,
                                photoUrl = if (isOutgoingAccepted) null else req.senderPhotoUrl
                            )
                            val relTime = formatRelativeSnapTime((req.updatedAt ?: req.createdAt)?.toDate()?.time)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPeerChat(peerObj) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(SnapOnlineGreen.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HowToReg,
                                        contentDescription = null,
                                        tint = SnapOnlineGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isOutgoingAccepted) {
                                            "$otherName accepted your friend request"
                                        } else {
                                            "You and $otherName are now friends"
                                        },
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SnapCharcoal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (relTime.isNotBlank()) {
                                        Text(
                                            text = relTime,
                                            fontSize = 12.sp,
                                            color = SnapMutedText
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteAcceptedAlert(req) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("notif_delete_accepted_${req.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete notification",
                                        tint = SnapMutedText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showStoryNoteSection) {
                Text(
                    text = "STORIES & NOTES (${storyNoteAlerts.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = SnapMutedText
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SnapOffWhite,
                    border = BorderStroke(1.dp, SnapHairline)
                ) {
                    Column {
                        storyNoteAlerts.forEachIndexed { idx, alertItem ->
                            if (idx > 0) {
                                HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                            }
                            val peerProfile = peerProfiles[alertItem.senderId]
                            val resolvedName = peerProfile?.displayName?.takeIf { it.isNotBlank() }
                                ?: alertItem.senderName.ifBlank { "Friend" }
                            val resolvedPhoto = peerProfile?.photoUrl?.takeIf { it.isNotBlank() }
                                ?: alertItem.senderPhoto
                            val headline = when (alertItem.type) {
                                "story" -> "New Story from $resolvedName"
                                "story_like" -> "$resolvedName liked your story"
                                else -> "$resolvedName shared a new Note"
                            }
                            val relTime = formatRelativeSnapTime(alertItem.createdAtMs)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (alertItem.type == "note" || alertItem.type == "story_like") {
                                            onOpenStoryNoteAlert(alertItem)
                                        } else {
                                            onDismissStoryNoteAlert(alertItem)
                                        }
                                    }
                                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                                    .testTag("notif_story_note_row_${alertItem.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PeerAvatar(
                                    name = resolvedName,
                                    photoUrl = resolvedPhoto,
                                    size = 40.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = headline,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SnapCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subLine = buildString {
                                        if (alertItem.previewText.isNotBlank()) {
                                            append(alertItem.previewText)
                                        }
                                        if (relTime.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(relTime)
                                        }
                                    }
                                    if (subLine.isNotBlank()) {
                                        Text(
                                            text = subLine,
                                            fontSize = 12.5.sp,
                                            color = SnapMutedText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (alertItem.type == "story_like") {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "Story liked",
                                        tint = Color(0xFFFF2D55),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDismissStoryNoteAlert(alertItem) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("notif_dismiss_story_note_${alertItem.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Mark notification read",
                                        tint = SnapMutedText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CallDetailMetadataRow(
    label: String,
    value: String,
    valueColor: Color = SnapCharcoal
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = SnapMutedText,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            color = valueColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddFriendsAndContactsSheet(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isSearchingUsers: Boolean,
    incomingRequests: List<FriendRequestDoc>,
    outgoingRequests: List<FriendRequestDoc>,
    suggestedLearners: List<PublicUserDirectory>,
    peerProfiles: Map<String, PublicUserDirectory>,
    presenceNowMs: Long,
    hasContactsPermission: Boolean,
    permissionDeniedNotice: Boolean,
    isLoadingContacts: Boolean,
    contacts: List<DevicePhoneContact>,
    onRequestContactsPermission: () -> Unit,
    onInviteContact: (DevicePhoneContact) -> Unit,
    onShareGeneralInvite: () -> Unit,
    onAcceptRequest: (FriendRequestDoc) -> Unit,
    onRejectRequest: (String) -> Unit,
    onSendRequest: (PublicUserDirectory) -> Unit,
    onViewProfile: (PublicUserDirectory) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val q = searchQuery.trim().lowercase(Locale.getDefault())
    val displayedSuggested = remember(suggestedLearners, q) {
        if (q.isEmpty()) {
            suggestedLearners
        } else {
            suggestedLearners.filter {
                it.displayName.lowercase(Locale.getDefault()).contains(q) ||
                    it.username.lowercase(Locale.getDefault()).contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SnapWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("add_friends_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SnapYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = SnapCharcoal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Add Friends",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = SnapCharcoal
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SnapCharcoal)
                }
            }

            SnapPillSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth()
            )

            if (isSearchingUsers) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = SnapBlue,
                    trackColor = SnapLightGray
                )
            }

            // 1. Added Me
            if (incomingRequests.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ADDED ME (${incomingRequests.size})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = SnapMutedText
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SnapOffWhite,
                        border = BorderStroke(1.dp, SnapHairline)
                    ) {
                        Column {
                            incomingRequests.forEachIndexed { idx, req ->
                                if (idx > 0) {
                                    HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                                }
                                val senderProfile = peerProfiles[req.senderUid] ?: PublicUserDirectory(
                                    uid = req.senderUid,
                                    displayName = req.senderName,
                                    username = req.senderUsername,
                                    photoUrl = req.senderPhotoUrl
                                )
                                SnapAddedMeRow(
                                    request = req,
                                    onViewProfile = { onViewProfile(senderProfile) },
                                    onAccept = { onAcceptRequest(req) },
                                    onReject = { onRejectRequest(req.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 2. Quick Add
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "QUICK ADD",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = SnapMutedText
                )
                if (displayedSuggested.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SnapOffWhite,
                        border = BorderStroke(1.dp, SnapHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (q.isNotBlank()) {
                                "No matching StudyVerse learners found for \"$searchQuery\"."
                            } else {
                                "No new suggested learners right now. Invite your friends below from Phone Contacts."
                            },
                            fontSize = 13.sp,
                            color = SnapMutedText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SnapOffWhite,
                        border = BorderStroke(1.dp, SnapHairline)
                    ) {
                        Column {
                            displayedSuggested.take(20).forEachIndexed { idx, peer ->
                                if (idx > 0) {
                                    HorizontalDivider(color = SnapHairline, thickness = 0.6.dp)
                                }
                                val outgoingReq = outgoingRequests.firstOrNull { it.receiverUid == peer.uid }
                                QuickAddSheetRow(
                                    peer = peer,
                                    presenceNowMs = presenceNowMs,
                                    isOutgoingPending = outgoingReq != null,
                                    onViewProfile = { onViewProfile(peer) },
                                    onSendRequest = { onSendRequest(peer) }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Invite from Phone Contacts
            PhoneContactsInviteCard(
                hasPermission = hasContactsPermission,
                permissionDeniedNotice = permissionDeniedNotice,
                isLoading = isLoadingContacts,
                contacts = contacts,
                totalContactsCount = contacts.size,
                onRequestContactsPermission = onRequestContactsPermission,
                onInviteContact = onInviteContact,
                onShareGeneralInvite = onShareGeneralInvite,
                onViewAllContacts = null
            )

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun QuickAddSheetRow(
    peer: PublicUserDirectory,
    presenceNowMs: Long,
    isOutgoingPending: Boolean,
    onViewProfile: () -> Unit,
    onSendRequest: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SnapWhite)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("quick_add_row_${peer.uid}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PeerIdentityRow(
            peer = peer,
            presenceNowMs = presenceNowMs,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onViewProfile)
                .padding(vertical = 2.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        if (isOutgoingPending) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SnapLightGray
            ) {
                Text(
                    text = "Added",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SnapMutedText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        } else {
            FilledTonalButton(
                onClick = onSendRequest,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = SnapLightGray,
                    contentColor = SnapCharcoal
                ),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_friend_${peer.uid}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PeerProfileBottomSheet(
    peer: PublicUserDirectory,
    presenceNowMs: Long = System.currentTimeMillis(),
    isSelf: Boolean = false,
    isFriend: Boolean = false,
    friendsSince: Timestamp? = null,
    hasIncomingRequest: Boolean = false,
    hasOutgoingRequest: Boolean = false,
    isBlocked: Boolean = false,
    isBlockedByPeer: Boolean = false,
    currentChatThemeId: String = ChatThemePreset.DEFAULT.id,
    onSelectChatTheme: ((ChatThemePreset) -> Unit)? = null,
    onAudioCallClick: (() -> Unit)? = null,
    onVideoCallClick: (() -> Unit)? = null,
    onMessageClick: (() -> Unit)? = null,
    onAddFriendClick: (() -> Unit)? = null,
    onAcceptRequestClick: (() -> Unit)? = null,
    onUnfriendClick: (() -> Unit)? = null,
    onUnblockClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val displayName = peer.displayName.ifBlank { "StudyVerse Learner" }
    val level = (peer.xpPoints / 100L) + 1L
    val isRestricted = isBlocked || isBlockedByPeer
    val currentUid = remember { runCatching { Firebase.auth.currentUser?.uid.orEmpty() }.getOrDefault("") }
    val pairConvoId = remember(currentUid, peer.uid, isSelf) {
        if (!isSelf && currentUid.isNotBlank() && peer.uid.isNotBlank() && currentUid != peer.uid) {
            deterministicPairId(currentUid, peer.uid)
        } else {
            ""
        }
    }
    val sharedMediaState by produceState<Pair<Boolean, List<ChatMessageDoc>>>(
        initialValue = true to emptyList(),
        key1 = pairConvoId,
        key2 = currentUid,
        key3 = isRestricted
    ) {
        if (isSelf || isRestricted || pairConvoId.isBlank() || currentUid.isBlank()) {
            value = false to emptyList()
            return@produceState
        }
        val db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
        db.collection("conversations")
            .document(pairConvoId)
            .collection("messages")
            .whereArrayContains("participantUids", currentUid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        ChatMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.filter { msg ->
                    !msg.isDeleted &&
                        currentUid !in msg.deletedFor &&
                        (msg.messageType == "image" || msg.messageType == "video") &&
                        !msg.mediaUrl.isNullOrBlank() &&
                        !msg.isViewLimitedMedia
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }
            .collect { mediaList ->
                value = false to mediaList
            }
    }
    val isLoadingSharedMedia = sharedMediaState.first
    val sharedMediaItems = sharedMediaState.second
    var showSharedMediaGallery by remember { mutableStateOf(false) }
    var previewMediaItem by remember { mutableStateOf<ChatMessageDoc?>(null) }

    val isActivelyOnline = !isRestricted && peer.isActivelyOnline(presenceNowMs)
    val presenceLabel = when {
        isBlocked -> "You blocked this user"
        isBlockedByPeer -> "You are unavailable to this user"
        else -> peer.formatPresenceLabel(presenceNowMs)
    }
    val friendsSinceLabel = remember(friendsSince, isFriend, isSelf) {
        when {
            isSelf -> "You"
            friendsSince != null -> SimpleDateFormat("MMM yyyy", Locale.getDefault())
                .format(friendsSince.toDate())
            isFriend -> "Friends"
            else -> "Not yet"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SnapWhite,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            // Full-bleed edge-to-edge cover banner with overlapping circular avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("peer_profile_full_bleed_header")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                ) {
                    if (!peer.coverPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = peer.coverPhotoUrl,
                            contentDescription = "$displayName cover photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x38000000), Color(0x18000000), Color(0x72000000))
                                    )
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(StudyVerseTheme.extended.brandGradient)
                        )
                    }

                    // Subtle translucent sheet handle overlaid at top center of the full-bleed cover
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.72f))
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(top = 124.dp, start = 20.dp)
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(SnapWhite)
                        .border(4.dp, SnapWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!peer.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = peer.photoUrl,
                            contentDescription = "$displayName profile photo",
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
                                .background(StudyVerseTheme.extended.brandGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayName.take(1).uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                    }

                    if (isActivelyOnline) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .align(Alignment.BottomEnd)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(SnapOnlineGreen)
                                .border(2.5.dp, SnapWhite, CircleShape)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = displayName,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = SnapCharcoal,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            text = presenceLabel,
                            color = when {
                                isBlocked -> SnapRed
                                isActivelyOnline -> SnapOnlineGreen
                                else -> SnapBlue
                            }
                        )
                    }
                    if (peer.username.isNotBlank()) {
                        Text(
                            text = "@${peer.username}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = SnapBlue
                        )
                    }
                }

                // Unique Friendship Connection Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SnapOffWhite,
                    border = BorderStroke(1.dp, SnapBlue.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("peer_friendship_connection_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Friendship Connection",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SnapCharcoal
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isFriend) SnapOnlineGreen.copy(alpha = 0.14f) else SnapBlue.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = if (isFriend) "Connected" else "Study Peer",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isFriend) SnapOnlineGreen else SnapBlue,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = SnapWhite,
                                border = BorderStroke(1.dp, SnapHairline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${peer.streakDays}d 🔥",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SnapCharcoal,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Chat Streak",
                                        fontSize = 11.sp,
                                        color = SnapMutedText,
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = SnapWhite,
                                border = BorderStroke(1.dp, SnapHairline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Lv.$level",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SnapBlue,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${peer.xpPoints} XP",
                                        fontSize = 11.sp,
                                        color = SnapMutedText,
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = SnapWhite,
                                border = BorderStroke(1.dp, SnapHairline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = friendsSinceLabel,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SnapCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Friends Since",
                                        fontSize = 11.sp,
                                        color = SnapMutedText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (!isSelf && !isRestricted && (onAudioCallClick != null || onVideoCallClick != null)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (onAudioCallClick != null) {
                                    FilledTonalButton(
                                        onClick = onAudioCallClick,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = SnapOnlineGreen.copy(alpha = 0.14f),
                                            contentColor = Color(0xFF047857)
                                        ),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("peer_profile_audio_call_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "Audio call $displayName",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Audio Call", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                }
                                if (onVideoCallClick != null) {
                                    FilledTonalButton(
                                        onClick = onVideoCallClick,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = SnapBlue.copy(alpha = 0.14f),
                                            contentColor = SnapBlue
                                        ),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("peer_profile_video_call_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Videocam,
                                            contentDescription = "Video call $displayName",
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Video Call", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isSelf && !isRestricted) {
                    SharedChatMediaCard(
                        mediaItems = sharedMediaItems,
                        isLoading = isLoadingSharedMedia,
                        onMediaClick = { item -> previewMediaItem = item },
                        onMoreClick = { showSharedMediaGallery = true }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SnapOffWhite,
                    border = BorderStroke(1.dp, SnapHairline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "Bio",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SnapMutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val cleanBio = peer.bio.trim()
                        Text(
                            text = cleanBio.ifBlank { "No bio added yet." },
                            fontSize = 14.sp,
                            fontStyle = if (cleanBio.isBlank()) FontStyle.Italic else FontStyle.Normal,
                            color = if (cleanBio.isBlank()) SnapMutedText else SnapCharcoal
                        )
                    }
                }

            if (!isSelf && !isRestricted && onSelectChatTheme != null) {
                val activeTheme = ChatThemePreset.fromId(currentChatThemeId)
                PeerChatThemeSelectorSection(
                    selectedTheme = activeTheme,
                    onSelectTheme = onSelectChatTheme
                )
            }

            if (!isSelf && isBlocked && onUnblockClick != null) {
                Button(
                    onClick = onUnblockClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SnapBlue,
                        contentColor = SnapWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("peer_profile_unblock_button"),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text("Unblock User", fontWeight = FontWeight.Bold)
                }
            }

            if (!isSelf && !isRestricted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onMessageClick != null) {
                        Button(
                            onClick = onMessageClick,
                            colors = ButtonDefaults.buttonColors(containerColor = SnapBlue, contentColor = SnapWhite),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("peer_profile_message_button"),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forum,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Chat", fontWeight = FontWeight.Bold)
                        }
                    }

                    when {
                        isFriend -> OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, SnapHairline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SnapCharcoal),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Friends")
                        }

                        hasIncomingRequest && onAcceptRequestClick != null -> Button(
                            onClick = onAcceptRequestClick,
                            colors = ButtonDefaults.buttonColors(containerColor = SnapCharcoal, contentColor = SnapWhite),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("peer_profile_accept_button"),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text("Accept Request", textAlign = TextAlign.Center)
                        }

                        hasOutgoingRequest -> OutlinedButton(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text("Pending")
                        }

                        onAddFriendClick != null -> FilledTonalButton(
                            onClick = onAddFriendClick,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SnapLightGray,
                                contentColor = SnapCharcoal
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("peer_profile_add_friend_button"),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Friend")
                        }
                    }
                }
            }

            if (!isSelf && !isRestricted && isFriend && onUnfriendClick != null) {
                OutlinedButton(
                    onClick = onUnfriendClick,
                    border = BorderStroke(1.dp, SnapRed.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SnapRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("peer_profile_unfriend_button"),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonRemove,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unfriend", fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, SnapHairline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SnapCharcoal),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("peer_profile_close_button"),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text("Close")
            }
            Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (showSharedMediaGallery) {
        SharedChatMediaGalleryDialog(
            peerName = displayName,
            mediaItems = sharedMediaItems,
            onMediaClick = { item -> previewMediaItem = item },
            onDismiss = { showSharedMediaGallery = false }
        )
    }

    previewMediaItem?.let { item ->
        SharedChatMediaFullscreenPreviewDialog(
            message = item,
            senderLabel = if (item.senderUid == currentUid) "You" else displayName,
            onDismiss = { previewMediaItem = null }
        )
    }
}

private enum class SharedMediaFilterTab(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos")
}

private fun resolveSharedMediaThumbnailModel(message: ChatMessageDoc): String {
    val rawUrl = message.mediaUrl.orEmpty()
    if (message.messageType != "video") return rawUrl
    // Request an image frame from Cloudinary video URLs when applicable
    return if (rawUrl.contains("/video/upload/") && rawUrl.contains(".")) {
        rawUrl.substringBeforeLast('.') + ".jpg"
    } else {
        rawUrl
    }
}

@Composable
private fun SharedChatMediaCard(
    mediaItems: List<ChatMessageDoc>,
    isLoading: Boolean,
    onMediaClick: (ChatMessageDoc) -> Unit,
    onMoreClick: () -> Unit
) {
    val latestItems = remember(mediaItems) { mediaItems.take(6) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SnapOffWhite,
        border = BorderStroke(1.dp, SnapHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("peer_shared_media_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = SnapBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Shared Photos & Videos",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SnapCharcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (mediaItems.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SnapBlue.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${mediaItems.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SnapBlue,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onMoreClick,
                    shape = RoundedCornerShape(999.dp),
                    color = SnapBlue.copy(alpha = 0.10f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("peer_shared_media_more_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "More",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SnapBlue
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "View all shared media",
                            tint = SnapBlue,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = SnapBlue,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                latestItems.isEmpty() -> {
                    Text(
                        text = "No photos or videos shared in this chat yet.",
                        fontSize = 13.sp,
                        color = SnapMutedText,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                else -> {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("peer_shared_media_row")
                    ) {
                        items(
                            items = latestItems,
                            key = { it.id }
                        ) { item ->
                            SharedMediaThumbnailTile(
                                message = item,
                                onClick = { onMediaClick(item) },
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .testTag("peer_shared_media_thumb_${item.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedMediaThumbnailTile(
    message: ChatMessageDoc,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVideo = message.messageType == "video"
    val thumbModel = remember(message.mediaUrl, message.messageType) {
        resolveSharedMediaThumbnailModel(message)
    }
    Box(
        modifier = modifier
            .background(Color(0xFFE5EAF0))
            .border(1.dp, SnapHairline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = thumbModel,
            contentDescription = message.mediaName ?: if (isVideo) "Shared video" else "Shared photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (isVideo) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedChatMediaGalleryDialog(
    peerName: String,
    mediaItems: List<ChatMessageDoc>,
    onMediaClick: (ChatMessageDoc) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(SharedMediaFilterTab.ALL) }
    val filteredItems = remember(mediaItems, selectedTab) {
        when (selectedTab) {
            SharedMediaFilterTab.ALL -> mediaItems
            SharedMediaFilterTab.PHOTOS -> mediaItems.filter { it.messageType == "image" }
            SharedMediaFilterTab.VIDEOS -> mediaItems.filter { it.messageType == "video" }
        }
    }
    val photosCount = remember(mediaItems) { mediaItems.count { it.messageType == "image" } }
    val videosCount = remember(mediaItems) { mediaItems.count { it.messageType == "video" } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = SnapWhite,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .testTag("shared_media_gallery_screen")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shared_media_gallery_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to profile",
                            tint = SnapCharcoal
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Shared Photos & Videos",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SnapCharcoal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Chat with $peerName",
                            fontSize = 12.5.sp,
                            color = SnapMutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SharedMediaFilterTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        val count = when (tab) {
                            SharedMediaFilterTab.ALL -> mediaItems.size
                            SharedMediaFilterTab.PHOTOS -> photosCount
                            SharedMediaFilterTab.VIDEOS -> videosCount
                        }
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) SnapActiveTabDark else SnapLightGray,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("shared_media_tab_${tab.name.lowercase(Locale.ROOT)}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${tab.label} ($count)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) SnapWhite else SnapCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = SnapRowDivider, modifier = Modifier.padding(top = 4.dp))

                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = SnapMutedText.copy(alpha = 0.55f),
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = when (selectedTab) {
                                    SharedMediaFilterTab.ALL -> "No shared photos or videos yet"
                                    SharedMediaFilterTab.PHOTOS -> "No shared photos yet"
                                    SharedMediaFilterTab.VIDEOS -> "No shared videos yet"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SnapCharcoal
                            )
                            Text(
                                text = "Photos and videos you send in this chat will appear here.",
                                fontSize = 13.sp,
                                color = SnapMutedText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("shared_media_grid")
                    ) {
                        gridItems(
                            items = filteredItems,
                            key = { it.id }
                        ) { item ->
                            SharedMediaThumbnailTile(
                                message = item,
                                onClick = { onMediaClick(item) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .testTag("shared_media_grid_item_${item.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedChatMediaFullscreenPreviewDialog(
    message: ChatMessageDoc,
    senderLabel: String,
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090B10))
                .testTag("shared_media_fullscreen_preview")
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
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(vertical = 64.dp),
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
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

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
                        .testTag("shared_media_preview_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close media preview",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = senderLabel,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (timeLabel.isNotBlank()) {
                        Text(
                            text = timeLabel,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private data class ChatThemeSwatchPreview(
    val bgTop: Color,
    val bgBottom: Color,
    val sentBubble: Color,
    val receivedBubble: Color,
    val accent: Color,
    val isDark: Boolean = false
)

private fun chatThemeSwatchPreview(preset: ChatThemePreset): ChatThemeSwatchPreview = when (preset) {
    ChatThemePreset.DEFAULT -> ChatThemeSwatchPreview(
        bgTop = Color(0xFFF7F9FB),
        bgBottom = Color(0xFFEBF0F5),
        sentBubble = Color(0xFFDCF8C6),
        receivedBubble = Color(0xFFFFFFFF),
        accent = Color(0xFF15803D)
    )
    ChatThemePreset.LOVE -> ChatThemeSwatchPreview(
        bgTop = Color(0xFFFFF1F5),
        bgBottom = Color(0xFFFCE7F3),
        sentBubble = Color(0xFFFFD6E7),
        receivedBubble = Color(0xFFFFFFFF),
        accent = Color(0xFFDB2777)
    )
    ChatThemePreset.FRIENDS -> ChatThemeSwatchPreview(
        bgTop = Color(0xFFEEF2FF),
        bgBottom = Color(0xFFE0F2FE),
        sentBubble = Color(0xFFDBEAFE),
        receivedBubble = Color(0xFFFFFFFF),
        accent = Color(0xFF2563EB)
    )
    ChatThemePreset.NATURAL -> ChatThemeSwatchPreview(
        bgTop = Color(0xFFECFDF5),
        bgBottom = Color(0xFFE6F7EE),
        sentBubble = Color(0xFFD1FAE5),
        receivedBubble = Color(0xFFFFFFFF),
        accent = Color(0xFF059669)
    )
    ChatThemePreset.CUTE -> ChatThemeSwatchPreview(
        bgTop = Color(0xFFFFF7ED),
        bgBottom = Color(0xFFFDF2F8),
        sentBubble = Color(0xFFFDE2E4),
        receivedBubble = Color(0xFFFFFFFF),
        accent = Color(0xFFEA580C)
    )
    ChatThemePreset.MIDNIGHT -> ChatThemeSwatchPreview(
        bgTop = Color(0xFF0B1020),
        bgBottom = Color(0xFF17203A),
        sentBubble = Color(0xFF1E3A8A),
        receivedBubble = Color(0xFF1E293B),
        accent = Color(0xFF60A5FA),
        isDark = true
    )
}

@Composable
private fun PeerChatThemeSelectorSection(
    selectedTheme: ChatThemePreset,
    onSelectTheme: (ChatThemePreset) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SnapOffWhite,
        border = BorderStroke(1.dp, SnapHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("peer_profile_chat_theme_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = SnapBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Chat Theme",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SnapCharcoal
                    )
                }
                Text(
                    text = "Shared with friend",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = SnapMutedText
                )
            }

            val rows = remember { ChatThemePreset.entries.chunked(3) }
            rows.forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPresets.forEach { preset ->
                        val isSelected = preset == selectedTheme
                        val swatch = remember(preset) { chatThemeSwatchPreview(preset) }
                        Surface(
                            onClick = { onSelectTheme(preset) },
                            shape = RoundedCornerShape(14.dp),
                            color = SnapWhite,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) swatch.accent else SnapHairline
                            ),
                            shadowElevation = if (isSelected) 2.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("chat_theme_option_${preset.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(swatch.bgTop, swatch.bgBottom)
                                            )
                                        )
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    // Mini received bubble (left)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .width(28.dp)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(swatch.receivedBubble)
                                    )
                                    // Mini sent bubble (right)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .width(32.dp)
                                            .height(11.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(swatch.sentBubble)
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(swatch.accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected theme",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = preset.chipLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) swatch.accent else SnapCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxFolderBannerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SnapWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.11f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = SnapCharcoal
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = SnapMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = SnapLightGray
        ) {
            Text(
                text = "$count",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = SnapCharcoal,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = SnapMutedText
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationActionsSheet(
    peerName: String,
    peerProfile: PublicUserDirectory?,
    isFriend: Boolean,
    isArchived: Boolean,
    isLocked: Boolean,
    isMuted: Boolean,
    onToggleLock: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleMute: () -> Unit,
    onTemporaryDelete: () -> Unit,
    onUnfriend: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SnapWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                PeerAvatar(name = peerName, photoUrl = peerProfile?.photoUrl, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = peerName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SnapCharcoal
                    )
                    val handleText = peerProfile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                        ?: "Chat settings"
                    Text(
                        text = handleText,
                        fontSize = 12.5.sp,
                        color = SnapMutedText
                    )
                }
            }
            HorizontalDivider(color = SnapHairline, thickness = 0.7.dp)

            SnapSheetActionItem(
                icon = if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                label = if (isLocked) "Unlock Chat" else "Lock Chat (Biometric / PIN)",
                subtitle = if (isLocked) "Restore chat to main Inbox" else "Hide inside Locked Chats vault",
                tint = SnapBlue,
                onClick = onToggleLock,
                modifier = Modifier.testTag("sheet_action_lock_chat")
            )

            SnapSheetActionItem(
                icon = if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                label = if (isArchived) "Unarchive Chat" else "Archive Chat",
                subtitle = if (isArchived) "Move back to Inbox list" else "Move out of Inbox into Archived",
                tint = SnapCharcoal,
                onClick = onToggleArchive,
                modifier = Modifier.testTag("sheet_action_archive_chat")
            )

            SnapSheetActionItem(
                icon = if (isMuted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                label = if (isMuted) "Unmute Notifications" else "Mute Notifications",
                subtitle = if (isMuted) "Resume alerts for new messages" else "Silence message banners",
                tint = SnapCharcoal,
                onClick = onToggleMute,
                modifier = Modifier.testTag("sheet_action_mute_chat")
            )

            SnapSheetActionItem(
                icon = Icons.Rounded.DeleteOutline,
                label = "Mark as Delete",
                subtitle = "Clear old messages & hide chat until a new message arrives",
                tint = SnapRed,
                onClick = onTemporaryDelete,
                modifier = Modifier.testTag("sheet_action_temp_delete_chat")
            )

            if (isFriend) {
                SnapSheetActionItem(
                    icon = Icons.Rounded.PersonRemove,
                    label = "Unfriend",
                    subtitle = "Remove $peerName from friends (can re-add later)",
                    tint = SnapRed,
                    onClick = onUnfriend,
                    modifier = Modifier.testTag("sheet_action_unfriend")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, SnapHairline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SnapCharcoal),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize(),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SnapSheetActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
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
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tint == SnapRed) SnapRed else SnapCharcoal
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = SnapMutedText
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ArchivedChatsSheet(
    conversations: List<ConversationDoc>,
    currentUserId: String,
    peerProfiles: Map<String, PublicUserDirectory>,
    blockedUids: Set<String>,
    presenceNowMs: Long,
    onOpenConversation: (ConversationDoc) -> Unit,
    onUnarchive: (ConversationDoc) -> Unit,
    onLongPressConversation: (ConversationDoc) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SnapWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Archived Chats (${conversations.size})",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = SnapCharcoal
            )
            if (conversations.isEmpty()) {
                Text(
                    text = "No archived chats.",
                    fontSize = 14.sp,
                    color = SnapMutedText
                )
            } else {
                conversations.forEach { convo ->
                    val peerUid = convo.peerUid(currentUserId)
                    val peer = peerProfiles[peerUid]
                    val peerName = peer?.displayName?.takeIf { it.isNotBlank() }
                        ?: convo.peerName(currentUserId).ifBlank { "Study Peer" }
                    val isBlocked = peerUid in blockedUids
                    val isOnline = !isBlocked && peer?.isActivelyOnline() == true
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SnapOffWhite,
                        border = BorderStroke(1.dp, SnapHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onOpenConversation(convo) },
                                onLongClick = { onLongPressConversation(convo) }
                            )
                            .testTag("archived_row_${convo.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box {
                                PeerAvatar(name = peerName, photoUrl = peer?.photoUrl, size = 44.dp)
                                if (isOnline) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(SnapOnlineGreen)
                                            .border(2.dp, SnapWhite, CircleShape)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = peerName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SnapCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = convo.lastMessageText.ifBlank { "Tap to chat" },
                                    fontSize = 12.5.sp,
                                    color = SnapMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = { onUnarchive(convo) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Unarchive", color = SnapBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, SnapHairline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SnapCharcoal),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize(),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text("Close")
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun LockedChatsVaultSheet(
    conversations: List<ConversationDoc>,
    currentUserId: String,
    peerProfiles: Map<String, PublicUserDirectory>,
    blockedUids: Set<String>,
    presenceNowMs: Long,
    hasPinConfigured: Boolean,
    securityMode: ChatLockSecurityMode,
    biometricAvailable: Boolean,
    onSelectSecurityMode: (ChatLockSecurityMode) -> Unit,
    onOpenConversation: (ConversationDoc) -> Unit,
    onUnlockConversation: (ConversationDoc) -> Unit,
    onConfigurePin: () -> Unit,
    onRemoveLockAndPin: () -> Unit,
    onLongPressConversation: (ConversationDoc) -> Unit,
    onDismiss: () -> Unit
) {
    var showRemoveLockConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SnapWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .testTag("locked_chats_vault_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = SnapBlue
                    )
                    Text(
                        text = "Locked Chats (${conversations.size})",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = SnapCharcoal
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SnapCharcoal)
                }
            }

            // Dual-Mode Lock Security Settings
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SnapOffWhite,
                border = BorderStroke(1.dp, SnapHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = SnapBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Lock Security Mode",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = SnapCharcoal
                        )
                    }

                    // Mode A: Custom App PIN Only (Separate from Phone Screen Lock)
                    val isModeA = securityMode == ChatLockSecurityMode.PIN_ONLY
                    Surface(
                        onClick = { onSelectSecurityMode(ChatLockSecurityMode.PIN_ONLY) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isModeA) SnapBlue.copy(alpha = 0.10f) else SnapWhite,
                        border = BorderStroke(
                            width = if (isModeA) 1.5.dp else 1.dp,
                            color = if (isModeA) SnapBlue else SnapHairline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("locked_mode_pin_only")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Pin,
                                contentDescription = null,
                                tint = if (isModeA) SnapBlue else SnapMutedText,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mode A • Custom App PIN Only",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SnapCharcoal
                                )
                                Text(
                                    text = "Independent 4-digit PIN. Phone screen lock & fingerprint cannot unlock chats.",
                                    fontSize = 11.5.sp,
                                    color = SnapMutedText
                                )
                            }
                            if (isModeA) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = SnapBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Mode B: Fingerprint / Device Biometric + App PIN
                    val isModeB = securityMode == ChatLockSecurityMode.BIOMETRIC_PLUS_PIN
                    Surface(
                        onClick = {
                            onSelectSecurityMode(
                                if (isModeB) ChatLockSecurityMode.PIN_ONLY
                                else ChatLockSecurityMode.BIOMETRIC_PLUS_PIN
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isModeB) SnapBlue.copy(alpha = 0.10f) else SnapWhite,
                        border = BorderStroke(
                            width = if (isModeB) 1.5.dp else 1.dp,
                            color = if (isModeB) SnapBlue else SnapHairline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("locked_mode_biometric_pin")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = if (isModeB) SnapBlue else SnapMutedText,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mode B • Fingerprint + App PIN",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SnapCharcoal
                                )
                                Text(
                                    text = if (biometricAvailable) {
                                        "Unlock with device fingerprint or your custom 4-digit StudyVerse PIN."
                                    } else {
                                        "No fingerprint enrolled on this device."
                                    },
                                    fontSize = 11.5.sp,
                                    color = SnapMutedText
                                )
                            }
                            Switch(
                                checked = isModeB,
                                onCheckedChange = { enabled ->
                                    onSelectSecurityMode(
                                        if (enabled) ChatLockSecurityMode.BIOMETRIC_PLUS_PIN
                                        else ChatLockSecurityMode.PIN_ONLY
                                    )
                                },
                                enabled = biometricAvailable || isModeB,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SnapWhite,
                                    checkedTrackColor = SnapBlue
                                ),
                                modifier = Modifier.testTag("locked_biometric_switch")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onConfigurePin,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SnapBlue.copy(alpha = 0.14f),
                                contentColor = SnapBlue
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("locked_change_pin_button")
                        ) {
                            Text(
                                text = if (hasPinConfigured) "Change PIN" else "Set 4-Digit PIN",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (hasPinConfigured || conversations.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showRemoveLockConfirm = true },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, SnapRed.copy(alpha = 0.4f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SnapRed),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("locked_remove_lock_button")
                            ) {
                                Text(
                                    text = "Remove Lock",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (conversations.isEmpty()) {
                Text(
                    text = "No locked chats yet. Long-press any chat in Inbox to lock it.",
                    fontSize = 13.5.sp,
                    color = SnapMutedText
                )
            } else {
                conversations.forEach { convo ->
                    val peerUid = convo.peerUid(currentUserId)
                    val peer = peerProfiles[peerUid]
                    val peerName = peer?.displayName?.takeIf { it.isNotBlank() }
                        ?: convo.peerName(currentUserId).ifBlank { "Study Peer" }
                    val isBlocked = peerUid in blockedUids
                    val isOnline = !isBlocked && peer?.isActivelyOnline() == true
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SnapOffWhite,
                        border = BorderStroke(1.dp, SnapHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onOpenConversation(convo) },
                                onLongClick = { onLongPressConversation(convo) }
                            )
                            .testTag("locked_row_${convo.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box {
                                PeerAvatar(name = peerName, photoUrl = peer?.photoUrl, size = 44.dp)
                                if (isOnline) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(SnapOnlineGreen)
                                            .border(2.dp, SnapWhite, CircleShape)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = peerName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SnapCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isOnline) "Online" else peer?.formatPresenceLabel(presenceNowMs) ?: "Tap to open chat",
                                    fontSize = 12.5.sp,
                                    color = if (isOnline) SnapOnlineGreen else SnapMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = { onUnlockConversation(convo) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Unlock", color = SnapBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, SnapHairline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SnapCharcoal),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize(),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text("Close")
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showRemoveLockConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveLockConfirm = false },
            containerColor = SnapWhite,
            titleContentColor = SnapCharcoal,
            textContentColor = SnapMutedText,
            title = { Text("Remove Chat Lock & PIN?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will delete your 4-digit StudyVerse PIN, disable fingerprint lock, and move all locked chats back to your Inbox.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveLockConfirm = false
                        onRemoveLockAndPin()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SnapRed, contentColor = SnapWhite),
                    modifier = Modifier.testTag("confirm_remove_chat_lock_button")
                ) {
                    Text("Remove Lock", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveLockConfirm = false }) {
                    Text("Cancel", color = SnapCharcoal)
                }
            }
        )
    }
}

@Composable
private fun PinVaultDialog(
    mode: PinDialogMode,
    isChangingExistingPin: Boolean = false,
    onUseFingerprintInstead: (() -> Unit)? = null,
    onPinConfirmed: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var pinInput by remember(mode, isChangingExistingPin) { mutableStateOf("") }
    var errorText by remember(mode, isChangingExistingPin) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SnapWhite,
        icon = {
            Icon(
                imageVector = if (mode == PinDialogMode.CREATE) Icons.Rounded.Pin else Icons.Rounded.Lock,
                contentDescription = null,
                tint = SnapBlue
            )
        },
        title = {
            Text(
                text = when {
                    mode == PinDialogMode.CREATE && isChangingExistingPin -> "Change 4-Digit Chat PIN"
                    mode == PinDialogMode.CREATE -> "Set 4-Digit Chat PIN"
                    else -> "Enter StudyVerse Chat PIN"
                },
                color = SnapCharcoal,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = when {
                        mode == PinDialogMode.CREATE && isChangingExistingPin ->
                            "Enter a new 4-digit StudyVerse PIN (independent from your phone screen lock)."
                        mode == PinDialogMode.CREATE ->
                            "Choose an independent 4-digit StudyVerse PIN to lock and unlock private chats."
                        else ->
                            "Enter your custom 4-digit StudyVerse PIN to continue."
                    },
                    fontSize = 13.5.sp,
                    color = SnapMutedText
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }.take(4)
                        pinInput = digitsOnly
                        errorText = null
                    },
                    label = { Text("4-Digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorText != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_lock_pin_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = SnapRed,
                        fontSize = 12.sp
                    )
                }
                if (onUseFingerprintInstead != null) {
                    TextButton(
                        onClick = onUseFingerprintInstead,
                        modifier = Modifier
                            .align(Alignment.End)
                            .minimumInteractiveComponentSize()
                            .testTag("chat_lock_use_fingerprint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = SnapBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Use Fingerprint",
                            color = SnapBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinInput.length != 4) {
                        errorText = "Please enter 4 digits."
                    } else if (!onPinConfirmed(pinInput)) {
                        errorText = if (mode == PinDialogMode.CREATE) {
                            "Invalid 4-digit PIN."
                        } else {
                            "Incorrect PIN. Try again."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SnapBlue, contentColor = SnapWhite),
                modifier = Modifier.testTag("chat_lock_pin_confirm_button")
            ) {
                Text(
                    when {
                        mode == PinDialogMode.CREATE && isChangingExistingPin -> "Update PIN"
                        mode == PinDialogMode.CREATE -> "Save PIN"
                        else -> "Unlock"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SnapCharcoal)
            }
        }
    )
}

@Composable
private fun PeerIdentityRow(
    peer: PublicUserDirectory,
    presenceNowMs: Long,
    modifier: Modifier = Modifier
) {
    val name = peer.displayName.ifBlank { peer.username.ifBlank { "Learner" } }
    val isOnline = peer.isActivelyOnline(presenceNowMs)
    val subtitle = buildString {
        if (peer.username.isNotBlank()) {
            append("@${peer.username}")
        }
        val presenceLabel = if (isOnline) "Online" else peer.formatPresenceLabel(presenceNowMs)
        if (presenceLabel.isNotBlank()) {
            if (isNotEmpty()) append(" • ")
            append(presenceLabel)
        }
    }.ifBlank { "StudyVerse learner" }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box {
            PeerAvatar(
                name = name,
                photoUrl = peer.photoUrl,
                size = 46.dp
            )
            if (isOnline) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(SnapOnlineGreen)
                        .border(2.dp, SnapWhite, CircleShape)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = name,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SnapCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                fontWeight = if (isOnline) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isOnline) SnapOnlineGreen else SnapMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PeerAvatar(
    name: String,
    photoUrl: String?,
    size: Dp
) {
    if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = "$name photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(SnapLightGray)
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
                text = name.trim().take(1).uppercase(Locale.getDefault()).ifBlank { "S" },
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

private data class NoteBollywoodTrack(
    val id: String,
    val trackName: String,
    val artistName: String,
    val artworkUrl100: String,
    val previewUrl: String
) {
    val displayTitle: String
        get() = if (artistName.isNotBlank()) "$trackName - $artistName" else trackName
}

private suspend fun fetchNoteBollywoodSongs(query: String): Result<List<NoteBollywoodTrack>> = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    val termParam = if (trimmed.isEmpty()) {
        "bollywood+hits"
    } else {
        URLEncoder.encode(trimmed, "UTF-8")
    }
    val urlStr = "https://itunes.apple.com/search?term=$termParam&country=IN&media=music&entity=song&limit=25"
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
        }
        val code = connection.responseCode
        if (code !in 200..299) {
            return@withContext Result.failure(IllegalStateException("Music service returned HTTP $code"))
        }
        val rawJson = connection.inputStream.bufferedReader().use { it.readText() }
        val resultsArray = JSONObject(rawJson).optJSONArray("results")
            ?: return@withContext Result.success(emptyList())
        val tracks = ArrayList<NoteBollywoodTrack>(resultsArray.length())
        val seenPreviewUrls = HashSet<String>()
        for (i in 0 until resultsArray.length()) {
            val item = resultsArray.optJSONObject(i) ?: continue
            val trackName = item.optString("trackName").trim()
            val artistName = item.optString("artistName").trim()
            val artwork = item.optString("artworkUrl100").trim().replaceFirst("http://", "https://")
            val preview = item.optString("previewUrl").trim().replaceFirst("http://", "https://")
            if (trackName.isBlank() || !preview.startsWith("https://")) continue
            if (!seenPreviewUrls.add(preview)) continue
            val trackId = item.optLong("trackId", i.toLong()).toString()
            tracks.add(
                NoteBollywoodTrack(
                    id = "${trackId}_$i",
                    trackName = trackName,
                    artistName = artistName,
                    artworkUrl100 = artwork,
                    previewUrl = preview
                )
            )
        }
        Result.success(tracks)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    } finally {
        runCatching { connection?.disconnect() }
    }
}

private fun formatNoteClipTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return "$min:${sec.toString().padStart(2, '0')}"
}

@Composable
private fun NotesStripRow(
    currentUserProfile: PublicUserDirectory?,
    myNote: UserNoteDoc?,
    friendNotes: List<UserNoteDoc>,
    peerProfiles: Map<String, PublicUserDirectory>,
    onTapYourNote: () -> Unit,
    onTapFriendNote: (UserNoteDoc) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(SnapWhite)
            .testTag("inbox_notes_strip"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        item(key = "your_note_bubble") {
            val myName = currentUserProfile?.displayName?.ifBlank { "Me" } ?: "Me"
            NoteAvatarItem(
                label = "Your Note",
                avatarName = myName,
                avatarUrl = currentUserProfile?.photoUrl,
                noteText = myNote?.noteText,
                songTitle = myNote?.noteSongTitle,
                isPlaceholder = myNote == null,
                isOnline = false,
                showAddBadge = myNote == null,
                onClick = onTapYourNote,
                modifier = Modifier.testTag("your_note_item")
            )
        }

        items(friendNotes, key = { "friend_note_${it.authorUid}" }) { note ->
            val peer = peerProfiles[note.authorUid]
            val fullName = peer?.displayName?.takeIf { it.isNotBlank() }
                ?: note.authorName.ifBlank { "Friend" }
            val shortName = fullName.substringBefore(' ').ifBlank { fullName }
            val isOnline = peer?.isActivelyOnline() == true
            NoteAvatarItem(
                label = shortName,
                avatarName = fullName,
                avatarUrl = peer?.photoUrl ?: note.authorPhotoUrl,
                noteText = note.noteText,
                songTitle = note.noteSongTitle,
                isPlaceholder = false,
                isOnline = isOnline,
                showAddBadge = false,
                onClick = { onTapFriendNote(note) },
                modifier = Modifier.testTag("friend_note_${note.authorUid}")
            )
        }
    }
}

@Composable
private fun NoteAvatarItem(
    label: String,
    avatarName: String,
    avatarUrl: String?,
    noteText: String?,
    songTitle: String?,
    isPlaceholder: Boolean,
    isOnline: Boolean,
    showAddBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating thought bubble overlapping top edge of avatar (fixed height keeps all avatars aligned horizontally)
        Box(
            modifier = Modifier
                .height(46.dp)
                .offset(y = 8.dp)
                .zIndex(2f),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isPlaceholder) SnapLightGray else SnapWhite,
                shadowElevation = if (isPlaceholder) 0.dp else 4.dp,
                border = BorderStroke(
                    width = 0.8.dp,
                    color = if (isPlaceholder) SnapHairline else SnapBlue.copy(alpha = 0.25f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 56.dp, max = 82.dp)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isPlaceholder) {
                        Text(
                            text = "Note...",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = SnapMutedText,
                            maxLines = 1
                        )
                    } else {
                        if (!noteText.isNullOrBlank()) {
                            Text(
                                text = noteText,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = SnapCharcoal,
                                textAlign = TextAlign.Center,
                                maxLines = if (!songTitle.isNullOrBlank()) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!songTitle.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = SnapBlue,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = songTitle,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SnapBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Circular avatar with optional note ring, + badge, or green online dot
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .then(
                        if (!isPlaceholder) {
                            Modifier.border(
                                width = 2.dp,
                                brush = Brush.linearGradient(listOf(SnapBlue, Color(0xFF7C3AED))),
                                shape = CircleShape
                            )
                        } else {
                            Modifier.border(1.dp, SnapHairline, CircleShape)
                        }
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                PeerAvatar(name = avatarName, photoUrl = avatarUrl, size = 56.dp)
            }

            if (showAddBadge) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(SnapBlue)
                        .border(2.dp, SnapWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Note",
                        tint = SnapWhite,
                        modifier = Modifier.size(13.dp)
                    )
                }
            } else if (isOnline) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(SnapOnlineGreen)
                        .border(2.dp, SnapWhite, CircleShape)
                )
            }
        }

        if (label.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.Medium,
                color = if (isPlaceholder) SnapMutedText else SnapCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareNoteBottomSheet(
    currentUserProfile: PublicUserDirectory?,
    existingNote: UserNoteDoc?,
    onDismiss: () -> Unit,
    onSaveNote: suspend (
        noteText: String,
        songTitle: String?,
        songArtist: String?,
        audioUrl: String?,
        clipStartMs: Long,
        durationSeconds: Int
    ) -> Result<Unit>,
    onDeleteNote: suspend () -> Result<Unit>,
    onNoteSaved: () -> Unit,
    onNoteDeleted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var noteText by remember(existingNote?.id) {
        mutableStateOf(existingNote?.noteText.orEmpty())
    }
    val noteOverLimitRed = Color(0xFFE53935)
    val isNoteOverLimit = noteText.length > USER_NOTE_MAX_CHARS
    val initialSongPair = remember(existingNote?.id, existingNote?.noteSongTitle) {
        val raw = existingNote?.noteSongTitle?.trim().orEmpty()
        if (raw.contains(" - ")) {
            raw.substringBefore(" - ").trim().ifBlank { null } to
                raw.substringAfter(" - ").trim().ifBlank { null }
        } else {
            raw.ifBlank { null } to null
        }
    }
    var selectedSongTitle by remember(existingNote?.id) {
        mutableStateOf(initialSongPair.first)
    }
    var selectedSongArtist by remember(existingNote?.id) {
        mutableStateOf(initialSongPair.second)
    }
    var selectedAudioUrl by remember(existingNote?.id) {
        mutableStateOf(existingNote?.noteAudioUrl)
    }
    val combinedSongDisplay = remember(selectedSongTitle, selectedSongArtist) {
        val t = selectedSongTitle?.trim().orEmpty()
        val a = selectedSongArtist?.trim().orEmpty()
        when {
            t.isNotBlank() && a.isNotBlank() -> "$t - $a"
            t.isNotBlank() -> t
            a.isNotBlank() -> a
            else -> null
        }
    }
    var clipStartMs by remember(existingNote?.id) {
        mutableLongStateOf(existingNote?.noteClipStartMs ?: 0L)
    }
    var selectedDurationSeconds by remember(existingNote?.id) {
        mutableIntStateOf(existingNote?.noteDurationSeconds ?: 30)
    }
    var trackDurationMs by remember(selectedAudioUrl) {
        mutableLongStateOf(30_000L)
    }

    var showSongPickerSheet by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var isUploadingAudio by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Live audio preview ExoPlayer inside ShareNoteBottomSheet
    var previewPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var isAudioPrepared by remember { mutableStateOf(false) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var isUserPaused by remember { mutableStateOf(false) }

    DisposableEffect(selectedAudioUrl, showSongPickerSheet) {
        val rawUrl = selectedAudioUrl?.trim().orEmpty()
        val url = if (rawUrl.startsWith("http://")) rawUrl.replaceFirst("http://", "https://") else rawUrl
        isAudioPrepared = false
        isAudioPlaying = false
        if ((url.startsWith("https://") || url.startsWith("content://") || url.startsWith("file://")) && !showSongPickerSheet) {
            val createdPlayer = ExoPlayer.Builder(context.applicationContext).build()
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        isAudioPrepared = true
                        val realDuration = createdPlayer.duration.takeIf { it > 3_000L } ?: 30_000L
                        trackDurationMs = realDuration
                    }
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    isAudioPlaying = playing
                }

                override fun onPlayerError(error: PlaybackException) {
                    isAudioPrepared = false
                    isAudioPlaying = false
                }
            }
            runCatching {
                val attrs = androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build()
                createdPlayer.setAudioAttributes(attrs, true)
                createdPlayer.repeatMode = Player.REPEAT_MODE_ONE
                createdPlayer.addListener(listener)
                createdPlayer.setMediaItem(MediaItem.fromUri(url))
                if (clipStartMs > 0L) {
                    createdPlayer.seekTo(clipStartMs)
                }
                createdPlayer.playWhenReady = !isUserPaused
                createdPlayer.prepare()
            }.onFailure {
                runCatching { createdPlayer.release() }
            }
            previewPlayer = createdPlayer
            onDispose {
                if (previewPlayer === createdPlayer) {
                    previewPlayer = null
                }
                runCatching {
                    createdPlayer.removeListener(listener)
                    createdPlayer.stop()
                    createdPlayer.release()
                }
                isAudioPrepared = false
                isAudioPlaying = false
            }
        } else {
            previewPlayer = null
            onDispose { }
        }
    }

    LaunchedEffect(isAudioPlaying, isAudioPrepared, clipStartMs, selectedDurationSeconds) {
        val windowMs = selectedDurationSeconds.coerceIn(15, 60) * 1000L
        while (isAudioPlaying && isAudioPrepared) {
            delay(200L)
            val exo = previewPlayer ?: break
            val pos = exo.currentPosition.coerceAtLeast(0L)
            if (pos - clipStartMs >= windowMs) {
                exo.seekTo(clipStartMs)
            }
        }
    }

    val phoneAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                when (val validation = MediaValidationHelper.validateUri(context, uri, ChatMediaKind.VOICE_NOTE)) {
                    is MediaValidationResult.Invalid -> errorMessage = validation.reason
                    is MediaValidationResult.Valid -> {
                        val cleanTitle = validation.attachment.displayName
                            .substringBeforeLast('.')
                            .replace('_', ' ')
                            .replace('-', ' ')
                            .trim()
                            .take(80)
                            .ifBlank { "My Phone Audio" }
                        scope.launch {
                            isUploadingAudio = true
                            errorMessage = null
                            var boundedFile: File? = null
                            try {
                                withTimeout(15_000L) {
                                    boundedFile = withContext(Dispatchers.IO) {
                                        copyPickedUriToAppCacheFile(
                                            context = context,
                                            uri = uri,
                                            extension = "m4a",
                                            maxBytes = 5L * 1024L * 1024L
                                        ).getOrThrow()
                                    }
                                    val cached = boundedFile!!
                                    val boundedAttachment = validation.attachment.copy(
                                        uri = Uri.fromFile(cached),
                                        sizeBytes = cached.length()
                                    )
                                    when (val upload = CloudinaryMediaUploader.uploadAttachment(context, boundedAttachment, "studyverse_note_audio")) {
                                        is MediaUploadResult.Success -> {
                                            selectedSongTitle = cleanTitle
                                            selectedSongArtist = null
                                            selectedAudioUrl = upload.secureUrl
                                            clipStartMs = 0L
                                            isUserPaused = false
                                            showSongPickerSheet = false
                                        }
                                        is MediaUploadResult.NotConfigured -> errorMessage = upload.message
                                        is MediaUploadResult.Failure -> errorMessage = upload.message
                                    }
                                }
                            } catch (ce: CancellationException) {
                                if (ce is TimeoutCancellationException) {
                                    errorMessage = "Audio upload timed out, try a shorter clip (max 5 MB)."
                                } else {
                                    throw ce
                                }
                            } catch (t: Throwable) {
                                errorMessage = t.localizedMessage?.take(90)
                                    ?: "Could not upload audio clip, try a smaller file."
                            } finally {
                                runCatching { boundedFile?.delete() }
                                isUploadingAudio = false
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                errorMessage = "Could not read selected audio file."
            }
        }
    }

    val safeSheetPadding = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        .exclude(WindowInsets.ime)
        .asPaddingValues()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SnapWhite,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(safeSheetPadding)
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (existingNote != null) "Edit Your Note" else "Share a Note",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = SnapCharcoal
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = SnapMutedText
                    )
                }
            }

            // Live thought-bubble + avatar preview
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NoteAvatarItem(
                    label = "",
                    avatarName = currentUserProfile?.displayName?.ifBlank { "Me" } ?: "Me",
                    avatarUrl = currentUserProfile?.photoUrl,
                    noteText = noteText.trim().ifBlank { if (combinedSongDisplay == null) "Share a thought..." else "" },
                    songTitle = combinedSongDisplay,
                    isPlaceholder = noteText.isBlank() && combinedSongDisplay == null,
                    isOnline = true,
                    showAddBadge = false,
                    onClick = {}
                )
                Text(
                    text = "Visible to friends for 24h",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = SnapMutedText,
                    softWrap = true,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            // Note text box with 60-char counter (allows full paste & shows red over-limit state)
            OutlinedTextField(
                value = noteText,
                onValueChange = { next ->
                    noteText = next
                    errorMessage = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_text_input"),
                label = { Text("Note (up to 60 characters)") },
                placeholder = { Text("What are you listening to or studying?") },
                maxLines = 4,
                isError = isNoteOverLimit,
                colors = OutlinedTextFieldDefaults.colors(
                    errorBorderColor = noteOverLimitRed,
                    errorLabelColor = noteOverLimitRed,
                    errorSupportingTextColor = noteOverLimitRed,
                    errorCursorColor = noteOverLimitRed
                ),
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isNoteOverLimit) {
                                "Exceeds $USER_NOTE_MAX_CHARS characters"
                            } else {
                                "Visible to friends for 24 hours"
                            },
                            color = if (isNoteOverLimit) noteOverLimitRed else SnapMutedText,
                            fontSize = 11.5.sp
                        )
                        Text(
                            text = "${noteText.length}/$USER_NOTE_MAX_CHARS",
                            color = if (isNoteOverLimit) noteOverLimitRed else SnapMutedText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp)
            )

            // Music section
            if (combinedSongDisplay.isNullOrBlank() || selectedAudioUrl.isNullOrBlank()) {
                FilledTonalButton(
                    onClick = { showSongPickerSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("note_add_song_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SnapBlue.copy(alpha = 0.12f),
                        contentColor = SnapBlue
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "♪ Add Song (Bollywood & Trending Hits)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SnapOffWhite,
                    border = BorderStroke(1.dp, SnapBlue.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val exo = previewPlayer
                                    if (exo != null) {
                                        if (exo.isPlaying) {
                                            exo.pause()
                                            isUserPaused = true
                                            isAudioPlaying = false
                                        } else {
                                            if (exo.playbackState == Player.STATE_IDLE) {
                                                exo.prepare()
                                            }
                                            exo.seekTo(clipStartMs)
                                            exo.playWhenReady = true
                                            exo.play()
                                            isUserPaused = false
                                            isAudioPlaying = true
                                        }
                                    } else {
                                        isUserPaused = false
                                    }
                                },
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(SnapBlue)
                            ) {
                                Icon(
                                    imageVector = if (isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isAudioPlaying) "Pause preview" else "Play preview",
                                    tint = SnapWhite
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "♪ ${selectedSongTitle.orEmpty()}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SnapCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        if (!selectedSongArtist.isNullOrBlank()) {
                                            append(selectedSongArtist)
                                            append(" • ")
                                        }
                                        append(
                                            if (isAudioPrepared) {
                                                "Start at ${formatNoteClipTime(clipStartMs)} • ${selectedDurationSeconds}s clip"
                                            } else {
                                                "Loading audio preview..."
                                            }
                                        )
                                    },
                                    fontSize = 12.sp,
                                    color = SnapMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { showSongPickerSheet = true }) {
                                Text("Change", color = SnapBlue, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(
                                onClick = {
                                    selectedSongTitle = null
                                    selectedSongArtist = null
                                    selectedAudioUrl = null
                                    clipStartMs = 0L
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove song",
                                    tint = SnapMutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Interactive Clip Start-Point Scrubber
                        val maxSelectableStartMs = (trackDurationMs - 3_000L).coerceAtLeast(1_000L)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Pick Clip Start Point",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SnapCharcoal
                                )
                                Text(
                                    text = "${formatNoteClipTime(clipStartMs)} / ${formatNoteClipTime(trackDurationMs)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SnapBlue
                                )
                            }
                            Slider(
                                value = clipStartMs.coerceIn(0L, maxSelectableStartMs).toFloat(),
                                onValueChange = { newVal ->
                                    val nextMs = newVal.toLong().coerceIn(0L, maxSelectableStartMs)
                                    clipStartMs = nextMs
                                    val exo = previewPlayer
                                    if (exo != null && isAudioPrepared) {
                                        exo.seekTo(nextMs)
                                    }
                                },
                                onValueChangeFinished = {
                                    val exo = previewPlayer
                                    if (exo != null && isAudioPrepared) {
                                        exo.seekTo(clipStartMs)
                                        if (!exo.isPlaying) {
                                            exo.playWhenReady = true
                                            exo.play()
                                            isUserPaused = false
                                            isAudioPlaying = true
                                        }
                                    }
                                },
                                valueRange = 0f..maxSelectableStartMs.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = SnapBlue,
                                    activeTrackColor = SnapBlue,
                                    inactiveTrackColor = SnapHairline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("note_clip_scrubber")
                            )
                        }

                        // Playback Timer Pills (15s, 30s, 45s, 60s)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = SnapMutedText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Clip Timer",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SnapMutedText
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            listOf(15, 30, 45, 60).forEach { seconds ->
                                val isSelected = selectedDurationSeconds == seconds
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSelected) SnapBlue else SnapWhite,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) SnapBlue else SnapHairline
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { selectedDurationSeconds = seconds }
                                        .testTag("note_duration_${seconds}s")
                                ) {
                                    Text(
                                        text = "${seconds}s",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) SnapWhite else SnapCharcoal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    fontSize = 12.5.sp,
                    color = SnapRed,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingNote != null) {
                    OutlinedButton(
                        onClick = {
                            if (isSaving || isDeleting) return@OutlinedButton
                            scope.launch {
                                isDeleting = true
                                errorMessage = null
                                onDeleteNote().fold(
                                    onSuccess = {
                                        previewPlayer?.let { exo ->
                                            runCatching {
                                                exo.stop()
                                                exo.release()
                                            }
                                        }
                                        previewPlayer = null
                                        isAudioPrepared = false
                                        isAudioPlaying = false
                                        isDeleting = false
                                        onNoteDeleted()
                                    },
                                    onFailure = { err ->
                                        isDeleting = false
                                        errorMessage = err.localizedMessage ?: "Failed to delete note"
                                    }
                                )
                            }
                        },
                        enabled = !isSaving && !isDeleting,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SnapRed),
                        border = BorderStroke(1.dp, SnapRed.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("delete_note_button")
                    ) {
                        if (isDeleting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SnapRed)
                        } else {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Button(
                    onClick = {
                        if (isSaving || isDeleting || isNoteOverLimit) return@Button
                        val trimmed = noteText.trim()
                        if (trimmed.isBlank() && selectedAudioUrl.isNullOrBlank()) {
                            errorMessage = "Type a short note or add a song first."
                            return@Button
                        }
                        errorMessage = null
                        previewPlayer?.let { exo ->
                            runCatching {
                                exo.stop()
                                exo.release()
                            }
                        }
                        previewPlayer = null
                        isAudioPrepared = false
                        isAudioPlaying = false
                        scope.launch {
                            isSaving = true
                            onSaveNote(
                                trimmed,
                                selectedSongTitle,
                                selectedSongArtist,
                                selectedAudioUrl,
                                clipStartMs,
                                selectedDurationSeconds
                            ).fold(
                                onSuccess = {
                                    isSaving = false
                                    onNoteSaved()
                                },
                                onFailure = { err ->
                                    isSaving = false
                                    errorMessage = err.localizedMessage ?: "Could not share note"
                                }
                            )
                        }
                    },
                    enabled = !isSaving && !isDeleting && !isNoteOverLimit && (noteText.isNotBlank() || !selectedAudioUrl.isNullOrBlank()),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SnapBlue,
                        contentColor = SnapWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .graphicsLayer { alpha = if (isNoteOverLimit) 0.35f else 1f }
                        .testTag("share_note_submit_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SnapWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sharing...", fontWeight = FontWeight.Bold)
                    } else {
                        Text(if (existingNote != null) "Update Note" else "Share Note", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showSongPickerSheet) {
        NoteSongPickerBottomSheet(
            selectedAudioUrl = selectedAudioUrl,
            isUploadingAudio = isUploadingAudio,
            onDismiss = { showSongPickerSheet = false },
            onSelectOnlineTrack = { track ->
                selectedSongTitle = track.trackName.trim().ifBlank { track.displayTitle }
                selectedSongArtist = track.artistName.trim().ifBlank { null }
                selectedAudioUrl = track.previewUrl
                clipStartMs = 0L
                isUserPaused = false
                showSongPickerSheet = false
            },
            onPickAudioFromPhone = {
                phoneAudioPicker.launch("audio/*")
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteSongPickerBottomSheet(
    selectedAudioUrl: String?,
    isUploadingAudio: Boolean,
    onDismiss: () -> Unit,
    onSelectOnlineTrack: (NoteBollywoodTrack) -> Unit,
    onPickAudioFromPhone: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var onlineTracks by remember { mutableStateOf<List<NoteBollywoodTrack>>(emptyList()) }
    var isLoadingOnline by remember { mutableStateOf(true) }
    var onlineError by remember { mutableStateOf<String?>(null) }
    var reloadTrigger by remember { mutableIntStateOf(0) }

    val pickerContext = LocalContext.current
    var previewExoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var previewingId by remember { mutableStateOf<String?>(null) }
    var loadingId by remember { mutableStateOf<String?>(null) }

    fun stopPreview() {
        loadingId = null
        previewingId = null
        previewExoPlayer?.let { exo ->
            runCatching {
                exo.stop()
                exo.release()
            }
        }
        previewExoPlayer = null
    }

    fun toggleTrackPreview(track: NoteBollywoodTrack) {
        if (previewingId == track.id || loadingId == track.id) {
            stopPreview()
            return
        }
        stopPreview()
        loadingId = track.id
        val trackId = track.id
        runCatching {
            val exo = ExoPlayer.Builder(pickerContext.applicationContext).build()
            val attrs = androidx.media3.common.AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
            exo.setAudioAttributes(attrs, true)
            exo.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_READY -> {
                            if (loadingId == trackId) {
                                loadingId = null
                                previewingId = trackId
                            }
                        }
                        Player.STATE_ENDED -> {
                            if (previewingId == trackId) {
                                previewingId = null
                            }
                        }
                        else -> Unit
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (loadingId == trackId || previewingId == trackId) {
                        loadingId = null
                        previewingId = null
                    }
                }
            })
            exo.setMediaItem(MediaItem.fromUri(track.previewUrl))
            exo.playWhenReady = true
            exo.prepare()
            previewExoPlayer = exo
        }.onFailure {
            stopPreview()
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    LaunchedEffect(searchQuery, reloadTrigger) {
        val trimmed = searchQuery.trim()
        if (trimmed.isNotEmpty()) {
            delay(320L)
        }
        isLoadingOnline = true
        onlineError = null
        fetchNoteBollywoodSongs(trimmed)
            .onSuccess { list ->
                onlineTracks = list
                isLoadingOnline = false
            }
            .onFailure { err ->
                onlineError = err.localizedMessage ?: "Unable to load songs"
                isLoadingOnline = false
            }
    }

    ModalBottomSheet(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = SnapWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Add Music to Note",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SnapCharcoal
                )
                IconButton(
                    onClick = {
                        stopPreview()
                        onDismiss()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SnapMutedText)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_song_search_input"),
                placeholder = { Text("Search Bollywood, Hindi, Punjabi songs...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SnapMutedText) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = SnapMutedText)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedButton(
                onClick = {
                    stopPreview()
                    onPickAudioFromPhone()
                },
                enabled = !isUploadingAudio,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
            ) {
                if (isUploadingAudio) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SnapBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Uploading phone audio...", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Audio from Phone", fontWeight = FontWeight.SemiBold)
                }
            }

            Text(
                text = if (searchQuery.isBlank()) "Trending Bollywood & Indian Hits" else "Search Results",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SnapMutedText
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(min = 240.dp, max = 400.dp)
            ) {
                when {
                    isLoadingOnline -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SnapBlue)
                        }
                    }

                    onlineError != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = onlineError.orEmpty(),
                                fontSize = 13.sp,
                                color = SnapMutedText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FilledTonalButton(onClick = { reloadTrigger++ }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }

                    onlineTracks.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No songs matched your search.", color = SnapMutedText, fontSize = 13.sp)
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 14.dp)
                        ) {
                            items(onlineTracks, key = { it.id }) { track ->
                                val isSelected = selectedAudioUrl == track.previewUrl
                                val isPlaying = previewingId == track.id
                                val isLoading = loadingId == track.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) SnapBlue.copy(alpha = 0.08f) else SnapOffWhite,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) SnapBlue else SnapHairline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            stopPreview()
                                            onSelectOnlineTrack(track)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (track.artworkUrl100.isNotBlank()) {
                                            AsyncImage(
                                                model = track.artworkUrl100,
                                                contentDescription = track.trackName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(SnapLightGray)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(SnapBlue.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = SnapBlue)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track.trackName,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SnapCharcoal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = track.artistName.ifBlank { "Bollywood Hits" },
                                                fontSize = 12.sp,
                                                color = SnapMutedText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { toggleTrackPreview(track) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            when {
                                                isLoading -> CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = SnapBlue
                                                )
                                                isPlaying -> Icon(
                                                    imageVector = Icons.Rounded.Pause,
                                                    contentDescription = "Pause preview",
                                                    tint = SnapBlue
                                                )
                                                else -> Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Preview track",
                                                    tint = SnapCharcoal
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

@Composable
private fun FriendNoteDetailDialog(
    note: UserNoteDoc,
    peerProfile: PublicUserDirectory,
    onDismiss: () -> Unit,
    onSendQuickReply: (String, onSuccess: () -> Unit, onFailure: (String) -> Unit) -> Unit
) {
    val friendName = peerProfile.displayName.ifBlank { note.authorName.ifBlank { "Friend" } }
    val firstName = friendName.substringBefore(' ').ifBlank { friendName }
    val timeAgo = remember(note.createdAt) {
        formatRelativeSnapTime(note.createdAt?.toDate()?.time)
    }

    val context = LocalContext.current
    var replyText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var replyError by remember { mutableStateOf<String?>(null) }

    // Resolve direct or fallback playable audio URL (supports https://, http:// normalized, or iTunes song lookup)
    val initialPlayableUrl = remember(note.id, note.noteAudioUrl) {
        val raw = note.noteAudioUrl?.trim().orEmpty()
        when {
            raw.startsWith("https://") -> raw
            raw.startsWith("http://") -> raw.replaceFirst("http://", "https://")
            raw.startsWith("content://") || raw.startsWith("file://") -> raw
            else -> ""
        }
    }
    var resolvedAudioUrl by remember(note.id, initialPlayableUrl) {
        mutableStateOf(initialPlayableUrl)
    }
    var isResolvingAudioUrl by remember(note.id, initialPlayableUrl, note.noteSongTitle) {
        mutableStateOf(initialPlayableUrl.isBlank() && !note.noteSongTitle.isNullOrBlank())
    }
    var playbackError by remember(note.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(note.id, initialPlayableUrl, note.noteSongTitle) {
        if (initialPlayableUrl.isBlank() && !note.noteSongTitle.isNullOrBlank()) {
            isResolvingAudioUrl = true
            playbackError = null
            val query = note.noteSongTitle.trim()
            val foundUrl = fetchNoteBollywoodSongs(query)
                .getOrNull()
                ?.firstOrNull()
                ?.previewUrl
                .orEmpty()
            resolvedAudioUrl = foundUrl
            isResolvingAudioUrl = false
            if (foundUrl.isBlank()) {
                playbackError = "Audio preview unavailable"
            }
        }
    }

    // Clip audio playback state powered by Media3 ExoPlayer
    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var isPrepared by remember(note.id) { mutableStateOf(false) }
    var isPlaying by remember(note.id) { mutableStateOf(false) }
    var elapsedClipMs by remember(note.id) { mutableLongStateOf(0L) }
    var effectiveClipStartMs by remember(note.id, note.noteClipStartMs) {
        mutableLongStateOf(note.noteClipStartMs.coerceAtLeast(0L))
    }
    val clipDurationMs = (note.noteDurationSeconds.coerceIn(15, 60) * 1000L)

    DisposableEffect(note.id, resolvedAudioUrl) {
        val url = resolvedAudioUrl.trim()
        isPrepared = false
        isPlaying = false
        elapsedClipMs = 0L
        if (url.startsWith("https://") || url.startsWith("content://") || url.startsWith("file://")) {
            playbackError = null
            val playerInstance = ExoPlayer.Builder(context.applicationContext).build()
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_READY -> {
                            val trackLen = playerInstance.duration.takeIf { it > 0L } ?: 30_000L
                            val safeStart = note.noteClipStartMs.coerceIn(0L, (trackLen - 1_500L).coerceAtLeast(0L))
                            effectiveClipStartMs = safeStart
                            if (!isPrepared && safeStart > 0L && kotlin.math.abs(playerInstance.currentPosition - safeStart) > 800L) {
                                playerInstance.seekTo(safeStart)
                            }
                            isPrepared = true
                        }
                        Player.STATE_ENDED -> {
                            playerInstance.seekTo(effectiveClipStartMs)
                            playerInstance.play()
                            elapsedClipMs = 0L
                        }
                        else -> Unit
                    }
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlayerError(error: PlaybackException) {
                    isPrepared = false
                    isPlaying = false
                    playbackError = "Unable to play song clip"
                }
            }
            runCatching {
                val attrs = androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build()
                playerInstance.setAudioAttributes(attrs, true)
                playerInstance.repeatMode = Player.REPEAT_MODE_ONE
                playerInstance.addListener(listener)
                playerInstance.setMediaItem(MediaItem.fromUri(url))
                val initialStart = note.noteClipStartMs.coerceAtLeast(0L)
                effectiveClipStartMs = initialStart
                if (initialStart > 0L) {
                    playerInstance.seekTo(initialStart)
                }
                playerInstance.playWhenReady = true
                playerInstance.prepare()
            }.onFailure {
                runCatching { playerInstance.release() }
                playbackError = "Unable to play song clip"
            }
            exoPlayer = playerInstance
            onDispose {
                if (exoPlayer === playerInstance) {
                    exoPlayer = null
                }
                runCatching {
                    playerInstance.removeListener(listener)
                    playerInstance.stop()
                    playerInstance.release()
                }
            }
        } else {
            exoPlayer = null
            onDispose { }
        }
    }

    LaunchedEffect(exoPlayer, isPlaying, isPrepared, effectiveClipStartMs, clipDurationMs) {
        val activePlayer = exoPlayer ?: return@LaunchedEffect
        while (isPlaying && isPrepared) {
            delay(180L)
            val pos = activePlayer.currentPosition.coerceAtLeast(0L)
            val elapsed = (pos - effectiveClipStartMs).coerceAtLeast(0L)
            elapsedClipMs = elapsed.coerceAtMost(clipDurationMs)
            if (elapsed >= clipDurationMs) {
                activePlayer.seekTo(effectiveClipStartMs)
                elapsedClipMs = 0L
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(24.dp),
            color = SnapWhite,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box {
                        PeerAvatar(
                            name = friendName,
                            photoUrl = peerProfile.photoUrl ?: note.authorPhotoUrl,
                            size = 46.dp
                        )
                        if (peerProfile.isActivelyOnline()) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(SnapOnlineGreen)
                                    .border(2.dp, SnapWhite, CircleShape)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = friendName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SnapCharcoal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (timeAgo.isNotBlank()) "Shared a note • $timeAgo" else "Shared a note",
                            fontSize = 12.sp,
                            color = SnapMutedText
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SnapMutedText)
                    }
                }

                if (note.noteText.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SnapOffWhite,
                        border = BorderStroke(1.dp, SnapHairline)
                    ) {
                        Text(
                            text = note.noteText,
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = SnapCharcoal,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                if (resolvedAudioUrl.isNotBlank() || isResolvingAudioUrl || !note.noteSongTitle.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SnapBlue.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, SnapBlue.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val activePlayer = exoPlayer ?: return@IconButton
                                        if (activePlayer.isPlaying) {
                                            activePlayer.pause()
                                            isPlaying = false
                                        } else {
                                            if (activePlayer.playbackState == Player.STATE_IDLE) {
                                                activePlayer.prepare()
                                            }
                                            activePlayer.playWhenReady = true
                                            activePlayer.play()
                                            isPlaying = true
                                        }
                                    },
                                    enabled = exoPlayer != null && playbackError == null,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(SnapBlue)
                                        .testTag("friend_note_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = SnapWhite
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "♪ ${note.noteSongTitle ?: "Music Clip"}",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SnapCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            playbackError != null -> playbackError!!
                                            isPrepared -> "${if (isPlaying) "Playing" else "Paused"} • ${formatNoteClipTime(elapsedClipMs)} / ${note.noteDurationSeconds}s"
                                            else -> "Buffering ${note.noteDurationSeconds}s clip..."
                                        },
                                        fontSize = 11.5.sp,
                                        color = if (playbackError != null) SnapRed else SnapMutedText
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = {
                                    (elapsedClipMs.toFloat() / clipDurationMs.toFloat().coerceAtLeast(1f))
                                        .coerceIn(0f, 1f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = SnapBlue,
                                trackColor = SnapBlue.copy(alpha = 0.18f)
                            )
                        }
                    }
                }

                // Quick Reply in Chat input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = {
                            replyText = it
                            replyError = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("friend_note_reply_input"),
                        placeholder = { Text("Reply to $firstName in chat...") },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp)
                    )
                    IconButton(
                        onClick = {
                            val clean = replyText.trim()
                            if (clean.isBlank() || isSending) return@IconButton
                            isSending = true
                            replyError = null
                            onSendQuickReply(
                                clean,
                                {
                                    isSending = false
                                    onDismiss()
                                },
                                { errMsg ->
                                    isSending = false
                                    replyError = errMsg
                                }
                            )
                        },
                        enabled = replyText.isNotBlank() && !isSending,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (replyText.isNotBlank()) SnapBlue else SnapLightGray)
                            .testTag("friend_note_reply_send")
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = SnapWhite
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send reply",
                                tint = if (replyText.isNotBlank()) SnapWhite else SnapMutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (replyError != null) {
                    Text(
                        text = replyError.orEmpty(),
                        fontSize = 12.sp,
                        color = SnapRed
                    )
                }
            }
        }
    }
}
