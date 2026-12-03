package com.example.ui.screens.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneMissed
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.StudyVerseScreenshotEventBus
import com.example.core.model.AuthSessionState
import com.example.core.model.BlockedUserDoc
import com.example.core.model.PrivateUserProfile
import com.example.core.model.PublicUserDirectory
import com.example.core.model.StatusPrivacyMode
import com.example.core.model.ThemePreference
import com.example.core.security.ChatLockManager
import com.example.data.repository.ADMIN_SUPPORT_EMAIL
import com.example.data.repository.DeviceSessionIdProvider
import com.example.data.repository.DeviceSessionItem
import com.example.data.repository.FirestoreUserProfileRepository
import com.example.ui.StudyVerseAppLockStore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val SettingsIvoryBg = Color(0xFFFAF9F6)
private val SettingsIvoryCard = Color(0xFFFFFFFF)
private val SettingsHairline = Color(0xFFE5E7EB)
private val SettingsSapphire = Color(0xFF1D4ED8)
private val SettingsSapphireDeep = Color(0xFF0F294A)
private val SettingsSapphireSoft = Color(0xFFEFF6FF)
private val SettingsInk = Color(0xFF111827)
private val SettingsMuted = Color(0xFF64748B)
private val SettingsCrimson = Color(0xFFDC2626)
private val SettingsEmerald = Color(0xFF059669)

internal object StudyVerseAppSettingsStore {
    private const val PREFS_NAME = "studyverse_app_settings"
    private const val STATUS_PRIVACY_PREFS = "studyverse_status_privacy"

    private const val KEY_READ_RECEIPTS = "read_receipts_enabled"
    private const val KEY_AUTO_DOWNLOAD_MEDIA = "auto_download_media"
    private const val KEY_SAVE_RECEIVED_GALLERY = "save_received_media_gallery"
    private const val KEY_IN_APP_SOUNDS = "in_app_message_sounds"
    private const val KEY_CALL_VIBRATION_RINGTONE = "call_vibration_ringtone"
    private const val KEY_STORY_NOTE_NOTIFICATIONS = "story_note_notifications_enabled"

    // Categorized Batch 4B Settings Keys
    private const val KEY_NOTIF_INCOMING_CALLS = "notif_incoming_calls_enabled"
    private const val KEY_NOTIF_DIRECT_CHATS = "notif_direct_chats_enabled"
    private const val KEY_NOTIF_FRIEND_ONLINE = "notif_friend_online_enabled"
    private const val KEY_NOTIF_TYPING_ALERTS = "notif_typing_alerts_enabled"
    private const val KEY_NOTIF_MISSED_CALL_SYNC = "notif_missed_call_sync_enabled"
    private const val KEY_DEFAULT_BT_AUTO_ROUTE = "calls_default_bluetooth_auto_route"
    private const val KEY_CALL_PIP_ENABLED = "calls_pip_enabled"
    private const val KEY_PIP_OVERLAY_PROMPTED_ONCE = "calls_pip_overlay_prompted_once"
    private const val KEY_CALL_SCREEN_THEME = "calls_theme_preset"
    private const val KEY_NEW_DEVICE_ALERTS = "notif_new_device_alerts_enabled"
    private const val KEY_AUTO_DL_PHOTOS = "auto_download_photos"
    private const val KEY_AUTO_DL_VIDEOS = "auto_download_videos"
    private const val KEY_AUTO_DL_DOCS = "auto_download_docs"
    private const val KEY_UPLOAD_QUALITY = "media_upload_quality"
    private const val KEY_AUTO_DELETE_ENABLED = "auto_delete_media_enabled"
    private const val KEY_AUTO_DELETE_HOURS = "auto_delete_retention_hours"
    private const val KEY_DOB_PREFIX = "user_dob_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isReadReceiptsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_READ_RECEIPTS, true)
    fun setReadReceiptsEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_READ_RECEIPTS, value).apply()
    }

    fun isAutoDownloadMedia(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO_DOWNLOAD_MEDIA, true)
    fun setAutoDownloadMedia(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_DOWNLOAD_MEDIA, value).apply()
    }

    fun isSaveMediaToGallery(context: Context): Boolean = prefs(context).getBoolean(KEY_SAVE_RECEIVED_GALLERY, false)
    fun setSaveMediaToGallery(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_SAVE_RECEIVED_GALLERY, value).apply()
    }

    fun isInAppSoundsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_IN_APP_SOUNDS, true)
    fun setInAppSoundsEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_IN_APP_SOUNDS, value).apply()
    }

    fun isCallVibrationRingtoneEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_CALL_VIBRATION_RINGTONE, true)
    fun setCallVibrationRingtoneEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_CALL_VIBRATION_RINGTONE, value).apply()
    }

    fun isStoryNoteNotificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_STORY_NOTE_NOTIFICATIONS, true)

    fun setStoryNoteNotificationsEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_STORY_NOTE_NOTIFICATIONS, value).apply()
    }

    fun isIncomingCallsAlertEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIF_INCOMING_CALLS, isCallVibrationRingtoneEnabled(context))

    fun setIncomingCallsAlertEnabled(context: Context, value: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_NOTIF_INCOMING_CALLS, value)
            .putBoolean(KEY_CALL_VIBRATION_RINGTONE, value)
            .apply()
    }

    fun isDirectChatsAlertEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIF_DIRECT_CHATS, true)

    fun setDirectChatsAlertEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIF_DIRECT_CHATS, value).apply()
    }

    fun isFriendOnlineAlertEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIF_FRIEND_ONLINE, true)

    fun setFriendOnlineAlertEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIF_FRIEND_ONLINE, value).apply()
    }

    fun isTypingAlertsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIF_TYPING_ALERTS, true)

    fun setTypingAlertsEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIF_TYPING_ALERTS, value).apply()
    }

    fun isMissedCallAndSyncAlertEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIF_MISSED_CALL_SYNC, true)

    fun setMissedCallAndSyncAlertEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIF_MISSED_CALL_SYNC, value).apply()
    }

    fun isDefaultBluetoothAutoRouteEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DEFAULT_BT_AUTO_ROUTE, true)

    fun setDefaultBluetoothAutoRouteEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_DEFAULT_BT_AUTO_ROUTE, value).apply()
    }

    fun isCallPipEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CALL_PIP_ENABLED, true)

    fun setCallPipEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_CALL_PIP_ENABLED, value).apply()
    }

    fun hasPromptedOverlayPermission(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PIP_OVERLAY_PROMPTED_ONCE, false)

    fun markOverlayPermissionPrompted(context: Context) {
        prefs(context).edit().putBoolean(KEY_PIP_OVERLAY_PROMPTED_ONCE, true).apply()
    }

    fun getCallThemeId(context: Context): String =
        prefs(context).getString(KEY_CALL_SCREEN_THEME, StudyVerseCallScreenTheme.MIDNIGHT_SAPPHIRE.id)
            ?: StudyVerseCallScreenTheme.MIDNIGHT_SAPPHIRE.id

    fun setCallThemeId(context: Context, themeId: String) {
        prefs(context).edit().putString(KEY_CALL_SCREEN_THEME, themeId).apply()
    }

    fun isNewDeviceAlertsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NEW_DEVICE_ALERTS, true)

    fun setNewDeviceAlertsEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_NEW_DEVICE_ALERTS, value).apply()
    }

    fun isAutoDownloadPhotos(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO_DL_PHOTOS, true)
    fun setAutoDownloadPhotos(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_DL_PHOTOS, value).apply()
    }

    fun isAutoDownloadVideos(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO_DL_VIDEOS, true)
    fun setAutoDownloadVideos(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_DL_VIDEOS, value).apply()
    }

    fun isAutoDownloadDocs(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO_DL_DOCS, true)
    fun setAutoDownloadDocs(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_DL_DOCS, value).apply()
    }

    fun getMediaUploadQuality(context: Context): String =
        prefs(context).getString(KEY_UPLOAD_QUALITY, "hd_100mb") ?: "hd_100mb"

    fun setMediaUploadQuality(context: Context, quality: String) {
        prefs(context).edit().putString(KEY_UPLOAD_QUALITY, quality).apply()
    }

    fun isAutoDeleteMediaEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO_DELETE_ENABLED, false)
    fun setAutoDeleteMediaEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_DELETE_ENABLED, value).apply()
    }

    fun getAutoDeleteRetentionHours(context: Context): Int = prefs(context).getInt(KEY_AUTO_DELETE_HOURS, 24)
    fun setAutoDeleteRetentionHours(context: Context, hours: Int) {
        prefs(context).edit().putInt(KEY_AUTO_DELETE_HOURS, hours).apply()
    }

    fun getDateOfBirth(context: Context, uid: String?): String {
        if (uid.isNullOrBlank()) return ""
        return prefs(context).getString("$KEY_DOB_PREFIX$uid", "") ?: ""
    }

    fun setDateOfBirth(context: Context, uid: String?, dob: String) {
        if (uid.isNullOrBlank()) return
        prefs(context).edit().putString("$KEY_DOB_PREFIX$uid", dob).apply()
    }

    fun loadStatusPrivacySummary(context: Context, uid: String?): Triple<StatusPrivacyMode, Set<String>, Set<String>> {
        if (uid.isNullOrBlank()) return Triple(StatusPrivacyMode.ALL_FRIENDS, emptySet(), emptySet())
        val sp = context.applicationContext.getSharedPreferences(STATUS_PRIVACY_PREFS, Context.MODE_PRIVATE)
        val mode = StatusPrivacyMode.fromWire(sp.getString("mode_$uid", StatusPrivacyMode.ALL_FRIENDS.wireValue))
        val allowed = sp.getStringSet("allowed_$uid", emptySet())?.toSet().orEmpty()
        val excluded = sp.getStringSet("excluded_$uid", emptySet())?.toSet().orEmpty()
        return Triple(mode, allowed, excluded)
    }

    fun saveStatusPrivacy(
        context: Context,
        uid: String?,
        mode: StatusPrivacyMode,
        allowed: Set<String>,
        excluded: Set<String>
    ) {
        if (uid.isNullOrBlank()) return
        val sp = context.applicationContext.getSharedPreferences(STATUS_PRIVACY_PREFS, Context.MODE_PRIVATE)
        sp.edit()
            .putString("mode_$uid", mode.wireValue)
            .putStringSet("allowed_$uid", allowed)
            .putStringSet("excluded_$uid", excluded)
            .apply()
    }
}

private enum class StudyVerseCallScreenTheme(
    val id: String,
    val label: String,
    val swatchColors: List<Color>,
    val isLight: Boolean = false
) {
    MIDNIGHT_SAPPHIRE(
        id = "midnight_sapphire",
        label = "Midnight Sapphire",
        swatchColors = listOf(Color(0xFF0B1020), Color(0xFF1D4ED8))
    ),
    AURORA_GLASS(
        id = "aurora_glass",
        label = "Aurora Glass",
        swatchColors = listOf(Color(0xFF061E26), Color(0xFF2DD4BF))
    ),
    ROYAL_VELVET(
        id = "royal_velvet",
        label = "Royal Velvet",
        swatchColors = listOf(Color(0xFF1A0B2E), Color(0xFFA855F7))
    ),
    MINIMAL_IVORY(
        id = "minimal_ivory",
        label = "Minimal Ivory",
        swatchColors = listOf(Color(0xFFFAF9F6), Color(0xFFD6D3D1)),
        isLight = true
    );

    companion object {
        fun fromId(id: String?): StudyVerseCallScreenTheme =
            entries.firstOrNull { it.id == id } ?: MIDNIGHT_SAPPHIRE
    }
}

private enum class SettingsSubRoute(val title: String) {
    MAIN("Settings"),
    NOTIFICATIONS("Notifications & Live Alerts"),
    PRIVACY("Privacy & Safety"),
    ACTIVE_DEVICES("Active Devices"),
    STORAGE_MEDIA("Storage & Media")
}

private enum class AccountEditField {
    NAME,
    USERNAME
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SnapchatSettingsSheet(
    sessionState: AuthSessionState,
    publicProfile: PublicUserDirectory?,
    privateProfile: PrivateUserProfile?,
    blockedUsers: List<BlockedUserDoc>,
    peerProfiles: Map<String, PublicUserDirectory>,
    notifyWithChatPreview: Boolean,
    themePreference: ThemePreference?,
    onThemePreferenceChange: ((ThemePreference) -> Unit)?,
    onToggleNotifyWithChatPreview: () -> Unit,
    onUnblockUser: (String) -> Unit,
    onUpdatePrivacy: (showOnline: Boolean, showLastSeen: Boolean, allowFriendRequests: Boolean) -> Unit,
    onUpdateAccountIdentity: ((displayName: String, username: String) -> Unit)? = null,
    onOpenAdminDashboard: (() -> Unit)? = null,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val profileRepository = remember(context) {
        FirestoreUserProfileRepository(context.applicationContext, Firebase.auth)
    }

    val currentUid = (sessionState as? AuthSessionState.Authenticated)?.uid ?: publicProfile?.uid
    val signedInEmail = (sessionState as? AuthSessionState.Authenticated)?.email
        ?.takeIf { it.isNotBlank() }
        ?: privateProfile?.email.orEmpty()
    val isEmailVerified = (sessionState as? AuthSessionState.Authenticated)?.isEmailVerified
        ?: privateProfile?.emailVerified
        ?: false
    val isAdminUser = isStudyVerseDualAdmin(email = signedInEmail, uid = currentUid)

    val displayName = publicProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: (sessionState as? AuthSessionState.Authenticated)?.displayName
        ?: "StudyVerse Learner"
    val username = publicProfile?.username?.trim().orEmpty()

    var currentRoute by remember { mutableStateOf(SettingsSubRoute.MAIN) }

    // My Account Birthday state
    var dateOfBirth by remember(currentUid) {
        mutableStateOf(StudyVerseAppSettingsStore.getDateOfBirth(context, currentUid))
    }

    // Notifications & Live Alerts states (6 core toggles + preview/story toggles)
    var incomingCallsAlert by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isIncomingCallsAlertEnabled(context))
    }
    var directChatsAlert by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isDirectChatsAlertEnabled(context))
    }
    var friendOnlineAlert by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isFriendOnlineAlertEnabled(context))
    }
    var typingAlerts by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isTypingAlertsEnabled(context))
    }
    var screenshotAlertsEnabled by remember(context) {
        mutableStateOf(StudyVerseScreenshotEventBus.isScreenshotAlertsEnabled(context))
    }
    var missedCallSyncAlert by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isMissedCallAndSyncAlertEnabled(context))
    }
    var storyNoteNotificationsEnabled by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isStoryNoteNotificationsEnabled(context))
    }

    // Privacy & Safety states
    var showOnline by remember(privateProfile?.showOnlineStatus, publicProfile?.showOnlineStatus) {
        mutableStateOf(privateProfile?.showOnlineStatus ?: publicProfile?.showOnlineStatus ?: true)
    }
    var showLastSeen by remember(privateProfile?.showLastSeen, publicProfile?.showLastSeen) {
        mutableStateOf(privateProfile?.showLastSeen ?: publicProfile?.showLastSeen ?: true)
    }
    var allowRequests by remember(privateProfile?.allowFriendRequests) {
        mutableStateOf(privateProfile?.allowFriendRequests ?: true)
    }
    var readReceiptsEnabled by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isReadReceiptsEnabled(context))
    }
    var statusPrivacyState by remember(context, currentUid) {
        mutableStateOf(StudyVerseAppSettingsStore.loadStatusPrivacySummary(context, currentUid))
    }
    var hasPinConfigured by remember {
        mutableStateOf(ChatLockManager.hasPinConfigured(context))
    }

    // Calls & Appearance states
    var defaultBluetoothAutoRoute by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isDefaultBluetoothAutoRouteEnabled(context))
    }
    var callPipEnabled by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isCallPipEnabled(context))
    }
    var selectedCallTheme by remember(context) {
        mutableStateOf(
            StudyVerseCallScreenTheme.fromId(StudyVerseAppSettingsStore.getCallThemeId(context))
        )
    }

    // Dialog & Sub-sheet states
    var editingAccountField by remember { mutableStateOf<AccountEditField?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showStatusPrivacySheet by remember { mutableStateOf(false) }
    var showBlockedUsersSheet by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showInternalAdminDashboard by remember { mutableStateOf(false) }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }

    // Multi-device session tracking states
    var deviceSessions by remember(currentUid) { mutableStateOf<List<DeviceSessionItem>>(emptyList()) }
    var deviceToRevoke by remember { mutableStateOf<DeviceSessionItem?>(null) }
    var isRevokingDevice by remember { mutableStateOf(false) }
    var newDeviceAlertsEnabled by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isNewDeviceAlertsEnabled(context))
    }
    var autoDlPhotos by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isAutoDownloadPhotos(context))
    }
    var autoDlVideos by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isAutoDownloadVideos(context))
    }
    var autoDlDocs by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isAutoDownloadDocs(context))
    }
    var uploadQuality by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.getMediaUploadQuality(context))
    }
    var autoDeleteEnabled by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.isAutoDeleteMediaEnabled(context))
    }
    var autoDeleteRetentionHours by remember(context) {
        mutableStateOf(StudyVerseAppSettingsStore.getAutoDeleteRetentionHours(context))
    }
    var cacheSizeMb by remember(context) {
        mutableStateOf(calculateCacheSizeMb(context))
    }

    LaunchedEffect(currentUid) {
        val uid = currentUid?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        profileRepository.recordCurrentDeviceSession(context, uid)
        profileRepository.observeDeviceSessions(context, uid)
            .catch { }
            .collect { sessions ->
                deviceSessions = sessions
            }
    }

    // Hydrate DOB & persisted settings preferences from Firestore when signed in
    LaunchedEffect(currentUid) {
        val uid = currentUid?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        profileRepository.getDateOfBirth(uid).onSuccess { remoteDob ->
            if (!remoteDob.isNullOrBlank()) {
                dateOfBirth = remoteDob
                StudyVerseAppSettingsStore.setDateOfBirth(context, uid, remoteDob)
            }
        }
        profileRepository.getUserSettingsPreferences(uid).onSuccess { prefs ->
            (prefs["incomingCallsAlert"] as? Boolean)?.let {
                incomingCallsAlert = it
                StudyVerseAppSettingsStore.setIncomingCallsAlertEnabled(context, it)
            }
            (prefs["directChatsAlert"] as? Boolean)?.let {
                directChatsAlert = it
                StudyVerseAppSettingsStore.setDirectChatsAlertEnabled(context, it)
            }
            (prefs["friendOnlineAlert"] as? Boolean)?.let {
                friendOnlineAlert = it
                StudyVerseAppSettingsStore.setFriendOnlineAlertEnabled(context, it)
            }
            (prefs["typingAlerts"] as? Boolean)?.let {
                typingAlerts = it
                StudyVerseAppSettingsStore.setTypingAlertsEnabled(context, it)
            }
            (prefs["screenshotAlerts"] as? Boolean)?.let {
                screenshotAlertsEnabled = it
                StudyVerseScreenshotEventBus.setScreenshotAlertsEnabled(context, it)
            }
            (prefs["missedCallSyncAlert"] as? Boolean)?.let {
                missedCallSyncAlert = it
                StudyVerseAppSettingsStore.setMissedCallAndSyncAlertEnabled(context, it)
            }
            (prefs["readReceiptsEnabled"] as? Boolean)?.let {
                readReceiptsEnabled = it
                StudyVerseAppSettingsStore.setReadReceiptsEnabled(context, it)
            }
            (prefs["defaultBluetoothAutoRoute"] as? Boolean)?.let {
                defaultBluetoothAutoRoute = it
                StudyVerseAppSettingsStore.setDefaultBluetoothAutoRouteEnabled(context, it)
            }
            (prefs["callPipEnabled"] as? Boolean)?.let {
                callPipEnabled = it
                StudyVerseAppSettingsStore.setCallPipEnabled(context, it)
            }
            (prefs["callScreenTheme"] as? String)?.let { themeId ->
                val resolved = StudyVerseCallScreenTheme.fromId(themeId)
                selectedCallTheme = resolved
                StudyVerseAppSettingsStore.setCallThemeId(context, resolved.id)
            }
            (prefs["newDeviceAlerts"] as? Boolean)?.let {
                newDeviceAlertsEnabled = it
                StudyVerseAppSettingsStore.setNewDeviceAlertsEnabled(context, it)
            }
            (prefs["autoDlPhotos"] as? Boolean)?.let {
                autoDlPhotos = it
                StudyVerseAppSettingsStore.setAutoDownloadPhotos(context, it)
            }
            (prefs["autoDlVideos"] as? Boolean)?.let {
                autoDlVideos = it
                StudyVerseAppSettingsStore.setAutoDownloadVideos(context, it)
            }
            (prefs["autoDlDocs"] as? Boolean)?.let {
                autoDlDocs = it
                StudyVerseAppSettingsStore.setAutoDownloadDocs(context, it)
            }
            (prefs["uploadQuality"] as? String)?.let { quality ->
                uploadQuality = quality
                StudyVerseAppSettingsStore.setMediaUploadQuality(context, quality)
            }
            (prefs["autoDeleteEnabled"] as? Boolean)?.let {
                autoDeleteEnabled = it
                StudyVerseAppSettingsStore.setAutoDeleteMediaEnabled(context, it)
            }
            (prefs["autoDeleteHours"] as? Number)?.toInt()?.let { hours ->
                autoDeleteRetentionHours = hours
                StudyVerseAppSettingsStore.setAutoDeleteRetentionHours(context, hours)
            }
        }
    }

    fun syncSettingToCloud(key: String, value: Any) {
        val uid = currentUid?.takeIf { it.isNotBlank() } ?: return
        scope.launch {
            profileRepository.updateUserSettingsPreferences(uid, mapOf(key to value))
        }
    }

    val statusPrivacySummary = remember(statusPrivacyState) {
        val (mode, allowed, excluded) = statusPrivacyState
        when (mode) {
            StatusPrivacyMode.ALL_FRIENDS -> "Everyone (Friends)"
            StatusPrivacyMode.EXCEPT -> if (excluded.isEmpty()) "Friends Except..." else "Friends except ${excluded.size}"
            StatusPrivacyMode.ONLY_WITH -> if (allowed.isEmpty()) "Custom Friends..." else "Only ${allowed.size} friend${if (allowed.size == 1) "" else "s"}"
        }
    }

    val activeNotificationAlertsCount = listOf(
        incomingCallsAlert,
        directChatsAlert,
        friendOnlineAlert,
        typingAlerts,
        screenshotAlertsEnabled,
        missedCallSyncAlert
    ).count { it }

    Dialog(
        onDismissRequest = {
            if (currentRoute != SettingsSubRoute.MAIN) {
                currentRoute = SettingsSubRoute.MAIN
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(enabled = true) {
            if (currentRoute != SettingsSubRoute.MAIN) {
                currentRoute = SettingsSubRoute.MAIN
            } else {
                onDismiss()
            }
        }

        Scaffold(
            containerColor = SettingsIvoryBg,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                )
            },
            topBar = {
                Surface(
                    color = SettingsIvoryCard,
                    shadowElevation = 1.dp,
                    border = BorderStroke(0.6.dp, SettingsHairline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (currentRoute != SettingsSubRoute.MAIN) {
                                    currentRoute = SettingsSubRoute.MAIN
                                } else {
                                    onDismiss()
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (currentRoute != SettingsSubRoute.MAIN) "Back to Settings" else "Close Settings",
                                tint = SettingsSapphireDeep
                            )
                        }
                        Text(
                            text = currentRoute.title,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = SettingsSapphireDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Crossfade(
                    targetState = currentRoute,
                    animationSpec = tween(180),
                    label = "settingsSubRouteCrossfade",
                    modifier = Modifier.widthIn(max = 760.dp)
                ) { route ->
                    when (route) {
                        SettingsSubRoute.MAIN -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                                    .testTag("settings_main_screen"),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                // 1. MY ACCOUNT
                                SettingsGroupHeader(title = "MY ACCOUNT")
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = SettingsIvoryCard,
                                    border = BorderStroke(1.dp, SettingsHairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_my_account_section")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        SettingsAccountRow(
                                            icon = Icons.Rounded.PersonOutline,
                                            label = "Name",
                                            value = displayName,
                                            testTag = "settings_account_name_row",
                                            onClick = {
                                                if (sessionState is AuthSessionState.Authenticated) {
                                                    editingAccountField = AccountEditField.NAME
                                                }
                                            }
                                        )
                                        SettingsHairlineDivider()
                                        SettingsAccountRow(
                                            icon = Icons.Rounded.AlternateEmail,
                                            label = "Username",
                                            value = if (username.isNotBlank()) "@$username" else "Set username",
                                            testTag = "settings_account_username_row",
                                            onClick = {
                                                if (sessionState is AuthSessionState.Authenticated) {
                                                    editingAccountField = AccountEditField.USERNAME
                                                }
                                            }
                                        )
                                        SettingsHairlineDivider()
                                        SettingsAccountRow(
                                            icon = Icons.Rounded.Cake,
                                            label = "Birthday",
                                            value = dateOfBirth.ifBlank { "Add your birthday" },
                                            valueMuted = dateOfBirth.isBlank(),
                                            testTag = "settings_account_birthday_row",
                                            onClick = {
                                                if (sessionState is AuthSessionState.Authenticated) {
                                                    showDatePicker = true
                                                }
                                            }
                                        )
                                        SettingsHairlineDivider()
                                        SettingsAccountRow(
                                            icon = Icons.Rounded.Email,
                                            label = "Google Email",
                                            value = signedInEmail.ifBlank { "Not signed in" },
                                            trailingBadge = if (isEmailVerified) "Verified" else null,
                                            showChevron = false,
                                            testTag = "settings_account_email_row",
                                            onClick = null
                                        )
                                        SettingsHairlineDivider()
                                        val activeDeviceCount = if (sessionState is AuthSessionState.Authenticated) {
                                            deviceSessions.size.coerceAtLeast(1)
                                        } else {
                                            0
                                        }
                                        SettingsAccountRow(
                                            icon = Icons.Rounded.Devices,
                                            label = "Active Devices",
                                            value = when {
                                                sessionState !is AuthSessionState.Authenticated -> "Sign in to view"
                                                activeDeviceCount == 1 -> "1 device"
                                                else -> "$activeDeviceCount devices"
                                            },
                                            trailingBadge = if (activeDeviceCount > 1) "$activeDeviceCount" else null,
                                            showChevron = sessionState is AuthSessionState.Authenticated,
                                            testTag = "settings_active_devices_row",
                                            onClick = {
                                                if (sessionState is AuthSessionState.Authenticated) {
                                                    currentRoute = SettingsSubRoute.ACTIVE_DEVICES
                                                }
                                            }
                                        )
                                    }
                                }

                                // 2. NOTIFICATIONS & LIVE ALERTS + PRIVACY & SAFETY (Dedicated Sub-Screens)
                                SettingsGroupHeader(title = "ALERTS & PRIVACY")
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = SettingsIvoryCard,
                                    border = BorderStroke(1.dp, SettingsHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        SettingsCategoryEntryRow(
                                            icon = Icons.Rounded.NotificationsActive,
                                            iconTint = SettingsSapphire,
                                            title = "Notifications & Live Alerts",
                                            subtitle = "Calls, messages, online, typing & screenshot alerts",
                                            badgeText = "$activeNotificationAlertsCount/6 ON",
                                            testTag = "settings_open_notifications_subscreen",
                                            onClick = { currentRoute = SettingsSubRoute.NOTIFICATIONS }
                                        )
                                        SettingsHairlineDivider()
                                        SettingsCategoryEntryRow(
                                            icon = Icons.Rounded.Security,
                                            iconTint = SettingsSapphireDeep,
                                            title = "Privacy & Safety",
                                            subtitle = "Story privacy, online & last seen, read receipts, blocks",
                                            badgeText = if (blockedUsers.isNotEmpty()) "${blockedUsers.size} blocked" else null,
                                            badgeColor = SettingsCrimson,
                                            testTag = "settings_open_privacy_subscreen",
                                            onClick = { currentRoute = SettingsSubRoute.PRIVACY }
                                        )
                                    }
                                }

                                // 3. CALLS & APPEARANCE
                                SettingsGroupHeader(title = "CALLS & APPEARANCE")
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = SettingsIvoryCard,
                                    border = BorderStroke(1.dp, SettingsHairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_calls_appearance_section")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.Bluetooth,
                                            title = "Default Bluetooth Auto-Route",
                                            subtitle = "Automatically route call audio to connected earbuds",
                                            checked = defaultBluetoothAutoRoute,
                                            testTag = "settings_default_bluetooth_switch",
                                            onCheckedChange = { checked ->
                                                defaultBluetoothAutoRoute = checked
                                                StudyVerseAppSettingsStore.setDefaultBluetoothAutoRouteEnabled(context, checked)
                                                syncSettingToCloud("defaultBluetoothAutoRoute", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.PictureInPictureAlt,
                                            title = "Picture-in-Picture (PiP)",
                                            subtitle = "Keep active video calls floating when leaving the app",
                                            checked = callPipEnabled,
                                            testTag = "settings_call_pip_switch",
                                            onCheckedChange = { checked ->
                                                val wasEnabled = callPipEnabled
                                                callPipEnabled = checked
                                                StudyVerseAppSettingsStore.setCallPipEnabled(context, checked)
                                                syncSettingToCloud("callPipEnabled", checked)
                                                if (!wasEnabled && checked) {
                                                    val overlayGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                                                        Settings.canDrawOverlays(context)
                                                    if (!overlayGranted &&
                                                        !StudyVerseAppSettingsStore.hasPromptedOverlayPermission(context)
                                                    ) {
                                                        StudyVerseAppSettingsStore.markOverlayPermissionPrompted(context)
                                                        showOverlayPermissionDialog = true
                                                    }
                                                }
                                            }
                                        )
                                        if (themePreference != null && onThemePreferenceChange != null) {
                                            HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Palette,
                                                        contentDescription = null,
                                                        tint = SettingsSapphire,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "Theme",
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = SettingsInk
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    ThemePreference.entries.forEach { option ->
                                                        val selected = themePreference == option
                                                        FilterChip(
                                                            selected = selected,
                                                            onClick = { onThemePreferenceChange(option) },
                                                            label = {
                                                                Text(
                                                                    text = option.label,
                                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                                )
                                                            },
                                                            colors = FilterChipDefaults.filterChipColors(
                                                                selectedContainerColor = SettingsSapphireSoft,
                                                                selectedLabelColor = SettingsSapphire
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .minimumInteractiveComponentSize()
                                                                .testTag("profile_theme_${option.name.lowercase(Locale.ROOT)}")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                                        imageVector = Icons.Rounded.Call,
                                                        contentDescription = null,
                                                        tint = SettingsSapphire,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column {
                                                        Text(
                                                            text = "Call Screen Theme",
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = SettingsInk
                                                        )
                                                        Text(
                                                            text = selectedCallTheme.label,
                                                            fontSize = 12.sp,
                                                            color = SettingsMuted
                                                        )
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                StudyVerseCallScreenTheme.entries.forEach { preset ->
                                                    val isSelected = selectedCallTheme == preset
                                                    Surface(
                                                        onClick = {
                                                            selectedCallTheme = preset
                                                            StudyVerseAppSettingsStore.setCallThemeId(context, preset.id)
                                                            syncSettingToCloud("callScreenTheme", preset.id)
                                                        },
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = if (isSelected) SettingsSapphireSoft else SettingsIvoryBg,
                                                        border = BorderStroke(
                                                            width = if (isSelected) 1.5.dp else 1.dp,
                                                            color = if (isSelected) SettingsSapphire else SettingsHairline
                                                        ),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("settings_call_theme_${preset.id}")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(20.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Brush.linearGradient(preset.swatchColors))
                                                                    .border(
                                                                        width = 1.dp,
                                                                        color = if (preset.isLight) Color(0xFFCBD5E1) else Color.White.copy(alpha = 0.65f),
                                                                        shape = CircleShape
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                if (isSelected) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Check,
                                                                        contentDescription = "Selected",
                                                                        tint = if (preset.isLight) SettingsSapphire else Color.White,
                                                                        modifier = Modifier.size(12.dp)
                                                                    )
                                                                }
                                                            }
                                                            Text(
                                                                text = preset.label,
                                                                fontSize = 12.5.sp,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isSelected) SettingsSapphire else SettingsInk,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // 3B. STORAGE & MEDIA
                                SettingsGroupHeader(title = "STORAGE & MEDIA")
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = SettingsIvoryCard,
                                    border = BorderStroke(1.dp, SettingsHairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_storage_media_section")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Auto-Download Media",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SettingsSapphireDeep
                                        )
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.Storage,
                                            title = "Photos",
                                            subtitle = "Automatically download incoming photos",
                                            checked = autoDlPhotos,
                                            testTag = "settings_main_autodl_photos_switch",
                                            onCheckedChange = { checked ->
                                                autoDlPhotos = checked
                                                StudyVerseAppSettingsStore.setAutoDownloadPhotos(context, checked)
                                                syncSettingToCloud("autoDlPhotos", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.Storage,
                                            title = "Videos",
                                            subtitle = "Automatically download videos (up to 100 MB)",
                                            checked = autoDlVideos,
                                            testTag = "settings_main_autodl_videos_switch",
                                            onCheckedChange = { checked ->
                                                autoDlVideos = checked
                                                StudyVerseAppSettingsStore.setAutoDownloadVideos(context, checked)
                                                syncSettingToCloud("autoDlVideos", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.Storage,
                                            title = "Documents",
                                            subtitle = "Automatically download files & PDFs",
                                            checked = autoDlDocs,
                                            testTag = "settings_main_autodl_docs_switch",
                                            onCheckedChange = { checked ->
                                                autoDlDocs = checked
                                                StudyVerseAppSettingsStore.setAutoDownloadDocs(context, checked)
                                                syncSettingToCloud("autoDlDocs", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "Media Upload Quality",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SettingsInk
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf(
                                                    "standard" to "Standard",
                                                    "hd_100mb" to "HD Original 100 MB"
                                                ).forEach { (id, label) ->
                                                    val selected = uploadQuality == id
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = {
                                                            uploadQuality = id
                                                            StudyVerseAppSettingsStore.setMediaUploadQuality(context, id)
                                                            syncSettingToCloud("uploadQuality", id)
                                                        },
                                                        label = {
                                                            Text(
                                                                text = label,
                                                                fontSize = 12.sp,
                                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                                maxLines = 1
                                                            )
                                                        },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = SettingsSapphireSoft,
                                                            selectedLabelColor = SettingsSapphire
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("settings_main_upload_quality_$id")
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "Auto-Delete Uploaded Media",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SettingsInk
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf(
                                                    0 to "Off",
                                                    24 to "24h",
                                                    168 to "7d",
                                                    720 to "30d"
                                                ).forEach { (hours, label) ->
                                                    val selected = if (hours == 0) {
                                                        !autoDeleteEnabled
                                                    } else {
                                                        autoDeleteEnabled && autoDeleteRetentionHours == hours
                                                    }
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = {
                                                            if (hours == 0) {
                                                                autoDeleteEnabled = false
                                                                StudyVerseAppSettingsStore.setAutoDeleteMediaEnabled(context, false)
                                                                syncSettingToCloud("autoDeleteEnabled", false)
                                                            } else {
                                                                autoDeleteEnabled = true
                                                                autoDeleteRetentionHours = hours
                                                                StudyVerseAppSettingsStore.setAutoDeleteMediaEnabled(context, true)
                                                                StudyVerseAppSettingsStore.setAutoDeleteRetentionHours(context, hours)
                                                                syncSettingToCloud("autoDeleteEnabled", true)
                                                                syncSettingToCloud("autoDeleteHours", hours)
                                                            }
                                                        },
                                                        label = {
                                                            Text(
                                                                text = label,
                                                                fontSize = 12.sp,
                                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                            )
                                                        },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = SettingsSapphireSoft,
                                                            selectedLabelColor = SettingsSapphire
                                                        ),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("settings_main_autodelete_$label")
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Clear Media Cache",
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SettingsInk
                                                )
                                                Text(
                                                    text = String.format(Locale.getDefault(), "%.1f MB cached", cacheSizeMb),
                                                    fontSize = 12.sp,
                                                    color = SettingsMuted
                                                )
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    clearAppCache(context)
                                                    cacheSizeMb = calculateCacheSizeMb(context)
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar("Media cache cleared.")
                                                    }
                                                },
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = SettingsCrimson.copy(alpha = 0.12f),
                                                    contentColor = SettingsCrimson
                                                ),
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("settings_main_clear_cache_button")
                                            ) {
                                                Text("Clear", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                            }
                                        }
                                    }
                                }

                                // 4. SUPPORT & EXCLUSIVE ADMIN SHORTCUT
                                SettingsGroupHeader(title = if (isAdminUser) "ADMIN & SUPPORT" else "SUPPORT")
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = SettingsIvoryCard,
                                    border = BorderStroke(1.dp, SettingsHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (isAdminUser) {
                                            SettingsCategoryEntryRow(
                                                icon = Icons.Rounded.AdminPanelSettings,
                                                iconTint = SettingsSapphire,
                                                title = "Admin Dashboard",
                                                subtitle = "Users, global notice, maintenance & content safety",
                                                badgeText = "Admin",
                                                testTag = "settings_admin_dashboard_row",
                                                onClick = {
                                                    if (onOpenAdminDashboard != null) {
                                                        onDismiss()
                                                        onOpenAdminDashboard()
                                                    } else {
                                                        showInternalAdminDashboard = true
                                                    }
                                                }
                                            )
                                            SettingsHairlineDivider()
                                        }
                                        SettingsCategoryEntryRow(
                                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                                            iconTint = SettingsSapphireDeep,
                                            title = "Help & App Info",
                                            subtitle = "StudyVerse v${BuildConfig.VERSION_NAME} • Support & safety",
                                            testTag = "settings_help_app_info_row",
                                            onClick = { showHelpDialog = true }
                                        )
                                    }
                                }

                                // 5. SIGN OUT
                                if (sessionState is AuthSessionState.Authenticated) {
                                    Surface(
                                        onClick = { showLogoutDialog = true },
                                        shape = RoundedCornerShape(18.dp),
                                        color = SettingsCrimson.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, SettingsCrimson.copy(alpha = 0.25f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("settings_logout_button")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = null,
                                                tint = SettingsCrimson,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Sign Out",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SettingsCrimson
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }

                        SettingsSubRoute.NOTIFICATIONS -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                                    .testTag("settings_notifications_subscreen"),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                SettingsGroupHeader(title = "LIVE ALERTS")
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = SettingsIvoryCard,
                                    border = BorderStroke(1.dp, SettingsHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.Call,
                                            title = "Incoming Voice & Video Calls",
                                            subtitle = "Ring and display call alerts when friends call you",
                                            checked = incomingCallsAlert,
                                            testTag = "settings_notif_incoming_calls_switch",
                                            onCheckedChange = { checked ->
                                                incomingCallsAlert = checked
                                                StudyVerseAppSettingsStore.setIncomingCallsAlertEnabled(context, checked)
                                                syncSettingToCloud("incomingCallsAlert", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.ChatBubbleOutline,
                                            title = "Direct Chat Messages",
                                            subtitle = "Show real-time alerts for new 1-on-1 chat messages",
                                            checked = directChatsAlert,
                                            testTag = "settings_notif_direct_chats_switch",
                                            onCheckedChange = { checked ->
                                                directChatsAlert = checked
                                                StudyVerseAppSettingsStore.setDirectChatsAlertEnabled(context, checked)
                                                syncSettingToCloud("directChatsAlert", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.Visibility,
                                            title = "Friend Online Alerts",
                                            subtitle = "Notify when an added friend comes online",
                                            checked = friendOnlineAlert,
                                            testTag = "settings_notif_friend_online_switch",
                                            onCheckedChange = { checked ->
                                                friendOnlineAlert = checked
                                                StudyVerseAppSettingsStore.setFriendOnlineAlertEnabled(context, checked)
                                                syncSettingToCloud("friendOnlineAlert", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.Edit,
                                            title = "Typing Indicators & Alerts",
                                            subtitle = "Show live alerts when a friend starts typing to you",
                                            checked = typingAlerts,
                                            testTag = "settings_notif_typing_alerts_switch",
                                            onCheckedChange = { checked ->
                                                typingAlerts = checked
                                                StudyVerseAppSettingsStore.setTypingAlertsEnabled(context, checked)
                                                syncSettingToCloud("typingAlerts", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.Security,
                                            title = "Chat Screenshot Alerts",
                                            subtitle = "Notify in chat when screenshots or media saves occur",
                                            checked = screenshotAlertsEnabled,
                                            testTag = "settings_screenshot_alerts_switch",
                                            onCheckedChange = { checked ->
                                                screenshotAlertsEnabled = checked
                                                StudyVerseScreenshotEventBus.setScreenshotAlertsEnabled(context, checked)
                                                syncSettingToCloud("screenshotAlerts", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.PhoneMissed,
                                            title = "Missed Call & Offline Sync Alerts",
                                            subtitle = "Receive alerts for missed calls and synced offline messages",
                                            checked = missedCallSyncAlert,
                                            testTag = "settings_notif_missed_sync_switch",
                                            onCheckedChange = { checked ->
                                                missedCallSyncAlert = checked
                                                StudyVerseAppSettingsStore.setMissedCallAndSyncAlertEnabled(context, checked)
                                                syncSettingToCloud("missedCallSyncAlert", checked)
                                            }
                                        )
                                    }
                                }

                                SettingsGroupHeader(title = "ALERT DETAILS")
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = SettingsIvoryCard,
                                    border = BorderStroke(1.dp, SettingsHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.NotificationsActive,
                                            title = "Notify with Chat Preview",
                                            subtitle = "Include message snippet inside notification banners",
                                            checked = notifyWithChatPreview,
                                            testTag = "settings_notify_preview_switch",
                                            onCheckedChange = { onToggleNotifyWithChatPreview() }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.NotificationsActive,
                                            title = "Story & Note Alerts",
                                            subtitle = "Notify when friends post a new Story or Note",
                                            checked = storyNoteNotificationsEnabled,
                                            testTag = "settings_story_note_notifications_switch",
                                            onCheckedChange = { checked ->
                                                storyNoteNotificationsEnabled = checked
                                                StudyVerseAppSettingsStore.setStoryNoteNotificationsEnabled(context, checked)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        SettingsSubRoute.PRIVACY -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                                    .testTag("settings_privacy_subscreen"),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                SettingsGroupHeader(title = "PRIVACY CONTROLS")
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = SettingsIvoryCard,
                                    border = BorderStroke(1.dp, SettingsHairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_privacy_chat_lock_section")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SettingsCategoryEntryRow(
                                            icon = Icons.Rounded.Security,
                                            iconTint = SettingsSapphire,
                                            title = "Story Privacy",
                                            subtitle = statusPrivacySummary,
                                            testTag = "settings_status_privacy_row",
                                            compactPadding = true,
                                            onClick = { showStatusPrivacySheet = true }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.Visibility,
                                            title = "Online Status & Last Seen",
                                            subtitle = "Let friends see when you are online or last active",
                                            checked = showOnline && showLastSeen,
                                            testTag = "settings_show_online_switch",
                                            onCheckedChange = { checked ->
                                                showOnline = checked
                                                showLastSeen = checked
                                                onUpdatePrivacy(checked, checked, allowRequests)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.DoneAll,
                                            title = "Read Receipts",
                                            subtitle = "Let friends know when you open their messages",
                                            checked = readReceiptsEnabled,
                                            testTag = "settings_read_receipts_switch",
                                            onCheckedChange = { checked ->
                                                readReceiptsEnabled = checked
                                                StudyVerseAppSettingsStore.setReadReceiptsEnabled(context, checked)
                                                syncSettingToCloud("readReceiptsEnabled", checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        SettingsCategoryEntryRow(
                                            icon = Icons.Rounded.Block,
                                            iconTint = SettingsCrimson,
                                            title = "Blocked Users",
                                            subtitle = if (blockedUsers.isEmpty()) {
                                                "No blocked accounts"
                                            } else {
                                                "${blockedUsers.size} blocked account${if (blockedUsers.size == 1) "" else "s"}"
                                            },
                                            badgeText = if (blockedUsers.isNotEmpty()) "${blockedUsers.size}" else null,
                                            badgeColor = SettingsCrimson,
                                            testTag = "settings_blocked_users_section",
                                            compactPadding = true,
                                            onClick = { showBlockedUsersSheet = true }
                                        )
                                    }
                                }

                                SettingsGroupHeader(title = "SAFETY & APP LOCK")
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = SettingsIvoryCard,
                                    border = BorderStroke(1.dp, SettingsHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SettingsSapphireToggleRow(
                                            icon = Icons.Rounded.PersonOutline,
                                            title = "Allow Friend Requests",
                                            subtitle = "Let learners find you by name or @username",
                                            checked = allowRequests,
                                            testTag = "settings_allow_friend_requests_switch",
                                            onCheckedChange = { checked ->
                                                allowRequests = checked
                                                onUpdatePrivacy(showOnline, showLastSeen, checked)
                                            }
                                        )
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    tint = SettingsSapphire,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = "Chat Lock 4-Digit PIN",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = SettingsInk
                                                    )
                                                    Text(
                                                        text = if (hasPinConfigured) "PIN active for Locked Chats" else "Protect locked chats with a PIN",
                                                        fontSize = 12.sp,
                                                        color = SettingsMuted
                                                    )
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (hasPinConfigured) {
                                                    TextButton(
                                                        onClick = {
                                                            ChatLockManager.clearPin(context)
                                                            hasPinConfigured = false
                                                        },
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Text("Clear", color = SettingsCrimson, fontSize = 12.sp)
                                                    }
                                                }
                                                FilledTonalButton(
                                                    onClick = { showPinDialog = true },
                                                    colors = ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = SettingsSapphireSoft,
                                                        contentColor = SettingsSapphire
                                                    ),
                                                    shape = RoundedCornerShape(999.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("settings_chat_lock_pin_button")
                                                ) {
                                                    Text(
                                                        text = if (hasPinConfigured) "Change" else "Set PIN",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                                        val appLockActive = remember {
                                            StudyVerseAppLockStore.isEnabled(context) && StudyVerseAppLockStore.hasPin(context)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("settings_studyverse_app_lock_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Fingerprint,
                                                    contentDescription = null,
                                                    tint = SettingsSapphire,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = "StudyVerse App Lock",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = SettingsInk
                                                    )
                                                    Text(
                                                        text = if (appLockActive) "PIN & Biometric lock active" else "Lock app on launch with PIN or fingerprint",
                                                        fontSize = 12.sp,
                                                        color = SettingsMuted
                                                    )
                                                }
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    onDismiss()
                                                    StudyVerseAppLockStore.requestOpenSettings()
                                                },
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = SettingsSapphireSoft,
                                                    contentColor = SettingsSapphire
                                                ),
                                                shape = RoundedCornerShape(999.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("settings_studyverse_app_lock_button")
                                            ) {
                                                Text(
                                                    text = if (appLockActive) "Manage" else "Set Up",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsSubRoute.ACTIVE_DEVICES -> {
                            SettingsActiveDevicesSubscreen(
                                sessions = deviceSessions,
                                newDeviceAlertsEnabled = newDeviceAlertsEnabled,
                                onToggleNewDeviceAlerts = { checked ->
                                    newDeviceAlertsEnabled = checked
                                    StudyVerseAppSettingsStore.setNewDeviceAlertsEnabled(context, checked)
                                    syncSettingToCloud("newDeviceAlerts", checked)
                                },
                                onRequestRevokeDevice = { session ->
                                    deviceToRevoke = session
                                }
                            )
                        }

                        SettingsSubRoute.STORAGE_MEDIA -> {
                            SettingsStorageAndMediaSubscreen(
                                autoDlPhotos = autoDlPhotos,
                                autoDlVideos = autoDlVideos,
                                autoDlDocs = autoDlDocs,
                                onTogglePhotos = { checked ->
                                    autoDlPhotos = checked
                                    StudyVerseAppSettingsStore.setAutoDownloadPhotos(context, checked)
                                    syncSettingToCloud("autoDlPhotos", checked)
                                },
                                onToggleVideos = { checked ->
                                    autoDlVideos = checked
                                    StudyVerseAppSettingsStore.setAutoDownloadVideos(context, checked)
                                    syncSettingToCloud("autoDlVideos", checked)
                                },
                                onToggleDocs = { checked ->
                                    autoDlDocs = checked
                                    StudyVerseAppSettingsStore.setAutoDownloadDocs(context, checked)
                                    syncSettingToCloud("autoDlDocs", checked)
                                },
                                uploadQuality = uploadQuality,
                                onSelectQuality = { quality ->
                                    uploadQuality = quality
                                    StudyVerseAppSettingsStore.setMediaUploadQuality(context, quality)
                                    syncSettingToCloud("uploadQuality", quality)
                                },
                                autoDeleteEnabled = autoDeleteEnabled,
                                autoDeleteRetentionHours = autoDeleteRetentionHours,
                                onToggleAutoDelete = { checked ->
                                    autoDeleteEnabled = checked
                                    StudyVerseAppSettingsStore.setAutoDeleteMediaEnabled(context, checked)
                                    syncSettingToCloud("autoDeleteEnabled", checked)
                                },
                                onSelectRetentionHours = { hours ->
                                    autoDeleteRetentionHours = hours
                                    StudyVerseAppSettingsStore.setAutoDeleteRetentionHours(context, hours)
                                    syncSettingToCloud("autoDeleteHours", hours)
                                },
                                cacheSizeMb = cacheSizeMb,
                                onClearCache = {
                                    clearAppCache(context)
                                    cacheSizeMb = calculateCacheSizeMb(context)
                                    scope.launch { snackbarHostState.showSnackbar("Media cache cleared successfully.") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Account Single-Field Editor (Name or Username)
    if (editingAccountField != null && sessionState is AuthSessionState.Authenticated) {
        val field = editingAccountField!!
        var fieldValue by remember(field, displayName, username) {
            mutableStateOf(if (field == AccountEditField.NAME) displayName else username)
        }
        var fieldError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingAccountField = null },
            containerColor = SettingsIvoryCard,
            title = {
                Text(
                    text = if (field == AccountEditField.NAME) "Edit Name" else "Edit Username",
                    color = SettingsInk,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fieldValue,
                        onValueChange = { raw ->
                            fieldValue = if (field == AccountEditField.NAME) {
                                raw.take(60)
                            } else {
                                raw.replace(Regex("[^a-zA-Z0-9_]"), "").take(30)
                            }
                            fieldError = null
                        },
                        singleLine = true,
                        label = { Text(if (field == AccountEditField.NAME) "Display Name" else "Username") },
                        prefix = if (field == AccountEditField.USERNAME) ({ Text("@") }) else null,
                        isError = fieldError != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (fieldError != null) {
                        Text(text = fieldError.orEmpty(), color = SettingsCrimson, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = fieldValue.trim()
                        if (field == AccountEditField.NAME && trimmed.isEmpty()) {
                            fieldError = "Name cannot be empty."
                            return@Button
                        }
                        if (field == AccountEditField.USERNAME && trimmed.length < 3) {
                            fieldError = "Username must be at least 3 characters."
                            return@Button
                        }
                        val nextName = if (field == AccountEditField.NAME) trimmed else displayName
                        val nextUsername = if (field == AccountEditField.USERNAME) {
                            trimmed
                        } else {
                            username.ifBlank { "learner_${sessionState.uid.take(6)}" }
                        }
                        onUpdateAccountIdentity?.invoke(nextName, nextUsername)
                        editingAccountField = null
                        scope.launch { snackbarHostState.showSnackbar("Account updated.") }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SettingsSapphire,
                        contentColor = Color.White
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingAccountField = null }) {
                    Text("Cancel", color = SettingsInk)
                }
            }
        )
    }

    // Material 3 Birthday DatePickerDialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        showDatePicker = false
                        if (selectedMillis != null) {
                            val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            val formattedDob = formatter.format(Date(selectedMillis))
                            dateOfBirth = formattedDob
                            val uid = currentUid
                            StudyVerseAppSettingsStore.setDateOfBirth(context, uid, formattedDob)
                            if (!uid.isNullOrBlank()) {
                                scope.launch {
                                    profileRepository.updateDateOfBirth(uid, formattedDob)
                                    snackbarHostState.showSnackbar("Birthday saved: $formattedDob")
                                }
                            }
                        }
                    }
                ) {
                    Text("Save", color = SettingsSapphire, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = SettingsInk)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showBlockedUsersSheet) {
        SettingsBlockedUsersSheet(
            blockedUsers = blockedUsers,
            peerProfiles = peerProfiles,
            onUnblockUser = { uid ->
                onUnblockUser(uid)
                scope.launch { snackbarHostState.showSnackbar("Account unblocked.") }
            },
            onDismiss = { showBlockedUsersSheet = false }
        )
    }

    if (showStatusPrivacySheet) {
        val (mode, allowed, excluded) = statusPrivacyState
        val availableFriends = remember(peerProfiles, currentUid) {
            peerProfiles.values
                .filter { it.uid.isNotBlank() && it.uid != currentUid }
                .sortedBy { it.displayName.lowercase(Locale.ROOT) }
        }
        SettingsStatusPrivacySheet(
            initialMode = mode,
            initialAllowedUids = allowed,
            initialExcludedUids = excluded,
            friends = availableFriends,
            onDismiss = { showStatusPrivacySheet = false },
            onSave = { newMode, newAllowed, newExcluded ->
                StudyVerseAppSettingsStore.saveStatusPrivacy(
                    context = context,
                    uid = currentUid,
                    mode = newMode,
                    allowed = newAllowed,
                    excluded = newExcluded
                )
                statusPrivacyState = Triple(newMode, newAllowed, newExcluded)
                showStatusPrivacySheet = false
                scope.launch { snackbarHostState.showSnackbar("Story privacy updated.") }
            }
        )
    }

    if (showInternalAdminDashboard && isAdminUser) {
        AdminDashboardSheet(
            adminEmail = signedInEmail,
            blockedUids = blockedUsers.map { it.blockedUid }.toSet(),
            onToggleBlockFallback = { uid, shouldBlock ->
                if (!shouldBlock) onUnblockUser(uid)
            },
            onDismiss = { showInternalAdminDashboard = false }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = SettingsIvoryCard,
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = SettingsSapphire
                )
            },
            title = {
                Text(
                    text = "Help & App Info",
                    color = SettingsInk,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "StudyVerse v${BuildConfig.VERSION_NAME}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SettingsInk
                    )
                    Text(
                        text = "Your study companion with AI Tutor, live exam tracks, 24h Stories, and encrypted chats & calls.",
                        fontSize = 13.sp,
                        color = SettingsMuted
                    )
                    HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                    Text(
                        text = "Safety & Support: $ADMIN_SUPPORT_EMAIL",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = SettingsSapphire
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching {
                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$ADMIN_SUPPORT_EMAIL")
                                putExtra(Intent.EXTRA_SUBJECT, "StudyVerse Support Request")
                            }
                            context.startActivity(mailIntent)
                        }
                        showHelpDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SettingsSapphire,
                        contentColor = Color.White
                    )
                ) {
                    Text("Contact Support", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Close", color = SettingsInk)
                }
            }
        )
    }

    if (showPinDialog) {
        SettingsChatLockPinDialog(
            hasExistingPin = hasPinConfigured,
            onSavePin = { pin ->
                val ok = ChatLockManager.savePin(context, pin)
                if (ok) {
                    hasPinConfigured = true
                    showPinDialog = false
                }
                ok
            },
            onDismiss = { showPinDialog = false }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = SettingsIvoryCard,
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = SettingsCrimson
                )
            },
            title = {
                Text(
                    text = "Sign Out of StudyVerse?",
                    color = SettingsInk,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Your cloud chats, study streaks, and profile remain safely synced.",
                    color = SettingsMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SettingsCrimson,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("settings_logout_confirm_button")
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = SettingsInk)
                }
            }
        )
    }

    deviceToRevoke?.let { targetSession ->
        val deviceLabel = targetSession.deviceModel.ifBlank { "this device" }
        AlertDialog(
            onDismissRequest = { if (!isRevokingDevice) deviceToRevoke = null },
            containerColor = SettingsIvoryCard,
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = SettingsCrimson
                )
            },
            title = {
                Text(
                    text = "Log out $deviceLabel?",
                    color = SettingsInk,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will sign out $deviceLabel (${targetSession.osVersion.ifBlank { "Android" }}) remotely. It will need to sign in again to access StudyVerse.",
                    color = SettingsMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    enabled = !isRevokingDevice,
                    onClick = {
                        val uid = currentUid?.takeIf { it.isNotBlank() } ?: return@Button
                        isRevokingDevice = true
                        scope.launch {
                            val result = profileRepository.revokeDeviceSession(uid, targetSession.deviceId)
                            isRevokingDevice = false
                            deviceToRevoke = null
                            if (result.isSuccess) {
                                snackbarHostState.showSnackbar("$deviceLabel has been logged out.")
                            } else {
                                snackbarHostState.showSnackbar(
                                    result.exceptionOrNull()?.localizedMessage
                                        ?: "Unable to log out $deviceLabel."
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SettingsCrimson,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_logout_device_button")
                ) {
                    Text(if (isRevokingDevice) "Logging out..." else "Log Out Device", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isRevokingDevice,
                    onClick = { deviceToRevoke = null }
                ) {
                    Text("Cancel", color = SettingsInk)
                }
            }
        )
    }

    if (showOverlayPermissionDialog &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
        !Settings.canDrawOverlays(context)
    ) {
        AlertDialog(
            onDismissRequest = { showOverlayPermissionDialog = false },
            containerColor = SettingsIvoryCard,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PictureInPictureAlt,
                    contentDescription = null,
                    tint = SettingsSapphire
                )
            },
            title = {
                Text(
                    text = "Allow Floating Call Overlay?",
                    color = SettingsInk,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "To display floating call windows over other apps, allow StudyVerse to display over other apps in Android Settings.",
                    color = SettingsMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOverlayPermissionDialog = false
                        runCatching {
                            val overlayIntent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(overlayIntent)
                        }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SettingsSapphire,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_overlay_permission_button")
                ) {
                    Text("Open Settings", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showOverlayPermissionDialog = false },
                    modifier = Modifier.testTag("dismiss_overlay_permission_button")
                ) {
                    Text("Not Now", color = SettingsInk)
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = SettingsSapphire,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsHairlineDivider() {
    HorizontalDivider(
        color = SettingsHairline,
        thickness = 0.6.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsAccountRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueMuted: Boolean = false,
    trailingBadge: String? = null,
    showChevron: Boolean = true,
    testTag: String,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SettingsSapphire,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SettingsInk,
            modifier = Modifier.widthIn(min = 84.dp)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = if (valueMuted) SettingsMuted else SettingsInk.copy(alpha = 0.82f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingBadge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SettingsEmerald.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = SettingsEmerald,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = trailingBadge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SettingsEmerald
                    )
                }
            }
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Edit $label",
                tint = SettingsMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsCategoryEntryRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeColor: Color = SettingsSapphire,
    compactPadding: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compactPadding) 0.dp else 16.dp,
                vertical = if (compactPadding) 4.dp else 14.dp
            )
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = SettingsInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = SettingsMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = badgeColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = SettingsMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSapphireToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SettingsSapphire,
                modifier = Modifier.size(19.dp)
            )
            Column {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SettingsInk
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = SettingsMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SettingsSapphire
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsBlockedUsersSheet(
    blockedUsers: List<BlockedUserDoc>,
    peerProfiles: Map<String, PublicUserDirectory>,
    onUnblockUser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SettingsIvoryCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = SettingsCrimson
                    )
                    Text(
                        text = "Blocked Users (${blockedUsers.size})",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SettingsInk
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close blocked users",
                        tint = SettingsInk
                    )
                }
            }

            HorizontalDivider(color = SettingsHairline, thickness = 0.7.dp)

            if (blockedUsers.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SettingsMuted.copy(alpha = 0.6f),
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "No blocked accounts",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SettingsInk
                    )
                    Text(
                        text = "People you block in chats will appear here.",
                        fontSize = 12.5.sp,
                        color = SettingsMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((blockedUsers.size * 68).coerceIn(80, 360).dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(blockedUsers, key = { it.blockedUid }) { block ->
                        val peer = peerProfiles[block.blockedUid]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = peer?.displayName?.takeIf { it.isNotBlank() } ?: block.blockedUid,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SettingsInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = peer?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                                    ?: block.reason?.takeIf { it.isNotBlank() }
                                    ?: "Blocked account"
                                Text(
                                    text = subtitle,
                                    fontSize = 12.sp,
                                    color = SettingsMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = { onUnblockUser(block.blockedUid) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = SettingsSapphireSoft,
                                    contentColor = SettingsSapphire
                                ),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_unblock_${block.blockedUid}")
                            ) {
                                Text("Unblock", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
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
private fun SettingsStatusPrivacySheet(
    initialMode: StatusPrivacyMode,
    initialAllowedUids: Set<String>,
    initialExcludedUids: Set<String>,
    friends: List<PublicUserDirectory>,
    onDismiss: () -> Unit,
    onSave: (StatusPrivacyMode, Set<String>, Set<String>) -> Unit
) {
    var selectedMode by remember { mutableStateOf(initialMode) }
    var allowedUids by remember { mutableStateOf(initialAllowedUids) }
    var excludedUids by remember { mutableStateOf(initialExcludedUids) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SettingsIvoryCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = SettingsSapphire
                    )
                    Text(
                        text = "Story Privacy",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SettingsInk
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close story privacy",
                        tint = SettingsInk
                    )
                }
            }

            Text(
                text = "Choose who can view your 24-hour Stories.",
                fontSize = 13.sp,
                color = SettingsMuted
            )

            val options = listOf(
                Triple(StatusPrivacyMode.ALL_FRIENDS, "Friends", "Share with all your StudyVerse friends"),
                Triple(StatusPrivacyMode.EXCEPT, "Friends Except...", "Hide your stories from selected friends"),
                Triple(StatusPrivacyMode.ONLY_WITH, "Custom", "Only selected friends can view your stories")
            )

            options.forEach { (mode, title, subtitle) ->
                Surface(
                    onClick = { selectedMode = mode },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selectedMode == mode) SettingsSapphireSoft else SettingsIvoryBg,
                    border = BorderStroke(
                        1.dp,
                        if (selectedMode == mode) SettingsSapphire.copy(alpha = 0.5f) else SettingsHairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SettingsInk
                            )
                            Text(
                                text = subtitle,
                                fontSize = 12.sp,
                                color = SettingsMuted
                            )
                        }
                    }
                }
            }

            if (selectedMode != StatusPrivacyMode.ALL_FRIENDS) {
                HorizontalDivider(color = SettingsHairline, thickness = 0.7.dp)
                Text(
                    text = if (selectedMode == StatusPrivacyMode.EXCEPT) {
                        "Select friends to exclude (${excludedUids.size})"
                    } else {
                        "Select friends to share with (${allowedUids.size})"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SettingsInk
                )

                if (friends.isEmpty()) {
                    Text(
                        text = "No friends synced yet. Add friends in Chats to customize Story visibility.",
                        fontSize = 12.5.sp,
                        color = SettingsMuted
                    )
                } else {
                    friends.forEach { friend ->
                        val isChecked = if (selectedMode == StatusPrivacyMode.EXCEPT) {
                            friend.uid in excludedUids
                        } else {
                            friend.uid in allowedUids
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (selectedMode == StatusPrivacyMode.EXCEPT) {
                                        excludedUids = if (isChecked) excludedUids - friend.uid else excludedUids + friend.uid
                                    } else {
                                        allowedUids = if (isChecked) allowedUids - friend.uid else allowedUids + friend.uid
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (selectedMode == StatusPrivacyMode.EXCEPT) {
                                        excludedUids = if (checked) excludedUids + friend.uid else excludedUids - friend.uid
                                    } else {
                                        allowedUids = if (checked) allowedUids + friend.uid else allowedUids - friend.uid
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = friend.displayName.ifBlank { friend.username },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SettingsInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (friend.username.isNotBlank()) {
                                    Text(
                                        text = "@${friend.username}",
                                        fontSize = 12.sp,
                                        color = SettingsMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSave(selectedMode, allowedUids, excludedUids) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SettingsSapphire,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_status_privacy_save_button")
            ) {
                Text("Save Story Privacy", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsChatLockPinDialog(
    hasExistingPin: Boolean,
    onSavePin: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SettingsIvoryCard,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = SettingsSapphire
            )
        },
        title = {
            Text(
                text = if (hasExistingPin) "Update 4-Digit Chat PIN" else "Set 4-Digit Chat PIN",
                color = SettingsInk,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose a 4-digit PIN to protect locked conversations.",
                    fontSize = 13.5.sp,
                    color = SettingsMuted
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        pinInput = raw.filter { it.isDigit() }.take(4)
                        errorText = null
                    },
                    label = { Text("4-Digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorText != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(text = errorText.orEmpty(), color = SettingsCrimson, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinInput.length != 4) {
                        errorText = "Please enter 4 digits."
                    } else if (!onSavePin(pinInput)) {
                        errorText = "Invalid 4-digit PIN."
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SettingsSapphire,
                    contentColor = Color.White
                )
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SettingsInk)
            }
        }
    )
}

@Composable
private fun SettingsActiveDevicesSubscreen(
    sessions: List<DeviceSessionItem>,
    newDeviceAlertsEnabled: Boolean,
    onToggleNewDeviceAlerts: (Boolean) -> Unit,
    onRequestRevokeDevice: (DeviceSessionItem) -> Unit
) {
    val currentSession = sessions.firstOrNull { it.isCurrentDevice }
    val otherDevices = sessions.filter { !it.isCurrentDevice }
    val currentModel = currentSession?.deviceModel?.takeIf { it.isNotBlank() }
        ?: DeviceSessionIdProvider.currentDeviceModel()
    val currentOs = currentSession?.osVersion?.takeIf { it.isNotBlank() }
        ?: DeviceSessionIdProvider.currentOsVersion()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag("settings_active_devices_subscreen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsGroupHeader(title = "THIS DEVICE")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SettingsIvoryCard,
            border = BorderStroke(1.dp, SettingsEmerald.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_device_current_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SettingsEmerald.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = "Current device",
                        tint = SettingsEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = currentModel,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SettingsInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SettingsEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(0.6.dp, SettingsEmerald.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "Current session",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SettingsEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "$currentOs • Active now",
                        fontSize = 12.5.sp,
                        color = SettingsMuted
                    )
                }
            }
        }

        SettingsGroupHeader(title = "OTHER LOGGED-IN DEVICES (${otherDevices.size})")
        if (otherDevices.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SettingsIvoryCard,
                border = BorderStroke(1.dp, SettingsHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("active_devices_empty_other_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = SettingsSapphire,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "No other logged-in devices",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SettingsInk
                        )
                        Text(
                            text = "You'll get an instant alert if a new device signs in with your account.",
                            fontSize = 12.5.sp,
                            color = SettingsMuted
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                otherDevices.forEach { session ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SettingsIvoryCard,
                        border = BorderStroke(1.dp, SettingsHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_device_other_card_${session.deviceId}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(SettingsSapphireSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Devices,
                                        contentDescription = session.deviceModel,
                                        tint = SettingsSapphire,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = session.deviceModel.ifBlank { "Android Device" },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SettingsInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${session.osVersion.ifBlank { "Android" }} • ${formatDeviceLastActive(session.lastActiveAtMs)}",
                                        fontSize = 12.5.sp,
                                        color = SettingsMuted
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onRequestRevokeDevice(session) },
                                border = BorderStroke(1.dp, SettingsCrimson.copy(alpha = 0.4f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = SettingsCrimson
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("logout_device_button_${session.deviceId}")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Log out ${session.deviceModel}",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Log Out Device",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        SettingsGroupHeader(title = "LOGIN SECURITY")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SettingsIvoryCard,
            border = BorderStroke(1.dp, SettingsHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                SettingsSapphireToggleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "New Device Login Alerts",
                    subtitle = "Send a high-priority alert when another device signs in",
                    checked = newDeviceAlertsEnabled,
                    testTag = "settings_new_device_alerts_switch",
                    onCheckedChange = onToggleNewDeviceAlerts
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

private fun formatDeviceLastActive(lastActiveAtMs: Long): String {
    if (lastActiveAtMs <= 0L) return "Last active recently"
    val diffMs = (System.currentTimeMillis() - lastActiveAtMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    return when {
        minutes < 2L -> "Active just now"
        minutes < 60L -> "Last active ${minutes}m ago"
        hours < 24L -> "Last active ${hours}h ago"
        else -> {
            val formatted = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                .format(Date(lastActiveAtMs))
            "Last active $formatted"
        }
    }
}

private fun calculateCacheSizeMb(context: Context): Float {
    val cacheDir = context.applicationContext.cacheDir ?: return 0f
    var totalBytes = 0L
    runCatching {
        cacheDir.walkTopDown().forEach { file ->
            if (file.isFile) totalBytes += file.length()
        }
    }
    return totalBytes.toFloat() / (1024f * 1024f)
}

private fun clearAppCache(context: Context) {
    val cacheDir = context.applicationContext.cacheDir ?: return
    runCatching {
        cacheDir.walkTopDown().forEach { file ->
            if (file.isFile) {
                runCatching { file.delete() }
            }
        }
    }
}

@Composable
private fun SettingsStorageAndMediaSubscreen(
    autoDlPhotos: Boolean,
    autoDlVideos: Boolean,
    autoDlDocs: Boolean,
    onTogglePhotos: (Boolean) -> Unit,
    onToggleVideos: (Boolean) -> Unit,
    onToggleDocs: (Boolean) -> Unit,
    uploadQuality: String,
    onSelectQuality: (String) -> Unit,
    autoDeleteEnabled: Boolean,
    autoDeleteRetentionHours: Int,
    onToggleAutoDelete: (Boolean) -> Unit,
    onSelectRetentionHours: (Int) -> Unit,
    cacheSizeMb: Float,
    onClearCache: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_storage_media_subscreen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsGroupHeader(title = "AUTO-DOWNLOAD MEDIA")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SettingsIvoryCard,
            border = BorderStroke(1.dp, SettingsHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsSapphireToggleRow(
                    icon = Icons.Rounded.Storage,
                    title = "Photos",
                    subtitle = "Automatically download incoming photos",
                    checked = autoDlPhotos,
                    testTag = "settings_autodl_photos_switch",
                    onCheckedChange = onTogglePhotos
                )
                HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                SettingsSapphireToggleRow(
                    icon = Icons.Rounded.Storage,
                    title = "Videos",
                    subtitle = "Automatically download incoming videos (up to 100 MB)",
                    checked = autoDlVideos,
                    testTag = "settings_autodl_videos_switch",
                    onCheckedChange = onToggleVideos
                )
                HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                SettingsSapphireToggleRow(
                    icon = Icons.Rounded.Storage,
                    title = "Documents",
                    subtitle = "Automatically download incoming files & PDFs",
                    checked = autoDlDocs,
                    testTag = "settings_autodl_docs_switch",
                    onCheckedChange = onToggleDocs
                )
            }
        }

        SettingsGroupHeader(title = "MEDIA UPLOAD QUALITY")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SettingsIvoryCard,
            border = BorderStroke(1.dp, SettingsHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = SettingsSapphire,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Upload Quality",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SettingsInk
                        )
                        Text(
                            text = "Choose quality for chat and status media uploads",
                            fontSize = 12.sp,
                            color = SettingsMuted
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "standard" to "Standard (Data Saver)",
                        "hd_100mb" to "HD Original (Up to 100 MB)"
                    ).forEach { (id, label) ->
                        val selected = uploadQuality == id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectQuality(id) },
                            label = { Text(label, fontSize = 11.5.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SettingsSapphireSoft,
                                selectedLabelColor = SettingsSapphire
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_upload_quality_$id")
                        )
                    }
                }
            }
        }

        SettingsGroupHeader(title = "AUTO-DELETE MEDIA")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SettingsIvoryCard,
            border = BorderStroke(1.dp, SettingsHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsSapphireToggleRow(
                    icon = Icons.Rounded.Storage,
                    title = "Auto-Delete Uploaded Media",
                    subtitle = "Automatically purge old cached media and expired stories",
                    checked = autoDeleteEnabled,
                    testTag = "settings_autodelete_enabled_switch",
                    onCheckedChange = onToggleAutoDelete
                )
                if (autoDeleteEnabled) {
                    HorizontalDivider(color = SettingsHairline, thickness = 0.6.dp)
                    Text(
                        text = "Retention Period",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SettingsInk
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            24 to "After 24 Hours",
                            168 to "After 7 Days",
                            720 to "After 30 Days"
                        ).forEach { (hours, label) ->
                            val selected = autoDeleteRetentionHours == hours
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectRetentionHours(hours) },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SettingsSapphireSoft,
                                    selectedLabelColor = SettingsSapphire
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_retention_$hours")
                            )
                        }
                    }
                }
            }
        }

        SettingsGroupHeader(title = "LOCAL STORAGE CACHE")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SettingsIvoryCard,
            border = BorderStroke(1.dp, SettingsHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SettingsSapphireSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = SettingsSapphire,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Cached Media Size",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SettingsInk
                            )
                            Text(
                                text = String.format(Locale.getDefault(), "%.1f MB used", cacheSizeMb),
                                fontSize = 12.5.sp,
                                color = SettingsMuted
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onClearCache,
                    border = BorderStroke(1.dp, SettingsCrimson.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SettingsCrimson
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_clear_cache_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear Cache",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Clear Local Media Cache",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
