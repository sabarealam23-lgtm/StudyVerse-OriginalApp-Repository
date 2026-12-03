package com.example.ui.screens.profile

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.model.PublicUserDirectory
import com.example.data.repository.ADMIN_SUPPORT_EMAIL
import com.example.data.repository.ModerationAppealDoc
import com.example.data.repository.SafetyAlertDoc
import com.example.data.repository.SafetyReportDoc
import com.example.data.repository.approveModerationAppeal
import com.example.data.repository.observeAdminModerationAppeals
import com.example.data.repository.observeAdminSafetyAlerts
import com.example.data.repository.observeAdminSafetyReports
import com.example.data.repository.rejectModerationAppeal
import com.example.data.repository.updateSafetyAlertStatus
import com.example.data.repository.updateSafetyReportStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val IvoryBg = Color(0xFFFAF9F6)
private val IvoryCard = Color(0xFFFFFFFF)
private val IvoryHairline = Color(0xFFE5E7EB)
private val SapphirePrimary = Color(0xFF1D4ED8)
private val SapphireDeep = Color(0xFF0F294A)
private val SapphireSoft = Color(0xFFEFF6FF)
private val InkPrimary = Color(0xFF111827)
private val InkMuted = Color(0xFF64748B)
private val AlertCrimson = Color(0xFFDC2626)
private val EmeraldSuccess = Color(0xFF059669)
private val AmberNotice = Color(0xFFD97706)

private val DUAL_ADMIN_EMAILS = setOf(
    "sabarealam23@gmail.com",
    "sabrealam6390@gmail.com"
)
private const val DUAL_ADMIN_UID = "iX7B54JV5IQsOdMF0KcNK9EOlh93"

internal fun isStudyVerseDualAdmin(email: String?, uid: String?): Boolean {
    val normalizedEmail = email?.trim()?.lowercase(Locale.ROOT).orEmpty()
    val normalizedUid = uid?.trim().orEmpty()
    return normalizedEmail in DUAL_ADMIN_EMAILS ||
        normalizedEmail == ADMIN_SUPPORT_EMAIL.trim().lowercase(Locale.ROOT) ||
        normalizedUid == DUAL_ADMIN_UID
}

data class StudyVerseGlobalAppConfig(
    val noticeEnabled: Boolean = false,
    val noticeTitle: String = "",
    val noticeMessage: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "StudyVerse is currently undergoing scheduled maintenance. Please check back shortly."
)

private object StudyVerseAdminConfigLocalCache {
    private const val PREFS = "studyverse_admin_global_config"
    private const val KEY_NOTICE_ENABLED = "notice_enabled"
    private const val KEY_NOTICE_TITLE = "notice_title"
    private const val KEY_NOTICE_MESSAGE = "notice_message"
    private const val KEY_MAINT_MODE = "maintenance_mode"
    private const val KEY_MAINT_MESSAGE = "maintenance_message"

    fun load(context: Context): StudyVerseGlobalAppConfig {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return StudyVerseGlobalAppConfig(
            noticeEnabled = sp.getBoolean(KEY_NOTICE_ENABLED, false),
            noticeTitle = sp.getString(KEY_NOTICE_TITLE, "") ?: "",
            noticeMessage = sp.getString(KEY_NOTICE_MESSAGE, "") ?: "",
            maintenanceMode = sp.getBoolean(KEY_MAINT_MODE, false),
            maintenanceMessage = sp.getString(
                KEY_MAINT_MESSAGE,
                "StudyVerse is currently undergoing scheduled maintenance. Please check back shortly."
            ) ?: "StudyVerse is currently undergoing scheduled maintenance. Please check back shortly."
        )
    }

    fun save(context: Context, config: StudyVerseGlobalAppConfig) {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sp.edit()
            .putBoolean(KEY_NOTICE_ENABLED, config.noticeEnabled)
            .putString(KEY_NOTICE_TITLE, config.noticeTitle)
            .putString(KEY_NOTICE_MESSAGE, config.noticeMessage)
            .putBoolean(KEY_MAINT_MODE, config.maintenanceMode)
            .putString(KEY_MAINT_MESSAGE, config.maintenanceMessage)
            .apply()
    }
}

internal fun observeGlobalAppConfig(context: Context): Flow<StudyVerseGlobalAppConfig> {
    val appCtx = context.applicationContext
    val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
    return db.collection("app_config").document("global")
        .snapshots()
        .map { snap ->
            if (!snap.exists()) {
                StudyVerseAdminConfigLocalCache.load(appCtx)
            } else {
                val cfg = StudyVerseGlobalAppConfig(
                    noticeEnabled = snap.getBoolean("noticeEnabled") ?: false,
                    noticeTitle = snap.getString("noticeTitle").orEmpty(),
                    noticeMessage = snap.getString("noticeMessage").orEmpty(),
                    maintenanceMode = snap.getBoolean("maintenanceMode") ?: false,
                    maintenanceMessage = snap.getString("maintenanceMessage")
                        ?.takeIf { it.isNotBlank() }
                        ?: "StudyVerse is currently undergoing scheduled maintenance. Please check back shortly."
                )
                StudyVerseAdminConfigLocalCache.save(appCtx, cfg)
                cfg
            }
        }
        .catch {
            emit(StudyVerseAdminConfigLocalCache.load(appCtx))
        }
}

private suspend fun saveGlobalAppConfig(
    context: Context,
    config: StudyVerseGlobalAppConfig,
    adminEmail: String
): Result<Unit> {
    val appCtx = context.applicationContext
    StudyVerseAdminConfigLocalCache.save(appCtx, config)
    val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
    return runCatching {
        db.collection("app_config").document("global")
            .set(
                mapOf(
                    "noticeEnabled" to config.noticeEnabled,
                    "noticeTitle" to config.noticeTitle.trim().take(80),
                    "noticeMessage" to config.noticeMessage.trim().take(280),
                    "maintenanceMode" to config.maintenanceMode,
                    "maintenanceMessage" to config.maintenanceMessage.trim().take(280),
                    "updatedByEmail" to adminEmail.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        Unit
    }
}

private data class AdminManagedUser(
    val profile: PublicUserDirectory,
    val isVerified: Boolean = false,
    val isAdminBlocked: Boolean = false,
    val isSuspended: Boolean = false,
    val warningCount: Long = 0L
)

private data class AdminStoryModerationItem(
    val id: String,
    val authorUid: String,
    val authorName: String,
    val caption: String,
    val mediaType: String,
    val createdAtMs: Long?
)

private val VerifiedCheckBlue = Color(0xFF1D9BF0)

private enum class AdminDashboardTab(val label: String) {
    USERS("Users"),
    SAFETY_ALERTS("Safety Alerts"),
    NOTICE("Notice & Maint."),
    SAFETY("Safety & Content"),
    APPEALS("Appeals")
}

@Composable
internal fun AdminDashboardSheet(
    adminEmail: String,
    blockedUids: Set<String>,
    onToggleBlockFallback: (uid: String, shouldBlock: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val db = remember(context) {
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    }

    var selectedTab by remember { mutableStateOf(AdminDashboardTab.USERS) }
    var searchQuery by remember { mutableStateOf("") }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    // 1. Live registered users from user_directory
    val usersFlow = remember(db) {
        db.collection("user_directory")
            .limit(200)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val profile = doc.toObject(
                        PublicUserDirectory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    val verified = doc.getBoolean("isVerified")
                        ?: doc.getBoolean("adminVerified")
                        ?: false
                    val blocked = doc.getBoolean("isAdminBlocked")
                        ?: doc.getBoolean("isBlocked")
                        ?: false
                    val suspended = doc.getBoolean("isSuspended") ?: false
                    val warningsCount = doc.getLong("warningCount") ?: 0L
                    AdminManagedUser(
                        profile = profile,
                        isVerified = verified,
                        isAdminBlocked = blocked,
                        isSuspended = suspended,
                        warningCount = warningsCount
                    )
                }.sortedByDescending { it.profile.isActivelyOnline(nowMs) }
            }
            .catch { emit(emptyList()) }
    }
    val allUsers by usersFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var localVerifiedOverrides by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var localBlockedOverrides by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var localSuspendedOverrides by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var warningDialogUser by remember { mutableStateOf<AdminManagedUser?>(null) }
    var warningText by remember { mutableStateOf("") }
    var suspensionDialogUser by remember { mutableStateOf<AdminManagedUser?>(null) }
    var suspensionDuration by remember { mutableStateOf("24h") }
    var suspensionReason by remember { mutableStateOf("") }
    var updatingUserUid by remember { mutableStateOf<String?>(null) }

    val onlineUsersCount = remember(allUsers, nowMs) {
        allUsers.count { it.profile.isActivelyOnline(nowMs) }
    }
    val filteredUsers = remember(allUsers, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            allUsers
        } else {
            allUsers.filter {
                it.profile.displayName.lowercase(Locale.ROOT).contains(q) ||
                    it.profile.username.lowercase(Locale.ROOT).contains(q) ||
                    it.profile.uid.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    // 2. Global App Notice & Maintenance Mode
    val globalConfigFlow = remember(context) { observeGlobalAppConfig(context) }
    val remoteGlobalConfig by globalConfigFlow.collectAsStateWithLifecycle(
        initialValue = StudyVerseAdminConfigLocalCache.load(context)
    )
    var noticeEnabled by remember(remoteGlobalConfig.noticeEnabled) {
        mutableStateOf(remoteGlobalConfig.noticeEnabled)
    }
    var noticeTitle by remember(remoteGlobalConfig.noticeTitle) {
        mutableStateOf(remoteGlobalConfig.noticeTitle)
    }
    var noticeMessage by remember(remoteGlobalConfig.noticeMessage) {
        mutableStateOf(remoteGlobalConfig.noticeMessage)
    }
    var maintenanceMode by remember(remoteGlobalConfig.maintenanceMode) {
        mutableStateOf(remoteGlobalConfig.maintenanceMode)
    }
    var maintenanceMessage by remember(remoteGlobalConfig.maintenanceMessage) {
        mutableStateOf(remoteGlobalConfig.maintenanceMessage)
    }
    var isSavingConfig by remember { mutableStateOf(false) }

    // 3. Safety alerts (CSAM / Child Safety manual review), Safety reports & Live Stories
    val safetyAlertsFlow = remember(context) { observeAdminSafetyAlerts(context.applicationContext) }
    val safetyAlerts by safetyAlertsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var safetyAlertFilter by remember { mutableStateOf("pending") }
    var updatingSafetyAlertId by remember { mutableStateOf<String?>(null) }
    var pendingAlertIdForAction by remember { mutableStateOf<String?>(null) }

    val pendingSafetyAlertsCount = remember(safetyAlerts) {
        safetyAlerts.count { it.status == "PENDING_ADMIN_REVIEW" }
    }
    val filteredSafetyAlerts = remember(safetyAlerts, safetyAlertFilter) {
        when (safetyAlertFilter) {
            "pending" -> safetyAlerts.filter { it.status == "PENDING_ADMIN_REVIEW" }
            else -> safetyAlerts
        }
    }

    val reportsFlow = remember(context) { observeAdminSafetyReports(context.applicationContext) }
    val reports by reportsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var reportFilter by remember { mutableStateOf("pending") }
    var safetySubMode by remember { mutableStateOf("reports") }
    var updatingReportId by remember { mutableStateOf<String?>(null) }

    val storiesFlow = remember(db) {
        db.collection("stories")
            .limit(40)
            .snapshots()
            .map { snap ->
                snap.documents.map { doc ->
                    AdminStoryModerationItem(
                        id = doc.id,
                        authorUid = doc.getString("authorUid")
                            ?: doc.getString("uid")
                            ?: "",
                        authorName = doc.getString("authorName")
                            ?: doc.getString("displayName")
                            ?: "Learner",
                        caption = doc.getString("caption")
                            ?: doc.getString("text")
                            ?: "",
                        mediaType = doc.getString("mediaType") ?: "story",
                        createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time
                    )
                }.sortedByDescending { it.createdAtMs ?: 0L }
            }
            .catch { emit(emptyList()) }
    }
    val liveStories by storiesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var removingStoryId by remember { mutableStateOf<String?>(null) }

    val pendingReportsCount = remember(reports) { reports.count { it.status == "pending" } }
    val filteredReports = remember(reports, reportFilter) {
        when (reportFilter) {
            "pending" -> reports.filter { it.status == "pending" }
            "resolved" -> reports.filter { it.status == "resolved" }
            else -> reports
        }
    }

    // 4. Rate-Limited Moderation Appeals
    val appealsFlow = remember(context) { observeAdminModerationAppeals(context.applicationContext) }
    val appeals by appealsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var appealFilter by remember { mutableStateOf("pending") }
    var updatingAppealId by remember { mutableStateOf<String?>(null) }
    val pendingAppealsCount = remember(appeals) { appeals.count { it.status == "pending" } }
    val filteredAppeals = remember(appeals, appealFilter) {
        when (appealFilter) {
            "pending" -> appeals.filter { it.status == "pending" }
            else -> appeals
        }
    }


    if (warningDialogUser != null) {
        val targetUser = warningDialogUser!!
        val linkedAlertId = pendingAlertIdForAction
        AlertDialog(
            onDismissRequest = {
                warningDialogUser = null
                pendingAlertIdForAction = null
            },
            title = { Text("Send Warning to ${targetUser.profile.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Provide warning details or policy violation reason:", fontSize = 13.sp, color = InkMuted)
                    OutlinedTextField(
                        value = warningText,
                        onValueChange = { warningText = it },
                        placeholder = { Text("e.g. Inappropriate content or behavior") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val text = warningText.trim()
                        if (text.isNotBlank()) {
                            val uid = targetUser.profile.uid
                            scope.launch {
                                val res = runCatching {
                                    val warningData = mapOf(
                                        "reason" to text,
                                        "adminEmail" to adminEmail,
                                        "adminUid" to (Firebase.auth.currentUser?.uid.orEmpty()),
                                        "acknowledged" to false,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                    db.collection("users").document(uid).collection("warnings").add(warningData).await()
                                    db.collection("user_directory").document(uid).set(
                                        mapOf(
                                            "warningCount" to FieldValue.increment(1),
                                            "hasActiveWarning" to true,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        ),
                                        SetOptions.merge()
                                    ).await()
                                    db.collection("users").document(uid).set(
                                        mapOf(
                                            "warningCount" to FieldValue.increment(1),
                                            "hasActiveWarning" to true,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        ),
                                        SetOptions.merge()
                                    ).await()
                                    if (!linkedAlertId.isNullOrBlank()) {
                                        updateSafetyAlertStatus(context.applicationContext, linkedAlertId, "WARNED")
                                    }
                                }
                                snackbarHostState.showSnackbar(
                                    if (res.isSuccess) {
                                        "Warning sent to ${targetUser.profile.displayName}."
                                    } else {
                                        "Failed to send warning: ${res.exceptionOrNull()?.localizedMessage ?: "Permission error"}"
                                    }
                                )
                            }
                            warningDialogUser = null
                            pendingAlertIdForAction = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary)
                ) {
                    Text("Send Warning")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        warningDialogUser = null
                        pendingAlertIdForAction = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (suspensionDialogUser != null) {
        val targetUser = suspensionDialogUser!!
        val linkedAlertId = pendingAlertIdForAction
        AlertDialog(
            onDismissRequest = {
                suspensionDialogUser = null
                pendingAlertIdForAction = null
            },
            title = { Text("Suspend ${targetUser.profile.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Select suspension duration:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("24h", "7d", "Permanent").forEach { duration ->
                            val selected = suspensionDuration == duration
                            FilterChip(
                                selected = selected,
                                onClick = { suspensionDuration = duration },
                                label = { Text(duration) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = suspensionReason,
                        onValueChange = { suspensionReason = it },
                        placeholder = { Text("Reason for suspension (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uid = targetUser.profile.uid
                        val reason = suspensionReason.trim()
                        val duration = suspensionDuration
                        val nowTimeMs = System.currentTimeMillis()
                        val suspendedUntilValue: Any = when (duration) {
                            "24h" -> Timestamp(Date(nowTimeMs + 24L * 60L * 60L * 1000L))
                            "7d" -> Timestamp(Date(nowTimeMs + 7L * 24L * 60L * 60L * 1000L))
                            else -> FieldValue.delete()
                        }
                        localSuspendedOverrides = localSuspendedOverrides + (uid to true)
                        scope.launch {
                            val res = runCatching {
                                val payload = mapOf(
                                    "isSuspended" to true,
                                    "suspensionDuration" to duration,
                                    "suspensionReason" to reason,
                                    "suspensionActionId" to "susp_$nowTimeMs",
                                    "suspendedUntil" to suspendedUntilValue,
                                    "suspendedAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                                db.collection("user_directory").document(uid).set(payload, SetOptions.merge()).await()
                                db.collection("users").document(uid).set(payload, SetOptions.merge()).await()
                                if (!linkedAlertId.isNullOrBlank()) {
                                    updateSafetyAlertStatus(context.applicationContext, linkedAlertId, "SUSPENDED")
                                }
                            }
                            snackbarHostState.showSnackbar(
                                if (res.isSuccess) {
                                    "Suspended ${targetUser.profile.displayName} ($duration)."
                                } else {
                                    "Suspension failed: ${res.exceptionOrNull()?.localizedMessage ?: "Permission error"}"
                                }
                            )
                        }
                        suspensionDialogUser = null
                        pendingAlertIdForAction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson)
                ) {
                    Text("Confirm Suspension")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        suspensionDialogUser = null
                        pendingAlertIdForAction = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(enabled = true) { onDismiss() }

        Scaffold(
            containerColor = IvoryBg,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(bottom = 16.dp)
                )
            },
            topBar = {
                Surface(
                    color = SapphireDeep,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = onDismiss,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_dashboard_back_button")
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color.White
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = Color(0xFF93C5FD),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Admin Dashboard",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = adminEmail.ifBlank { "Dual Admin Console" },
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.76f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "DUAL ADMIN",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFA7F3D0),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Compact Live KPI Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminMetricTile(
                                label = "Users",
                                value = "${allUsers.size}",
                                accent = Color(0xFF93C5FD),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_metric_total_users")
                            )
                            AdminMetricTile(
                                label = "Online",
                                value = "$onlineUsersCount",
                                accent = Color(0xFF6EE7B7),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_metric_online_users")
                            )
                            AdminMetricTile(
                                label = "Pending Reports",
                                value = "$pendingReportsCount",
                                accent = if (pendingReportsCount > 0) Color(0xFFFCA5A5) else Color(0xFFCBD5E1),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_metric_pending_reports")
                            )
                        }

                        // Section Tabs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminDashboardTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                val badgeCount = when (tab) {
                                    AdminDashboardTab.SAFETY_ALERTS -> pendingSafetyAlertsCount
                                    AdminDashboardTab.APPEALS -> pendingAppealsCount
                                    else -> 0
                                }
                                Surface(
                                    onClick = { selectedTab = tab },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_tab_${tab.name.lowercase(Locale.ROOT)}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = tab.label,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) SapphireDeep else Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        if (badgeCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(AlertCrimson)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (badgeCount > 99) "99+" else "$badgeCount",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White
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
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxSize()
                        .testTag("admin_dashboard_content"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        AdminDashboardTab.USERS -> {
                            item {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    placeholder = { Text("Search users by name, @handle or UID...") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = SapphirePrimary
                                        )
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = IvoryCard,
                                        unfocusedContainerColor = IvoryCard,
                                        focusedBorderColor = SapphirePrimary,
                                        unfocusedBorderColor = IvoryHairline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_user_search_input")
                                )
                            }

                            if (filteredUsers.isEmpty()) {
                                item {
                                    AdminEmptyStateCard(
                                        title = "No matching users",
                                        subtitle = "Try another name, handle, or check Firestore sync."
                                    )
                                }
                            } else {
                                items(filteredUsers, key = { it.profile.uid }) { user ->
                                    val isOnline = user.profile.isActivelyOnline(nowMs)
                                    val effectiveVerified = localVerifiedOverrides[user.profile.uid] ?: user.isVerified
                                    val effectiveBlocked = localBlockedOverrides[user.profile.uid]
                                        ?: (user.isAdminBlocked || user.profile.uid in blockedUids)
                                    val isSelf = user.profile.uid == Firebase.auth.currentUser?.uid
                                    val isUpdating = updatingUserUid == user.profile.uid

                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = IvoryCard,
                                        border = BorderStroke(1.dp, IvoryHairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_user_card_${user.profile.uid}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.BottomEnd) {
                                                    if (!user.profile.photoUrl.isNullOrBlank()) {
                                                        AsyncImage(
                                                            model = user.profile.photoUrl,
                                                            contentDescription = user.profile.displayName,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(46.dp)
                                                                .clip(CircleShape)
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(46.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    Brush.linearGradient(
                                                                        listOf(SapphirePrimary, SapphireDeep)
                                                                    )
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = user.profile.displayName.take(1)
                                                                    .uppercase(Locale.getDefault())
                                                                    .ifBlank { "S" },
                                                                color = Color.White,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.White)
                                                            .padding(2.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isOnline) EmeraldSuccess else Color(0xFFCBD5E1)
                                                            )
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Text(
                                                            text = user.profile.displayName.ifBlank { "StudyVerse Learner" },
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = InkPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (effectiveVerified) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Verified,
                                                                contentDescription = "Verified user",
                                                                tint = VerifiedCheckBlue,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "@${user.profile.username.ifBlank { "learner" }} • ${if (isOnline) "Online" else "Offline"}",
                                                        fontSize = 12.5.sp,
                                                        color = if (isOnline) EmeraldSuccess else InkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            if (!isSelf) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    FilledTonalButton(
                                                        enabled = !isUpdating,
                                                        onClick = {
                                                            val nextVerified = !effectiveVerified
                                                            updatingUserUid = user.profile.uid
                                                            localVerifiedOverrides = localVerifiedOverrides + (user.profile.uid to nextVerified)
                                                            scope.launch {
                                                                val verifyPayload = mapOf(
                                                                    "isVerified" to nextVerified,
                                                                    "adminVerified" to nextVerified,
                                                                    "updatedAt" to FieldValue.serverTimestamp()
                                                                )
                                                                val res = runCatching {
                                                                    db.collection("user_directory")
                                                                        .document(user.profile.uid)
                                                                        .set(verifyPayload, SetOptions.merge())
                                                                        .await()
                                                                    db.collection("users")
                                                                        .document(user.profile.uid)
                                                                        .set(verifyPayload, SetOptions.merge())
                                                                        .await()
                                                                }
                                                                if (res.isFailure) {
                                                                    runCatching {
                                                                        db.collection("app_config")
                                                                            .document("verified_users")
                                                                            .set(
                                                                                mapOf(user.profile.uid to nextVerified),
                                                                                SetOptions.merge()
                                                                            ).await()
                                                                    }
                                                                }
                                                                updatingUserUid = null
                                                                snackbarHostState.showSnackbar(
                                                                    if (nextVerified) {
                                                                        "${user.profile.displayName} verified."
                                                                    } else {
                                                                        "Verification removed for ${user.profile.displayName}."
                                                                    }
                                                                )
                                                            }
                                                        },
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = if (effectiveVerified) SapphireSoft else Color(0xFFF1F5F9),
                                                            contentColor = if (effectiveVerified) VerifiedCheckBlue else InkPrimary
                                                        ),
                                                        shape = RoundedCornerShape(999.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("admin_verify_user_${user.profile.uid}")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (effectiveVerified) Icons.Filled.Verified else Icons.Rounded.VerifiedUser,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(
                                                            text = if (effectiveVerified) "Unverify" else "Verify",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }

                                                    FilledTonalButton(
                                                        enabled = !isUpdating,
                                                        onClick = {
                                                            val nextBlocked = !effectiveBlocked
                                                            updatingUserUid = user.profile.uid
                                                            localBlockedOverrides = localBlockedOverrides + (user.profile.uid to nextBlocked)
                                                            scope.launch {
                                                                onToggleBlockFallback(user.profile.uid, nextBlocked)
                                                                runCatching {
                                                                    val blockActionId = "block_${System.currentTimeMillis()}"
                                                                    val dirPayload = mapOf(
                                                                        "isAdminBlocked" to nextBlocked,
                                                                        "isBlocked" to nextBlocked,
                                                                        "blockActionId" to if (nextBlocked) blockActionId else FieldValue.delete(),
                                                                        "updatedAt" to FieldValue.serverTimestamp()
                                                                    )
                                                                    val userPayload = mapOf(
                                                                        "isBlocked" to nextBlocked,
                                                                        "status" to if (nextBlocked) "blocked" else "active",
                                                                        "blockReason" to if (nextBlocked) "Blocked by StudyVerse Admin." else FieldValue.delete(),
                                                                        "blockActionId" to if (nextBlocked) blockActionId else FieldValue.delete(),
                                                                        "blockedAt" to if (nextBlocked) FieldValue.serverTimestamp() else FieldValue.delete(),
                                                                        "updatedAt" to FieldValue.serverTimestamp()
                                                                    )
                                                                    db.collection("user_directory")
                                                                        .document(user.profile.uid)
                                                                        .set(dirPayload, SetOptions.merge())
                                                                        .await()
                                                                    db.collection("users")
                                                                        .document(user.profile.uid)
                                                                        .set(userPayload, SetOptions.merge())
                                                                        .await()
                                                                }
                                                                updatingUserUid = null
                                                                snackbarHostState.showSnackbar(
                                                                    if (nextBlocked) {
                                                                        "User Blocked: ${user.profile.displayName}."
                                                                    } else {
                                                                        "User Unblocked: ${user.profile.displayName}."
                                                                    }
                                                                )
                                                            }
                                                        },
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = if (effectiveBlocked) {
                                                                AlertCrimson.copy(alpha = 0.14f)
                                                            } else {
                                                                Color(0xFFF1F5F9)
                                                            },
                                                            contentColor = if (effectiveBlocked) AlertCrimson else InkPrimary
                                                        ),
                                                        shape = RoundedCornerShape(999.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("admin_block_user_${user.profile.uid}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Block,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(
                                                            text = if (effectiveBlocked) "Unblock" else "Block",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    FilledTonalButton(
                                                        enabled = !isUpdating,
                                                        onClick = {
                                                            warningText = ""
                                                            pendingAlertIdForAction = null
                                                            warningDialogUser = user
                                                        },
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = Color(0xFFFEF3C7),
                                                            contentColor = Color(0xFFD97706)
                                                        ),
                                                        shape = RoundedCornerShape(999.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("admin_warn_user_${user.profile.uid}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Flag,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Warn${if (user.warningCount > 0) " (${user.warningCount})" else ""}",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    val effectiveSuspended = localSuspendedOverrides[user.profile.uid] ?: user.isSuspended
                                                    FilledTonalButton(
                                                        enabled = !isUpdating,
                                                        onClick = {
                                                            if (effectiveSuspended) {
                                                                updatingUserUid = user.profile.uid
                                                                localSuspendedOverrides = localSuspendedOverrides + (user.profile.uid to false)
                                                                scope.launch {
                                                                    runCatching {
                                                                        val clearPayload = mapOf(
                                                                            "isSuspended" to false,
                                                                            "suspendedUntil" to FieldValue.delete(),
                                                                            "suspensionReason" to FieldValue.delete(),
                                                                            "suspensionActionId" to FieldValue.delete(),
                                                                            "updatedAt" to FieldValue.serverTimestamp()
                                                                        )
                                                                        db.collection("user_directory").document(user.profile.uid)
                                                                            .set(clearPayload, SetOptions.merge()).await()
                                                                        db.collection("users").document(user.profile.uid)
                                                                            .set(clearPayload, SetOptions.merge()).await()
                                                                    }
                                                                    updatingUserUid = null
                                                                    snackbarHostState.showSnackbar("Unsuspended ${user.profile.displayName}.")
                                                                }
                                                            } else {
                                                                pendingAlertIdForAction = null
                                                                suspensionDialogUser = user
                                                                suspensionDuration = "24h"
                                                                suspensionReason = ""
                                                            }
                                                        },
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = if (effectiveSuspended) AlertCrimson.copy(alpha = 0.14f) else Color(0xFFF1F5F9),
                                                            contentColor = if (effectiveSuspended) AlertCrimson else InkPrimary
                                                        ),
                                                        shape = RoundedCornerShape(999.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("admin_suspend_user_${user.profile.uid}")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (effectiveSuspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = if (effectiveSuspended) "Unsuspend" else "Suspend",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AdminDashboardTab.SAFETY_ALERTS -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = AlertCrimson.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = AlertCrimson,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Manual Child Safety Review Queue",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AlertCrimson
                                            )
                                            Text(
                                                text = "Flagged media/text is blocked before upload/delivery and never stored. Review and take manual action below.",
                                                fontSize = 12.sp,
                                                color = InkPrimary
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = safetyAlertFilter == "pending",
                                        onClick = { safetyAlertFilter = "pending" },
                                        label = { Text("Pending Review ($pendingSafetyAlertsCount)", fontSize = 12.sp) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_safety_alerts_filter_pending")
                                    )
                                    FilterChip(
                                        selected = safetyAlertFilter == "all",
                                        onClick = { safetyAlertFilter = "all" },
                                        label = { Text("All (${safetyAlerts.size})", fontSize = 12.sp) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_safety_alerts_filter_all")
                                    )
                                }
                            }
                            if (filteredSafetyAlerts.isEmpty()) {
                                item {
                                    AdminEmptyStateCard(
                                        title = if (safetyAlertFilter == "pending") {
                                            "No pending safety alerts"
                                        } else {
                                            "No recorded safety alerts"
                                        },
                                        subtitle = "Blocked CSAM / child-safety attempts are logged here for manual review."
                                    )
                                }
                            } else {
                                items(filteredSafetyAlerts, key = { it.id }) { alert ->
                                    val targetManagedUser = remember(alert, allUsers) {
                                        allUsers.firstOrNull { it.profile.uid == alert.offenderUid }
                                            ?: AdminManagedUser(
                                                profile = PublicUserDirectory(
                                                    uid = alert.offenderUid,
                                                    displayName = alert.offenderName.ifBlank { "StudyVerse User" }
                                                )
                                            )
                                    }
                                    AdminSafetyAlertCard(
                                        alert = alert,
                                        isUpdating = updatingSafetyAlertId == alert.id,
                                        onWarnUser = {
                                            warningText = "Child safety policy violation (${alert.incidentType})."
                                            pendingAlertIdForAction = alert.id
                                            warningDialogUser = targetManagedUser
                                        },
                                        onSuspendUser = {
                                            suspensionDuration = "7d"
                                            suspensionReason = "Safety alert review: ${alert.evidenceSummary}"
                                            pendingAlertIdForAction = alert.id
                                            suspensionDialogUser = targetManagedUser
                                        },
                                        onPermanentBlock = {
                                            updatingSafetyAlertId = alert.id
                                            localBlockedOverrides = localBlockedOverrides + (alert.offenderUid to true)
                                            scope.launch {
                                                val res = runCatching {
                                                    val blockActionId = "block_${System.currentTimeMillis()}"
                                                    val dirPayload = mapOf(
                                                        "isAdminBlocked" to true,
                                                        "isBlocked" to true,
                                                        "blockActionId" to blockActionId,
                                                        "updatedAt" to FieldValue.serverTimestamp()
                                                    )
                                                    val userPayload = mapOf(
                                                        "isBlocked" to true,
                                                        "status" to "blocked",
                                                        "blockReason" to "Permanent safety violation block (${alert.incidentType}).",
                                                        "blockActionId" to blockActionId,
                                                        "blockedAt" to FieldValue.serverTimestamp(),
                                                        "updatedAt" to FieldValue.serverTimestamp()
                                                    )
                                                    if (alert.offenderUid.isNotBlank()) {
                                                        db.collection("user_directory")
                                                            .document(alert.offenderUid)
                                                            .set(dirPayload, SetOptions.merge())
                                                            .await()
                                                        db.collection("users")
                                                            .document(alert.offenderUid)
                                                            .set(userPayload, SetOptions.merge())
                                                            .await()
                                                    }
                                                    updateSafetyAlertStatus(
                                                        context = context.applicationContext,
                                                        alertId = alert.id,
                                                        newStatus = "BLOCKED"
                                                    )
                                                }
                                                updatingSafetyAlertId = null
                                                snackbarHostState.showSnackbar(
                                                    if (res.isSuccess) {
                                                        "Permanently blocked ${alert.offenderName.ifBlank { alert.offenderUid }}."
                                                    } else {
                                                        "Failed to block user."
                                                    }
                                                )
                                            }
                                        },
                                        onDismissAlert = {
                                            updatingSafetyAlertId = alert.id
                                            scope.launch {
                                                updateSafetyAlertStatus(
                                                    context = context.applicationContext,
                                                    alertId = alert.id,
                                                    newStatus = "DISMISSED"
                                                )
                                                updatingSafetyAlertId = null
                                                snackbarHostState.showSnackbar("Safety alert dismissed.")
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        AdminDashboardTab.NOTICE -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = IvoryCard,
                                    border = BorderStroke(1.dp, IvoryHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(SapphireSoft),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Campaign,
                                                        contentDescription = null,
                                                        tint = SapphirePrimary
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = "Global App Announcement",
                                                        fontSize = 15.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = InkPrimary
                                                    )
                                                    Text(
                                                        text = "Broadcast a live banner across StudyVerse",
                                                        fontSize = 12.sp,
                                                        color = InkMuted
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = noticeEnabled,
                                                onCheckedChange = { noticeEnabled = it },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = SapphirePrimary
                                                ),
                                                modifier = Modifier.testTag("admin_notice_enabled_switch")
                                            )
                                        }

                                        OutlinedTextField(
                                            value = noticeTitle,
                                            onValueChange = { noticeTitle = it.take(80) },
                                            label = { Text("Banner Title") },
                                            placeholder = { Text("e.g., StudyVerse Live Update") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_notice_title_input")
                                        )

                                        OutlinedTextField(
                                            value = noticeMessage,
                                            onValueChange = { noticeMessage = it.take(280) },
                                            label = { Text("Announcement Message") },
                                            placeholder = { Text("Share scheduled updates, events, or study alerts...") },
                                            minLines = 2,
                                            maxLines = 4,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_notice_message_input")
                                        )
                                    }
                                }
                            }

                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = IvoryCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (maintenanceMode) AmberNotice.copy(alpha = 0.55f) else IvoryHairline
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(AmberNotice.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Build,
                                                        contentDescription = null,
                                                        tint = AmberNotice
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = "Maintenance Mode",
                                                        fontSize = 15.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = InkPrimary
                                                    )
                                                    Text(
                                                        text = "Show maintenance lock banner to non-admin users",
                                                        fontSize = 12.sp,
                                                        color = InkMuted
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = maintenanceMode,
                                                onCheckedChange = { maintenanceMode = it },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = AmberNotice
                                                ),
                                                modifier = Modifier.testTag("admin_maintenance_mode_switch")
                                            )
                                        }

                                        OutlinedTextField(
                                            value = maintenanceMessage,
                                            onValueChange = { maintenanceMessage = it.take(280) },
                                            label = { Text("Maintenance Notice for Users") },
                                            minLines = 2,
                                            maxLines = 3,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_maintenance_message_input")
                                        )
                                    }
                                }
                            }

                            item {
                                Button(
                                    enabled = !isSavingConfig,
                                    onClick = {
                                        isSavingConfig = true
                                        val nextConfig = StudyVerseGlobalAppConfig(
                                            noticeEnabled = noticeEnabled,
                                            noticeTitle = noticeTitle,
                                            noticeMessage = noticeMessage,
                                            maintenanceMode = maintenanceMode,
                                            maintenanceMessage = maintenanceMessage
                                        )
                                        scope.launch {
                                            val result = saveGlobalAppConfig(context, nextConfig, adminEmail)
                                            isSavingConfig = false
                                            snackbarHostState.showSnackbar(
                                                if (result.isSuccess) {
                                                    "Global notice & maintenance settings published."
                                                } else {
                                                    "Saved locally. Cloud sync requires admin rule permission."
                                                }
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SapphirePrimary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("admin_publish_config_button")
                                ) {
                                    if (isSavingConfig) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = "Publish Notice & Maintenance Settings",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        AdminDashboardTab.SAFETY -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = safetySubMode == "reports",
                                        onClick = { safetySubMode = "reports" },
                                        label = { Text("Reports (${reports.size})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SapphireSoft,
                                            selectedLabelColor = SapphirePrimary
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_safety_subtab_reports")
                                    )
                                    FilterChip(
                                        selected = safetySubMode == "stories",
                                        onClick = { safetySubMode = "stories" },
                                        label = { Text("Live Stories (${liveStories.size})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SapphireSoft,
                                            selectedLabelColor = SapphirePrimary
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_safety_subtab_stories")
                                    )
                                }
                            }

                            if (safetySubMode == "reports") {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            "pending" to "Pending ($pendingReportsCount)",
                                            "resolved" to "Resolved (${reports.size - pendingReportsCount})",
                                            "all" to "All (${reports.size})"
                                        ).forEach { (key, label) ->
                                            FilterChip(
                                                selected = reportFilter == key,
                                                onClick = { reportFilter = key },
                                                label = { Text(label, fontSize = 12.sp) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("admin_reports_filter_$key")
                                            )
                                        }
                                    }
                                }

                                if (filteredReports.isEmpty()) {
                                    item {
                                        AdminEmptyStateCard(
                                            title = if (reportFilter == "pending") {
                                                "All clear — no pending reports"
                                            } else {
                                                "No safety reports in this filter"
                                            },
                                            subtitle = "Reported chats and stories appear here in real time."
                                        )
                                    }
                                } else {
                                    items(filteredReports, key = { it.id }) { report ->
                                        AdminDashboardReportCard(
                                            report = report,
                                            isUpdating = updatingReportId == report.id,
                                            onToggleResolve = {
                                                val nextStatus = if (report.status == "resolved") "pending" else "resolved"
                                                updatingReportId = report.id
                                                scope.launch {
                                                    updateSafetyReportStatus(
                                                        context = context.applicationContext,
                                                        reportId = report.id,
                                                        newStatus = nextStatus
                                                    )
                                                    updatingReportId = null
                                                }
                                            },
                                            onRemoveReportEntry = {
                                                updatingReportId = report.id
                                                scope.launch {
                                                    val res = runCatching {
                                                        db.collection("safety_reports")
                                                            .document(report.id)
                                                            .delete()
                                                            .await()
                                                    }
                                                    if (res.isFailure) {
                                                        updateSafetyReportStatus(
                                                            context = context.applicationContext,
                                                            reportId = report.id,
                                                            newStatus = "resolved"
                                                        )
                                                    }
                                                    updatingReportId = null
                                                    snackbarHostState.showSnackbar("Report moderated and cleared.")
                                                }
                                            }
                                        )
                                    }
                                }
                            } else {
                                if (liveStories.isEmpty()) {
                                    item {
                                        AdminEmptyStateCard(
                                            title = "No active stories to moderate",
                                            subtitle = "Posted 24-hour Status stories will appear here for moderation."
                                        )
                                    }
                                } else {
                                    items(liveStories, key = { it.id }) { story ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = IvoryCard,
                                            border = BorderStroke(1.dp, IvoryHairline),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_story_card_${story.id}")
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
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(SapphireSoft),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PhotoLibrary,
                                                        contentDescription = null,
                                                        tint = SapphirePrimary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = story.authorName,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = InkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = story.caption.ifBlank { "${story.mediaType.uppercase(Locale.ROOT)} Story" },
                                                        fontSize = 12.5.sp,
                                                        color = InkMuted,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                FilledTonalButton(
                                                    enabled = removingStoryId != story.id,
                                                    onClick = {
                                                        removingStoryId = story.id
                                                        scope.launch {
                                                            val res = runCatching {
                                                                db.collection("stories")
                                                                    .document(story.id)
                                                                    .delete()
                                                                    .await()
                                                            }
                                                            removingStoryId = null
                                                            snackbarHostState.showSnackbar(
                                                                if (res.isSuccess) {
                                                                    "Story removed."
                                                                } else {
                                                                    "Unable to remove story."
                                                                }
                                                            )
                                                        }
                                                    },
                                                    colors = ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = AlertCrimson.copy(alpha = 0.12f),
                                                        contentColor = AlertCrimson
                                                    ),
                                                    shape = RoundedCornerShape(999.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("admin_remove_story_${story.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Remove", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AdminDashboardTab.APPEALS -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = appealFilter == "pending",
                                        onClick = { appealFilter = "pending" },
                                        label = { Text("Pending ($pendingAppealsCount)", fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SapphireSoft,
                                            selectedLabelColor = SapphirePrimary
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_appeals_filter_pending")
                                    )
                                    FilterChip(
                                        selected = appealFilter == "all",
                                        onClick = { appealFilter = "all" },
                                        label = { Text("All (${appeals.size})", fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SapphireSoft,
                                            selectedLabelColor = SapphirePrimary
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_appeals_filter_all")
                                    )
                                }
                            }

                            if (filteredAppeals.isEmpty()) {
                                item {
                                    AdminEmptyStateCard(
                                        title = if (appealFilter == "pending") {
                                            "No pending appeals"
                                        } else {
                                            "No moderation appeals yet"
                                        },
                                        subtitle = "User appeals for suspensions, blocks, and warnings will appear here."
                                    )
                                }
                            } else {
                                items(filteredAppeals, key = { it.id }) { appeal ->
                                    AdminModerationAppealCard(
                                        appeal = appeal,
                                        isUpdating = updatingAppealId == appeal.id,
                                        onApprove = {
                                            updatingAppealId = appeal.id
                                            scope.launch {
                                                val res = approveModerationAppeal(
                                                    context = context.applicationContext,
                                                    appeal = appeal,
                                                    adminEmail = adminEmail,
                                                    onToggleBlockFallback = onToggleBlockFallback
                                                )
                                                if (res.isSuccess) {
                                                    when (appeal.actionType.lowercase(Locale.ROOT)) {
                                                        "block" -> localBlockedOverrides = localBlockedOverrides + (appeal.uid to false)
                                                        "suspension" -> localSuspendedOverrides = localSuspendedOverrides + (appeal.uid to false)
                                                    }
                                                }
                                                updatingAppealId = null
                                                snackbarHostState.showSnackbar(
                                                    if (res.isSuccess) {
                                                        "Appeal approved & penalty cleared for ${appeal.userName}."
                                                    } else {
                                                        "Failed to approve appeal: ${res.exceptionOrNull()?.localizedMessage ?: "Permission error"}"
                                                    }
                                                )
                                            }
                                        },
                                        onReject = {
                                            updatingAppealId = appeal.id
                                            scope.launch {
                                                val res = rejectModerationAppeal(
                                                    context = context.applicationContext,
                                                    appealId = appeal.id,
                                                    adminEmail = adminEmail
                                                )
                                                updatingAppealId = null
                                                snackbarHostState.showSnackbar(
                                                    if (res.isSuccess) {
                                                        "Appeal rejected. Penalty remains active."
                                                    } else {
                                                        "Failed to reject appeal: ${res.exceptionOrNull()?.localizedMessage ?: "Permission error"}"
                                                    }
                                                )
                                            }
                                        }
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
private fun AdminMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminEmptyStateCard(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, IvoryHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = EmeraldSuccess,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun AdminDashboardReportCard(
    report: SafetyReportDoc,
    isUpdating: Boolean,
    onToggleResolve: () -> Unit,
    onRemoveReportEntry: () -> Unit
) {
    val isResolved = report.status == "resolved"
    val timeText = remember(report.timestamp) {
        val ms = report.timestamp?.toDate()?.time
        if (ms == null) "Just now"
        else SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(ms))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = IvoryCard,
        border = BorderStroke(
            1.dp,
            if (isResolved) IvoryHairline else AlertCrimson.copy(alpha = 0.30f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_report_card_${report.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isResolved) EmeraldSuccess.copy(alpha = 0.14f) else AlertCrimson.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isResolved) Icons.Rounded.CheckCircle else Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = if (isResolved) EmeraldSuccess else AlertCrimson,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = report.reason,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isResolved) EmeraldSuccess else AlertCrimson
                        )
                    }
                }
                Text(
                    text = timeText,
                    fontSize = 11.sp,
                    color = InkMuted
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Reported: ${report.reportedName}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Text(
                    text = "By: ${report.reporterName}",
                    fontSize = 12.5.sp,
                    color = InkMuted
                )
            }

            if (report.details.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = IvoryBg,
                    border = BorderStroke(1.dp, IvoryHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = report.details,
                        fontSize = 13.sp,
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                FilledTonalButton(
                    enabled = !isUpdating,
                    onClick = onRemoveReportEntry,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AlertCrimson.copy(alpha = 0.12f),
                        contentColor = AlertCrimson
                    ),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_report_remove_${report.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    enabled = !isUpdating,
                    onClick = onToggleResolve,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isResolved) Color(0xFFF1F5F9) else EmeraldSuccess.copy(alpha = 0.14f),
                        contentColor = if (isResolved) InkPrimary else EmeraldSuccess
                    ),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_report_resolve_${report.id}")
                ) {
                    Text(
                        text = if (isResolved) "Reopen" else "Mark Resolved",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminSafetyAlertCard(
    alert: SafetyAlertDoc,
    isUpdating: Boolean,
    onWarnUser: () -> Unit,
    onSuspendUser: () -> Unit,
    onPermanentBlock: () -> Unit,
    onDismissAlert: () -> Unit
) {
    val isPending = alert.status == "PENDING_ADMIN_REVIEW"
    val timeText = remember(alert.timestamp) {
        val ms = alert.timestamp?.toDate()?.time
        if (ms == null) "Just now"
        else SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(ms))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = IvoryCard,
        border = BorderStroke(
            1.dp,
            if (isPending) AlertCrimson.copy(alpha = 0.35f) else IvoryHairline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_safety_alert_card_${alert.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isPending) AlertCrimson.copy(alpha = 0.14f) else EmeraldSuccess.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isPending) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isPending) AlertCrimson else EmeraldSuccess,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${alert.incidentType} • ${alert.status}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPending) AlertCrimson else EmeraldSuccess
                        )
                    }
                }
                Text(
                    text = timeText,
                    fontSize = 11.sp,
                    color = InkMuted
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = alert.offenderName.ifBlank { "StudyVerse User" },
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                if (alert.offenderEmail.isNotBlank()) {
                    Text(
                        text = alert.offenderEmail,
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                }
                Text(
                    text = "UID: ${alert.offenderUid} • Context: ${alert.chatOrContextId.ifBlank { "N/A" }}",
                    fontSize = 11.5.sp,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (alert.evidenceSummary.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = IvoryBg,
                    border = BorderStroke(1.dp, IvoryHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = alert.evidenceSummary,
                        fontSize = 12.5.sp,
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    enabled = !isUpdating,
                    onClick = onWarnUser,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFFFEF3C7),
                        contentColor = AmberNotice
                    ),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_alert_warn_${alert.id}")
                ) {
                    Text("Warn User", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    enabled = !isUpdating,
                    onClick = onSuspendUser,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFFE0E7FF),
                        contentColor = SapphirePrimary
                    ),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_alert_suspend_${alert.id}")
                ) {
                    Text("Suspend User", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    enabled = !isUpdating,
                    onClick = onPermanentBlock,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AlertCrimson.copy(alpha = 0.14f),
                        contentColor = AlertCrimson
                    ),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_alert_block_${alert.id}")
                ) {
                    Text("Permanent Block", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    enabled = !isUpdating && isPending,
                    onClick = onDismissAlert,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_alert_dismiss_${alert.id}")
                ) {
                    Text("Dismiss", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AdminModerationAppealCard(
    appeal: ModerationAppealDoc,
    isUpdating: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val normalizedStatus = appeal.status.trim().lowercase(Locale.ROOT)
    val isPending = normalizedStatus == "pending"
    val actionLabel = when (appeal.actionType.trim().lowercase(Locale.ROOT)) {
        "suspension" -> "Suspended"
        "block" -> "Blocked"
        "warning" -> "Warning"
        else -> appeal.actionType.replaceFirstChar { it.uppercase(Locale.ROOT) }
    }
    val actionAccent = when (appeal.actionType.trim().lowercase(Locale.ROOT)) {
        "block" -> AlertCrimson
        "suspension" -> AmberNotice
        else -> SapphirePrimary
    }
    val statusColor = when (normalizedStatus) {
        "approved" -> EmeraldSuccess
        "rejected" -> AlertCrimson
        else -> AmberNotice
    }
    val timeText = remember(appeal.createdAt) {
        val ms = appeal.createdAt?.toDate()?.time
        if (ms == null) "Just now"
        else SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(ms))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = IvoryCard,
        border = BorderStroke(
            1.dp,
            if (isPending) AmberNotice.copy(alpha = 0.35f) else IvoryHairline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_appeal_card_${appeal.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = actionAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = actionLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = actionAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = normalizedStatus.replaceFirstChar { it.uppercase(Locale.ROOT) },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = timeText,
                    fontSize = 11.sp,
                    color = InkMuted
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = appeal.userName.ifBlank { "StudyVerse User" },
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                if (appeal.userEmail.isNotBlank()) {
                    Text(
                        text = appeal.userEmail,
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = IvoryBg,
                border = BorderStroke(1.dp, IvoryHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Original Reason",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkMuted
                    )
                    Text(
                        text = appeal.originalReason.ifBlank { "No original reason recorded." },
                        fontSize = 12.5.sp,
                        color = InkPrimary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SapphireSoft.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, SapphirePrimary.copy(alpha = 0.18f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "User Appeal Message",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SapphirePrimary
                    )
                    Text(
                        text = appeal.appealMessage,
                        fontSize = 13.sp,
                        color = InkPrimary
                    )
                }
            }

            if (isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    FilledTonalButton(
                        enabled = !isUpdating,
                        onClick = onReject,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AlertCrimson.copy(alpha = 0.14f),
                            contentColor = AlertCrimson
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_appeal_reject_${appeal.id}")
                    ) {
                        Text("Reject", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        enabled = !isUpdating,
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSuccess,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_appeal_approve_${appeal.id}")
                    ) {
                        Text("Approve", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
