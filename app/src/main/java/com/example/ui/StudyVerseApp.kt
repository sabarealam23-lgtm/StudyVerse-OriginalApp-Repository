package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.calling.CallLifecycleState
import com.example.calling.CallMediaType
import com.example.calling.StudyVerseActiveCallController
import com.example.core.model.AuthSessionState
import com.example.core.model.ThemePreference
import com.example.core.model.deterministicPairId
import com.example.data.repository.ModerationAppealDoc
import com.example.data.repository.observeUserModerationAppeals
import com.example.data.repository.sanitizeModerationActionId
import com.example.data.repository.submitModerationAppeal
import com.example.di.AppContainer
import com.example.notifications.AppVisibilityTracker
import com.example.notifications.NotificationDeepLink
import com.example.notifications.StoryDeepLinkBus
import com.example.notifications.StudyVerseNotificationService
import com.example.ui.components.EmptyModuleStateCard
import com.example.ui.components.StudyVerseBackdrop
import com.example.ui.navigation.StudyVerseRoutes
import com.example.ui.navigation.TopLevelTab
import com.example.ui.screens.aitutor.AiTutorScreen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.camera.CameraScreen
import com.example.ui.screens.friends.CallArchitectureSheet
import com.example.ui.screens.friends.ConversationScreen
import com.example.ui.screens.friends.FloatingCallPipMiniCard
import com.example.ui.screens.friends.FriendsInboxScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.reels.ReelsScreen
import com.example.ui.screens.study.StudyScreen
import com.example.ui.theme.StudyVerseTheme
import com.example.ui.viewmodel.AiTutorViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.FriendsViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StudyViewModel
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun StudyVerseApp(
    appContainer: AppContainer,
    mainViewModel: MainViewModel,
    themePreference: ThemePreference,
    pendingDeepLink: NotificationDeepLink? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val navController = rememberNavController()
    val homeUiState by mainViewModel.homeUiState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val topLevelRoutes = TopLevelTab.entries.map { it.route }.toSet()
    val showTopLevelNavigation = currentDestination?.route in topLevelRoutes
    val pagerState = rememberPagerState(
        initialPage = TopLevelTab.HOME.ordinal,
        pageCount = { TopLevelTab.entries.size }
    )
    val coroutineScope = rememberCoroutineScope()
    val selectedTab = TopLevelTab.entries[
        (if (pagerState.isScrollInProgress) pagerState.targetPage else pagerState.currentPage)
            .coerceIn(0, TopLevelTab.entries.lastIndex)
    ]
    val settledOrCurrentTab = TopLevelTab.entries[
        pagerState.currentPage.coerceIn(0, TopLevelTab.entries.lastIndex)
    ]
    val selectTopLevelTab: (TopLevelTab) -> Unit = { tab ->
        if (!showTopLevelNavigation) {
            navController.popBackStack(TopLevelTab.HOME.route, inclusive = false)
        }
        coroutineScope.launch {
            pagerState.animateScrollToPage(tab.ordinal)
        }
    }
    val isDarkActive = StudyVerseTheme.extended.isDark
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val activeCallState by StudyVerseActiveCallController.activeCallState.collectAsStateWithLifecycle()
    val isCallActive = activeCallState.lifecycleState == CallLifecycleState.OUTGOING_CALLING ||
        activeCallState.lifecycleState == CallLifecycleState.OUTGOING_RINGING ||
        activeCallState.lifecycleState == CallLifecycleState.INCOMING_RINGING ||
        activeCallState.lifecycleState == CallLifecycleState.CONNECTED

    // Real-time Admin Enforcement Listeners (Block, Suspend, Unacknowledged Warnings)
    val signedInUid = (homeUiState.sessionState as? AuthSessionState.Authenticated)?.uid
    var enforcementState by remember(signedInUid) { mutableStateOf(AccountEnforcementState()) }
    var activeAdminWarning by remember(signedInUid) { mutableStateOf<UnreadAdminWarning?>(null) }
    var isAcknowledgingWarning by remember(signedInUid) { mutableStateOf(false) }
    val userAppealsFlow = remember(context, signedInUid) {
        observeUserModerationAppeals(context.applicationContext, signedInUid)
    }
    val userAppeals by userAppealsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val appealsByActionId = remember(userAppeals) {
        userAppeals.associateBy { it.actionId }
    }
    var pendingAppealTarget by remember(signedInUid) { mutableStateOf<PendingAppealTarget?>(null) }

    DisposableEffect(signedInUid, context) {
        if (signedInUid.isNullOrBlank()) {
            enforcementState = AccountEnforcementState()
            activeAdminWarning = null
            onDispose { }
        } else {
            val db = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            val userRegistration = db.collection("users").document(signedInUid)
                .addSnapshotListener { snap, _ ->
                    if (snap == null || !snap.exists()) return@addSnapshotListener
                    val blocked = (snap.getBoolean("isBlocked") == true) ||
                        (snap.getString("status")?.equals("blocked", ignoreCase = true) == true)
                    val blockReason = snap.getString("blockReason").orEmpty()
                    val blockActionId = sanitizeModerationActionId(
                        snap.getString("blockActionId")
                            ?.takeIf { it.isNotBlank() }
                            ?: snap.getTimestamp("blockedAt")?.toDate()?.time?.let { "block_$it" }
                            ?: "block_active"
                    )
                    val rawSuspended = snap.getBoolean("isSuspended") == true
                    val suspendedUntilMs = snap.getTimestamp("suspendedUntil")?.toDate()?.time
                    val isExpired = rawSuspended && suspendedUntilMs != null &&
                        suspendedUntilMs <= System.currentTimeMillis()
                    if (isExpired) {
                        coroutineScope.launch {
                            runCatching {
                                db.collection("users").document(signedInUid).update(
                                    mapOf(
                                        "isSuspended" to false,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                    }
                    val suspensionActionId = sanitizeModerationActionId(
                        snap.getString("suspensionActionId")
                            ?.takeIf { it.isNotBlank() }
                            ?: snap.getTimestamp("suspendedAt")?.toDate()?.time?.let { "susp_$it" }
                            ?: "susp_active"
                    )
                    enforcementState = AccountEnforcementState(
                        isBlocked = blocked,
                        blockReason = blockReason,
                        blockActionId = blockActionId,
                        isSuspended = rawSuspended && !isExpired,
                        suspensionDuration = snap.getString("suspensionDuration").orEmpty(),
                        suspensionReason = snap.getString("suspensionReason").orEmpty(),
                        suspendedUntilMs = suspendedUntilMs,
                        suspensionActionId = suspensionActionId
                    )
                }
            val warningRegistration = db.collection("users").document(signedInUid)
                .collection("warnings")
                .whereEqualTo("acknowledged", false)
                .addSnapshotListener { snap, _ ->
                    val firstDoc = snap?.documents?.firstOrNull()
                    activeAdminWarning = if (firstDoc != null) {
                        UnreadAdminWarning(
                            id = firstDoc.id,
                            reason = firstDoc.getString("reason")
                                ?.takeIf { it.isNotBlank() }
                                ?: "You have received an official policy warning from StudyVerse Admin.",
                            adminEmail = firstDoc.getString("adminEmail").orEmpty()
                        )
                    } else {
                        null
                    }
                }
            onDispose {
                userRegistration.remove()
                warningRegistration.remove()
            }
        }
    }

    // Independent Full StudyVerse App Lock state (separate from Locked Chats)
    var appLockEnabled by remember { mutableStateOf(StudyVerseAppLockStore.isEnabled(context)) }
    var appLockHasPin by remember { mutableStateOf(StudyVerseAppLockStore.hasPin(context)) }
    var appLockBiometricEnabled by remember { mutableStateOf(StudyVerseAppLockStore.isBiometricEnabled(context)) }
    var appLockTimeoutMs by remember { mutableLongStateOf(StudyVerseAppLockStore.getTimeoutMs(context)) }
    var showAppLockSettingsSheet by remember { mutableStateOf(false) }
    var isAppLockBiometricInFlight by remember { mutableStateOf(false) }
    var isAppLocked by remember {
        mutableStateOf(
            StudyVerseAppLockStore.isEnabled(context) && StudyVerseAppLockStore.hasPin(context)
        )
    }

    val openAppLockSettingsSignal by StudyVerseAppLockStore.openSettingsSignal.collectAsStateWithLifecycle()
    LaunchedEffect(openAppLockSettingsSignal) {
        if (openAppLockSettingsSignal > 0L) {
            appLockEnabled = StudyVerseAppLockStore.isEnabled(context)
            appLockHasPin = StudyVerseAppLockStore.hasPin(context)
            appLockBiometricEnabled = StudyVerseAppLockStore.isBiometricEnabled(context)
            appLockTimeoutMs = StudyVerseAppLockStore.getTimeoutMs(context)
            showAppLockSettingsSheet = true
            StudyVerseAppLockStore.consumeOpenSettingsSignal()
        }
    }

    DisposableEffect(context, isCallActive) {
        val window = context.findActivity()?.window
        if (isCallActive) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val activeConversationId = if (currentDestination?.route == StudyVerseRoutes.CONVERSATION_PATTERN) {
        navBackStackEntry?.arguments?.getString("conversationId")
    } else {
        null
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppForegrounded by remember {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isAppForegrounded = true
                    mainViewModel.setPresence(true)
                    if (!isAppLockBiometricInFlight &&
                        StudyVerseAppLockStore.isEnabled(context) &&
                        StudyVerseAppLockStore.hasPin(context)
                    ) {
                        val lastBg = StudyVerseAppLockStore.getLastBackgroundedMs(context)
                        val timeout = StudyVerseAppLockStore.getTimeoutMs(context)
                        if (lastBg > 0L && (System.currentTimeMillis() - lastBg) >= timeout) {
                            isAppLocked = true
                        }
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    isAppForegrounded = false
                    mainViewModel.setPresence(false)
                    if (!isAppLockBiometricInFlight &&
                        StudyVerseAppLockStore.isEnabled(context) &&
                        StudyVerseAppLockStore.hasPin(context)
                    ) {
                        StudyVerseAppLockStore.recordBackgroundedNow(context)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(homeUiState.sessionState, isAppForegrounded) {
        if (isAppForegrounded && homeUiState.sessionState is AuthSessionState.Authenticated) {
            mainViewModel.setPresence(true)
            while (isActive) {
                delay(60_000L)
                mainViewModel.setPresence(true)
            }
        }
    }

    LaunchedEffect(homeUiState.sessionState) {
        when (homeUiState.sessionState) {
            is AuthSessionState.Authenticated -> {
                StudyVerseNotificationService.startIfSignedIn(context)
                mainViewModel.startLiveAlertsObserver(context, appContainer.friendsChatRepository)
            }

            AuthSessionState.Unauthenticated -> {
                StudyVerseNotificationService.stop(context)
                StudyVerseActiveCallController.endActiveCall()
            }
        }
    }

    LaunchedEffect(activeConversationId) {
        mainViewModel.updateActiveConversationId(activeConversationId)
    }

    LaunchedEffect(isAppLocked) {
        AppVisibilityTracker.isAppLockActive = isAppLocked
    }

    val pendingStoryTarget by StoryDeepLinkBus.pendingTarget.collectAsStateWithLifecycle()
    LaunchedEffect(pendingStoryTarget?.eventId, homeUiState.sessionState) {
        if (pendingStoryTarget == null) return@LaunchedEffect
        if (homeUiState.sessionState !is AuthSessionState.Authenticated) return@LaunchedEffect
        if (!showTopLevelNavigation) {
            navController.popBackStack(TopLevelTab.HOME.route, inclusive = false)
        }
        pagerState.animateScrollToPage(TopLevelTab.REELS.ordinal)
    }

    LaunchedEffect(pendingDeepLink?.eventId, homeUiState.sessionState) {
        val deepLink = pendingDeepLink ?: return@LaunchedEffect
        val session = homeUiState.sessionState as? AuthSessionState.Authenticated ?: return@LaunchedEffect
        val targetConvo = deepLink.conversationId?.takeIf { it.isNotBlank() }
            ?: deepLink.callBackPeerUid?.takeIf { it.isNotBlank() }?.let { peerUid ->
                deterministicPairId(session.uid, peerUid)
            }
        val callBackType = deepLink.callBackMediaType?.let { raw ->
            runCatching { CallMediaType.valueOf(raw) }.getOrNull()
        }
        if (callBackType != null && !targetConvo.isNullOrBlank()) {
            mainViewModel.requestOutgoingCallBack(targetConvo, callBackType)
        }
        if (!targetConvo.isNullOrBlank()) {
            navController.navigate(StudyVerseRoutes.conversation(targetConvo)) {
                launchSingleTop = true
            }
        }
        val callId = deepLink.incomingCallId
        if (deepLink.autoAcceptCall && !callId.isNullOrBlank()) {
            mainViewModel.requestAutoAcceptCall(context, callId)
        }
        if (!deepLink.openStoryStatusId.isNullOrBlank() || !deepLink.openStoryAuthorUid.isNullOrBlank()) {
            StoryDeepLinkBus.requestOpenStory(
                statusId = deepLink.openStoryStatusId.orEmpty(),
                authorUid = deepLink.openStoryAuthorUid.orEmpty(),
                openViewersSheet = deepLink.openStoryViewersSheet
            )
        }
        onConsumeDeepLink()
    }

    val liveAlert = homeUiState.liveAlertBanner
    LaunchedEffect(liveAlert?.id) {
        if (liveAlert != null) {
            val previewText = if (homeUiState.notifyWithChatPreview) {
                liveAlert.message
            } else {
                "Sent you a new message"
            }
            val result = snackbarHostState.showSnackbar(
                message = "${liveAlert.title}: $previewText",
                actionLabel = "Open",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                val targetRoute = if (!liveAlert.conversationId.isNullOrBlank()) {
                    StudyVerseRoutes.conversation(liveAlert.conversationId)
                } else {
                    StudyVerseRoutes.FRIENDS_INBOX
                }
                navController.navigate(targetRoute) {
                    launchSingleTop = true
                }
            }
            mainViewModel.dismissLiveAlert()
        }
    }

    val incomingCall = homeUiState.incomingCall
    if (incomingCall != null) {
        val isVideo = incomingCall.resolveMediaType() == com.example.calling.CallMediaType.VIDEO
        AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            ),
            icon = {
                Icon(
                    imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    if (isVideo) {
                        "Incoming Video Call"
                    } else {
                        "Incoming Audio Call"
                    }
                )
            },
            text = {
                Text("${incomingCall.callerName} is calling you on StudyVerse via WebRTC.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        mainViewModel.acceptIncomingCall(context, incomingCall)
                        navController.navigate(StudyVerseRoutes.conversation(incomingCall.conversationId)) {
                            launchSingleTop = true
                        }
                    },
                    modifier = Modifier.testTag("incoming_call_accept_button")
                ) {
                    Text("Accept")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mainViewModel.declineIncomingCall(context, incomingCall) },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("incoming_call_decline_button")
                ) {
                    Text("Decline")
                }
            }
        )
    }

    val isFullScreenCallOpen = activeCallState.isSheetVisible && !activeCallState.isMinimizedToPip
    val isPagerScrollEnabled = showTopLevelNavigation &&
        !isAppLocked &&
        !showAppLockSettingsSheet &&
        !enforcementState.isBlocked &&
        !enforcementState.isSuspended &&
        activeAdminWarning == null &&
        incomingCall == null &&
        !isFullScreenCallOpen

    BackHandler(
        enabled = isPagerScrollEnabled && pagerState.currentPage != TopLevelTab.HOME.ordinal
    ) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(TopLevelTab.HOME.ordinal)
        }
    }

    StudyVerseBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (showTopLevelNavigation && useNavigationRail) {
                    StudyVerseNavigationRail(
                        selectedTab = selectedTab,
                        onSelectTab = selectTopLevelTab,
                        onOpenAiTutor = {
                            navController.navigate(StudyVerseRoutes.aiTutor())
                        }
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    contentWindowInsets = if (showTopLevelNavigation) {
                        WindowInsets.safeDrawing
                    } else {
                        WindowInsets(0, 0, 0, 0)
                    },
                    bottomBar = {
                        if (showTopLevelNavigation && !useNavigationRail) {
                            StudyVerseBottomBar(
                                selectedTab = selectedTab,
                                onSelectTab = selectTopLevelTab
                            )
                        }
                    },
                    floatingActionButton = {
                        if (showTopLevelNavigation &&
                            !useNavigationRail &&
                            settledOrCurrentTab == TopLevelTab.STUDY
                        ) {
                            FloatingActionButton(
                                onClick = { navController.navigate(StudyVerseRoutes.aiTutor()) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                                modifier = Modifier.testTag("study_fab_ai_tutor")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Open AI Tutor"
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = TopLevelTab.HOME.route
                        ) {
                            composable(TopLevelTab.HOME.route) {
                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 1,
                                    userScrollEnabled = isPagerScrollEnabled,
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    when (TopLevelTab.entries[page]) {
                                        TopLevelTab.HOME -> {
                                            HomeScreen(
                                                uiState = homeUiState,
                                                isDarkTheme = isDarkActive,
                                                onToggleTheme = mainViewModel::setThemePreference,
                                                onOpenAiTutor = { subject ->
                                                    navController.navigate(StudyVerseRoutes.aiTutor(subject = subject))
                                                },
                                                onOpenStudyTab = {
                                                    selectTopLevelTab(TopLevelTab.STUDY)
                                                },
                                                onOpenStudyCategory = { category ->
                                                    mainViewModel.setActiveFocusCategory(category.id)
                                                    selectTopLevelTab(TopLevelTab.STUDY)
                                                },
                                                onOpenFriendsInbox = {
                                                    navController.navigate(StudyVerseRoutes.FRIENDS_INBOX)
                                                },
                                                onOpenAuth = {
                                                    navController.navigate(StudyVerseRoutes.AUTH)
                                                },
                                                onUpdateDailyGoal = mainViewModel::updateDailyGoalMinutes
                                            )
                                        }

                                        TopLevelTab.STUDY -> {
                                            val studyViewModel: StudyViewModel = viewModel(
                                                factory = StudyViewModel.factory(appContainer.studyCatalogRepository)
                                            )
                                            val studyUiState by studyViewModel.uiState.collectAsStateWithLifecycle()
                                            StudyScreen(
                                                uiState = studyUiState,
                                                activeFocusCategoryId = homeUiState.studyGoalConfig.activeFocusCategoryId,
                                                onSearchQueryChange = studyViewModel::onSearchQueryChange,
                                                onGroupSelected = studyViewModel::onGroupSelected,
                                                onCategoryClick = studyViewModel::openCategoryDetail,
                                                onDismissCategoryDetail = studyViewModel::dismissCategoryDetail,
                                                onSetActiveFocus = mainViewModel::setActiveFocusCategory,
                                                onAskAiTutor = { subject ->
                                                    navController.navigate(StudyVerseRoutes.aiTutor(subject = subject))
                                                }
                                            )
                                        }

                                        TopLevelTab.REELS -> {
                                            val session = homeUiState.sessionState as? AuthSessionState.Authenticated
                                            val currentUid = session?.uid
                                            val resolvedName = homeUiState.publicProfile?.displayName?.takeIf { it.isNotBlank() }
                                                ?: session?.displayName?.takeIf { it.isNotBlank() }
                                                ?: "StudyVerse Learner"
                                            val resolvedPhoto = homeUiState.publicProfile?.photoUrl?.takeIf { it.isNotBlank() }
                                                ?: session?.photoUrl

                                            val friendsList: List<com.example.core.model.PublicUserDirectory> = if (session != null) {
                                                val updatesFriendsVm: FriendsViewModel = viewModel(
                                                    key = "updates_friends_${session.uid}",
                                                    factory = FriendsViewModel.factory(
                                                        currentUserId = session.uid,
                                                        userProfileRepository = appContainer.userProfileRepository,
                                                        friendsChatRepository = appContainer.friendsChatRepository
                                                    )
                                                )
                                                val inboxState by updatesFriendsVm.inboxUiState.collectAsStateWithLifecycle()
                                                remember(inboxState.friendships, inboxState.peerProfiles, session.uid) {
                                                    inboxState.friendships.mapNotNull { friendship ->
                                                        val peerUid = if (friendship.userAUid == session.uid) {
                                                            friendship.userBUid
                                                        } else {
                                                            friendship.userAUid
                                                        }
                                                        if (peerUid.isBlank()) {
                                                            null
                                                        } else {
                                                            inboxState.peerProfiles[peerUid]
                                                                ?: com.example.core.model.PublicUserDirectory(
                                                                    uid = peerUid,
                                                                    displayName = "Study Friend"
                                                                )
                                                        }
                                                    }.distinctBy { it.uid }
                                                        .sortedBy { it.displayName.lowercase() }
                                                }
                                            } else {
                                                emptyList()
                                            }

                                            ReelsScreen(
                                                reelsRepository = appContainer.reelsRepository,
                                                currentUserId = currentUid,
                                                currentUserName = resolvedName,
                                                currentUserPhotoUrl = resolvedPhoto,
                                                friends = friendsList,
                                                onOpenAuth = { navController.navigate(StudyVerseRoutes.AUTH) },
                                                onReplyToStatus = { status, replyText ->
                                                    val myUid = currentUid
                                                    if (myUid.isNullOrBlank()) {
                                                        Result.failure(IllegalStateException("Sign in to reply to status."))
                                                    } else {
                                                        val myProfile = homeUiState.publicProfile
                                                            ?: com.example.core.model.PublicUserDirectory(
                                                                uid = myUid,
                                                                displayName = resolvedName,
                                                                photoUrl = resolvedPhoto
                                                            )
                                                        val peerProfile = com.example.core.model.PublicUserDirectory(
                                                            uid = status.authorUid,
                                                            displayName = status.authorName.ifBlank { "StudyVerse Member" },
                                                            photoUrl = status.authorPhotoUrl
                                                        )
                                                        appContainer.friendsChatRepository
                                                            .openOrCreateConversation(myProfile, peerProfile)
                                                            .fold(
                                                                onSuccess = { conversationId ->
                                                                    val quote = when {
                                                                        status.text.isNotBlank() -> status.text.take(80)
                                                                        status.resolvedType() == com.example.core.model.StatusType.VIDEO -> "🎬 Video status"
                                                                        else -> "📷 Photo status"
                                                                    }
                                                                    appContainer.friendsChatRepository.sendMessage(
                                                                        conversationId = conversationId,
                                                                        participantUids = listOf(myUid, status.authorUid).sorted(),
                                                                        text = replyText.trim(),
                                                                        replyPreviewText = "Status: $quote"
                                                                    ).map { Unit }
                                                                },
                                                                onFailure = { Result.failure(it) }
                                                            )
                                                    }
                                                }
                                            )
                                        }

                                        TopLevelTab.CAMERA -> {
                                            val isCameraPageVisible = showTopLevelNavigation && (
                                                pagerState.currentPage == TopLevelTab.CAMERA.ordinal ||
                                                    pagerState.targetPage == TopLevelTab.CAMERA.ordinal ||
                                                    (pagerState.isScrollInProgress &&
                                                        abs(pagerState.currentPage - TopLevelTab.CAMERA.ordinal) <= 1)
                                                )
                                            if (isCameraPageVisible) {
                                                CameraScreen(
                                                    onSendToAiTutor = { uri, modeLabel ->
                                                        navController.navigate(
                                                            StudyVerseRoutes.aiTutor(
                                                                subject = modeLabel,
                                                                imageUri = uri.toString()
                                                            )
                                                        )
                                                    }
                                                )
                                            } else {
                                                Box(modifier = Modifier.fillMaxSize())
                                            }
                                        }

                                        TopLevelTab.PROFILE -> {
                                            val session = homeUiState.sessionState
                                            if (session is AuthSessionState.Authenticated) {
                                                key(session.uid) {
                                                    val friendsViewModel: FriendsViewModel = viewModel(
                                                        key = "profile_${session.uid}",
                                                        factory = FriendsViewModel.factory(
                                                            currentUserId = session.uid,
                                                            userProfileRepository = appContainer.userProfileRepository,
                                                            friendsChatRepository = appContainer.friendsChatRepository
                                                        )
                                                    )
                                                    val inboxUiState by friendsViewModel.inboxUiState.collectAsStateWithLifecycle()
                                                    ProfileScreen(
                                                        uiState = homeUiState,
                                                        themePreference = themePreference,
                                                        onThemePreferenceChange = mainViewModel::setThemePreference,
                                                        onOpenAuth = {
                                                            navController.navigate(StudyVerseRoutes.AUTH)
                                                        },
                                                        onOpenFriendsInbox = {
                                                            navController.navigate(StudyVerseRoutes.FRIENDS_INBOX)
                                                        },
                                                        onOpenAiTutor = {
                                                            navController.navigate(StudyVerseRoutes.aiTutor())
                                                        },
                                                        onUpdateProfileAndPrivacy = mainViewModel::updateProfileAndPrivacy,
                                                        onClearProfileMessage = mainViewModel::clearProfileMessage,
                                                        onSignOut = mainViewModel::signOut,
                                                        blockedUsers = inboxUiState.blockedUsers,
                                                        peerProfiles = inboxUiState.peerProfiles,
                                                        friendsCount = inboxUiState.friendships.size,
                                                        onUnblockUser = friendsViewModel::unblockUser,
                                                        onToggleNotifyWithChatPreview = {
                                                            mainViewModel.toggleNotifyWithChatPreview()
                                                        }
                                                    )
                                                }
                                            } else {
                                                ProfileScreen(
                                                    uiState = homeUiState,
                                                    themePreference = themePreference,
                                                    onThemePreferenceChange = mainViewModel::setThemePreference,
                                                    onOpenAuth = {
                                                        navController.navigate(StudyVerseRoutes.AUTH)
                                                    },
                                                    onOpenFriendsInbox = {
                                                        navController.navigate(StudyVerseRoutes.FRIENDS_INBOX)
                                                    },
                                                    onOpenAiTutor = {
                                                        navController.navigate(StudyVerseRoutes.aiTutor())
                                                    },
                                                    onUpdateProfileAndPrivacy = mainViewModel::updateProfileAndPrivacy,
                                                    onClearProfileMessage = mainViewModel::clearProfileMessage,
                                                    onSignOut = mainViewModel::signOut,
                                                    onToggleNotifyWithChatPreview = {
                                                        mainViewModel.toggleNotifyWithChatPreview()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            composable(
                                route = StudyVerseRoutes.AI_TUTOR_PATTERN,
                                arguments = listOf(
                                    navArgument("subject") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    },
                                    navArgument("imageUri") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { entry ->
                                val currentUid = (homeUiState.sessionState as? AuthSessionState.Authenticated)?.uid
                                key(currentUid ?: "guest") {
                                    val aiTutorViewModel: AiTutorViewModel = viewModel(
                                        key = "ai_tutor_${currentUid ?: "guest"}",
                                        factory = AiTutorViewModel.factory(
                                            repository = appContainer.aiTutorRepository,
                                            currentUserId = currentUid
                                        )
                                    )
                                    val subjectArg = entry.arguments?.getString("subject")
                                        ?.takeIf { it.isNotBlank() }
                                    val imageUriArg = entry.arguments?.getString("imageUri")
                                        ?.takeIf { it.isNotBlank() }
                                        ?.let { runCatching { Uri.parse(it) }.getOrNull() }

                                    LaunchedEffect(subjectArg, imageUriArg) {
                                        aiTutorViewModel.applyInitialContext(subjectArg, imageUriArg)
                                    }

                                    val aiUiState by aiTutorViewModel.uiState.collectAsStateWithLifecycle()
                                    AiTutorScreen(
                                        uiState = aiUiState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onInputTextChange = aiTutorViewModel::onInputTextChange,
                                        onSelectSubject = aiTutorViewModel::selectSubject,
                                        onSuggestedQuestionClick = aiTutorViewModel::useSuggestedQuestion,
                                        onAddImageAttachment = aiTutorViewModel::addImageAttachment,
                                        onAddPdfAttachment = aiTutorViewModel::addPdfAttachment,
                                        onRemoveAttachment = aiTutorViewModel::removeAttachment,
                                        onAppendVoiceTranscript = aiTutorViewModel::appendVoiceTranscript,
                                        onVoiceStatusMessage = aiTutorViewModel::setVoiceStatusMessage,
                                        onSpeakingMessageChange = aiTutorViewModel::setSpeakingMessageId,
                                        onSendQuestion = aiTutorViewModel::sendQuestion,
                                        onRegenerateLast = aiTutorViewModel::regenerateLastRequest,
                                        onNewConversation = aiTutorViewModel::startNewConversation,
                                        onDismissResponseBanner = aiTutorViewModel::dismissResponseBanner,
                                        onSelectSession = aiTutorViewModel::selectSession,
                                        onDeleteSession = aiTutorViewModel::deleteSession
                                    )
                                }
                            }

                            composable(StudyVerseRoutes.FRIENDS_INBOX) {
                                FriendsInboxScreen(
                                    sessionState = homeUiState.sessionState,
                                    userProfileRepository = appContainer.userProfileRepository,
                                    friendsChatRepository = appContainer.friendsChatRepository,
                                    onNavigateBack = { navController.popBackStack() },
                                    onOpenAuth = { navController.navigate(StudyVerseRoutes.AUTH) },
                                    onOpenConversation = { convoId ->
                                        navController.navigate(StudyVerseRoutes.conversation(convoId))
                                    },
                                    onStartCallBack = { convoId, callType ->
                                        mainViewModel.requestOutgoingCallBack(convoId, callType)
                                        navController.navigate(StudyVerseRoutes.conversation(convoId)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    homeUiState = homeUiState,
                                    themePreference = themePreference,
                                    onThemePreferenceChange = mainViewModel::setThemePreference,
                                    onToggleNotifyWithChatPreview = {
                                        mainViewModel.toggleNotifyWithChatPreview()
                                    },
                                    onUpdateProfileAndPrivacy = mainViewModel::updateProfileAndPrivacy,
                                    onClearProfileMessage = mainViewModel::clearProfileMessage,
                                    onSignOut = mainViewModel::signOut
                                )
                            }

                            composable(
                                route = StudyVerseRoutes.CONVERSATION_PATTERN,
                                arguments = listOf(
                                    navArgument("conversationId") {
                                        type = NavType.StringType
                                    }
                                )
                            ) { entry ->
                                val conversationId = entry.arguments?.getString("conversationId").orEmpty()
                                val session = homeUiState.sessionState
                                if (session is AuthSessionState.Authenticated && conversationId.isNotBlank()) {
                                    key(session.uid, conversationId) {
                                        val friendsViewModel: FriendsViewModel = viewModel(
                                            key = "${session.uid}_$conversationId",
                                            factory = FriendsViewModel.factory(
                                                currentUserId = session.uid,
                                                userProfileRepository = appContainer.userProfileRepository,
                                                friendsChatRepository = appContainer.friendsChatRepository
                                            )
                                        )
                                        LaunchedEffect(conversationId) {
                                            friendsViewModel.setActiveConversation(conversationId)
                                        }
                                        val activeConvoState by friendsViewModel.activeConversationState
                                            .collectAsStateWithLifecycle()
                                        val startGlobalOutgoingCall: (Context, CallMediaType) -> Unit = { callCtx, callType ->
                                            val convo = activeConvoState.conversation
                                            val calleeUid = convo?.peerUid(session.uid).orEmpty()
                                            if (convo != null && !activeConvoState.isPeerBlocked && calleeUid.isNotBlank()) {
                                                val calleeName = activeConvoState.peerProfile?.displayName
                                                    ?.takeIf { it.isNotBlank() }
                                                    ?: convo.peerName(session.uid).takeIf { it.isNotBlank() }
                                                    ?: "Study Peer"
                                                val myName = activeConvoState.currentUserProfile?.displayName
                                                    ?.takeIf { it.isNotBlank() }
                                                    ?: homeUiState.publicProfile?.displayName?.takeIf { it.isNotBlank() }
                                                    ?: convo.let {
                                                        if (it.userAUid == session.uid) it.userAName else it.userBName
                                                    }.takeIf { it.isNotBlank() }
                                                    ?: "StudyVerse Learner"
                                                StudyVerseActiveCallController.startOutgoingCall(
                                                    context = callCtx,
                                                    currentUserId = session.uid,
                                                    currentUserName = myName,
                                                    currentUserPhotoUrl = activeConvoState.currentUserProfile?.photoUrl
                                                        ?: homeUiState.publicProfile?.photoUrl,
                                                    conversationId = convo.id,
                                                    calleeUid = calleeUid,
                                                    calleeName = calleeName,
                                                    calleePhotoUrl = activeConvoState.peerProfile?.photoUrl,
                                                    callType = callType
                                                )
                                            }
                                        }
                                        var pendingCallBackPermissionType by remember {
                                            mutableStateOf<CallMediaType?>(null)
                                        }
                                        val callBackPermissionLauncher = rememberLauncherForActivityResult(
                                            contract = ActivityResultContracts.RequestMultiplePermissions()
                                        ) { grants ->
                                            val targetType = pendingCallBackPermissionType
                                            pendingCallBackPermissionType = null
                                            if (targetType != null) {
                                                val micOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
                                                    ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.RECORD_AUDIO
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                val camOk = targetType != CallMediaType.VIDEO ||
                                                    grants[Manifest.permission.CAMERA] == true ||
                                                    ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.CAMERA
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                if (micOk && camOk) {
                                                    startGlobalOutgoingCall(context, targetType)
                                                }
                                            }
                                        }
                                        LaunchedEffect(
                                            homeUiState.pendingOutgoingCall?.eventId,
                                            activeConvoState.conversation?.id
                                        ) {
                                            val outgoing = homeUiState.pendingOutgoingCall ?: return@LaunchedEffect
                                            val convo = activeConvoState.conversation ?: return@LaunchedEffect
                                            if (outgoing.conversationId == convo.id) {
                                                mainViewModel.consumePendingOutgoingCall()
                                                val needed = buildList {
                                                    if (ContextCompat.checkSelfPermission(
                                                            context,
                                                            Manifest.permission.RECORD_AUDIO
                                                        ) != PackageManager.PERMISSION_GRANTED
                                                    ) {
                                                        add(Manifest.permission.RECORD_AUDIO)
                                                    }
                                                    if (outgoing.callType == CallMediaType.VIDEO &&
                                                        ContextCompat.checkSelfPermission(
                                                            context,
                                                            Manifest.permission.CAMERA
                                                        ) != PackageManager.PERMISSION_GRANTED
                                                    ) {
                                                        add(Manifest.permission.CAMERA)
                                                    }
                                                }
                                                if (needed.isEmpty()) {
                                                    startGlobalOutgoingCall(context, outgoing.callType)
                                                } else {
                                                    pendingCallBackPermissionType = outgoing.callType
                                                    callBackPermissionLauncher.launch(needed.toTypedArray())
                                                }
                                            }
                                        }
                                        ConversationScreen(
                                            uiState = activeConvoState,
                                            notifyWithChatPreview = homeUiState.notifyWithChatPreview,
                                            onToggleNotifyWithChatPreview = {
                                                mainViewModel.toggleNotifyWithChatPreview()
                                            },
                                            onNavigateBack = { navController.popBackStack() },
                                            onComposerTextChange = friendsViewModel::onComposerTextChange,
                                            onAppendEmoji = friendsViewModel::appendEmoji,
                                            onSendMessage = friendsViewModel::sendCurrentMessage,
                                            onSendVoiceNote = friendsViewModel::sendVoiceNote,
                                            onSendLocationMessage = friendsViewModel::sendLocationMessage,
                                            onStopLiveLocation = friendsViewModel::stopLiveLocation,
                                            onSelectReplyTarget = friendsViewModel::setReplyTarget,
                                            onStartEditMessage = friendsViewModel::startEditingMessage,
                                            onCancelEditMessage = friendsViewModel::cancelEditingMessage,
                                            onToggleReaction = friendsViewModel::toggleMessageReaction,
                                            onToggleSaveMessage = friendsViewModel::toggleMessageSaved,
                                            onForwardMessage = friendsViewModel::forwardMessage,
                                            onDeleteMessageForMe = friendsViewModel::deleteMessageForMe,
                                            onDeleteMessageForEveryone = friendsViewModel::deleteMessageForEveryone,
                                            onClearChat = friendsViewModel::clearChatForUser,
                                            onToggleMute = friendsViewModel::toggleMuteConversation,
                                            onBlockUser = friendsViewModel::blockUser,
                                            onUnblockUser = friendsViewModel::unblockUser,
                                            onReportUser = friendsViewModel::reportUser,
                                            onValidateMedia = friendsViewModel::validateMediaSelection,
                                            onClearPendingMedia = friendsViewModel::clearPendingMedia,
                                            onDismissBanner = friendsViewModel::dismissMessages,
                                            onClearTyping = friendsViewModel::clearTypingStatus,
                                            onRecordingAudioChange = friendsViewModel::onVoiceRecordingStateChanged,
                                            onStartCall = startGlobalOutgoingCall,
                                            onAnswerIncomingCall = { callCtx, callSession ->
                                                val myName = activeConvoState.currentUserProfile?.displayName
                                                    ?.takeIf { it.isNotBlank() }
                                                    ?: homeUiState.publicProfile?.displayName?.takeIf { it.isNotBlank() }
                                                    ?: "Me"
                                                StudyVerseActiveCallController.answerIncomingCall(
                                                    context = callCtx,
                                                    callSession = callSession,
                                                    currentUserId = session.uid,
                                                    currentUserName = myName,
                                                    currentUserPhotoUrl = activeConvoState.currentUserProfile?.photoUrl
                                                        ?: homeUiState.publicProfile?.photoUrl,
                                                    peerPhotoUrl = activeConvoState.peerProfile?.photoUrl
                                                )
                                            },
                                            pendingAcceptedCall = homeUiState.pendingAcceptedCall,
                                            onConsumePendingAcceptedCall = mainViewModel::consumePendingAcceptedCall,
                                            onToggleCallMute = StudyVerseActiveCallController::toggleMute,
                                            onToggleCallCamera = StudyVerseActiveCallController::toggleCamera,
                                            onToggleCallSpeaker = StudyVerseActiveCallController::toggleSpeaker,
                                            onSwitchCallCamera = StudyVerseActiveCallController::switchCamera,
                                            onEndCall = StudyVerseActiveCallController::endActiveCall,
                                            onDismissCallSheet = StudyVerseActiveCallController::dismissCallSheet,
                                            onSendFriendRequest = friendsViewModel::sendFriendRequest,
                                            onAcceptFriendRequest = { req -> friendsViewModel.acceptFriendRequest(req) }
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        contentAlignment = androidx.compose.ui.Alignment.Center
                                    ) {
                                        EmptyModuleStateCard(
                                            icon = Icons.Rounded.LockOpen,
                                            title = "Sign In Required",
                                            message = "Please sign in with Google to view private conversations.",
                                            actionLabel = "Go to Sign In",
                                            onActionClick = { navController.navigate(StudyVerseRoutes.AUTH) }
                                        )
                                    }
                                }
                            }

                            composable(StudyVerseRoutes.AUTH) {
                                val authViewModel: AuthViewModel = viewModel(
                                    factory = AuthViewModel.factory(appContainer.authRepository)
                                )
                                val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
                                AuthScreen(
                                    uiState = authUiState,
                                    onNavigateBack = { navController.popBackStack() },
                                    onModeSwitch = authViewModel::switchMode,
                                    onFullNameChange = authViewModel::onFullNameChange,
                                    onEmailChange = authViewModel::onEmailChange,
                                    onPasswordChange = authViewModel::onPasswordChange,
                                    onConfirmPasswordChange = authViewModel::onConfirmPasswordChange,
                                    onTogglePasswordVisibility = authViewModel::togglePasswordVisibility,
                                    onSubmitEmailAuth = authViewModel::submitEmailAuth,
                                    onSubmitGoogleSignIn = authViewModel::submitGoogleSignIn,
                                    onSendVerificationEmail = authViewModel::sendEmailVerification,
                                    onRefreshVerificationStatus = authViewModel::refreshVerificationStatus,
                                    onSignOut = authViewModel::signOut
                                )
                            }
                        }
                    }
                }
            }

            if (activeCallState.isSheetVisible) {
                if (activeCallState.isMinimizedToPip) {
                    FloatingCallPipMiniCard(
                        callState = activeCallState,
                        onExpand = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            StudyVerseActiveCallController.expandFromPip()
                        },
                        onToggleMute = StudyVerseActiveCallController::toggleMute,
                        onEndCall = StudyVerseActiveCallController::endActiveCall
                    )
                } else {
                    CallArchitectureSheet(
                        peerName = activeCallState.peerName.ifBlank { "Study Peer" },
                        initialCallType = activeCallState.callType,
                        callState = activeCallState,
                        peerPhotoUrl = activeCallState.peerPhotoUrl,
                        currentUserName = activeCallState.currentUserName,
                        currentUserPhotoUrl = activeCallState.currentUserPhotoUrl,
                        onToggleMute = StudyVerseActiveCallController::toggleMute,
                        onToggleCamera = StudyVerseActiveCallController::toggleCamera,
                        onToggleSpeaker = StudyVerseActiveCallController::toggleSpeaker,
                        onSwitchCamera = StudyVerseActiveCallController::switchCamera,
                        onStartScreenShare = { permissionData ->
                            StudyVerseActiveCallController.startScreenShare(context, permissionData)
                        },
                        onStopScreenShare = StudyVerseActiveCallController::stopScreenShare,
                        onRequestSwitchToVideo = {
                            StudyVerseActiveCallController.requestSwitchToVideoCall(context)
                        },
                        onAcceptVideoSwitch = {
                            StudyVerseActiveCallController.acceptVideoSwitchRequest(context)
                        },
                        onDeclineVideoSwitch = StudyVerseActiveCallController::declineVideoSwitchRequest,
                        onMinimizeToPip = StudyVerseActiveCallController::minimizeToPip,
                        onEndCall = StudyVerseActiveCallController::endActiveCall,
                        onDismiss = StudyVerseActiveCallController::dismissCallSheet
                    )
                }
            }

            if (showAppLockSettingsSheet) {
                StudyVerseAppLockSettingsSheet(
                    isEnabled = appLockEnabled,
                    hasPin = appLockHasPin,
                    biometricEnabled = appLockBiometricEnabled,
                    timeoutMs = appLockTimeoutMs,
                    onStateChanged = { enabled, hasPin, bio, timeout ->
                        appLockEnabled = enabled
                        appLockHasPin = hasPin
                        appLockBiometricEnabled = bio
                        appLockTimeoutMs = timeout
                    },
                    onDismiss = { showAppLockSettingsSheet = false }
                )
            }

            if (isAppLocked) {
                StudyVerseAppLockOverlay(
                    biometricEnabled = appLockBiometricEnabled,
                    onBiometricInFlightChange = { inFlight -> isAppLockBiometricInFlight = inFlight },
                    onUnlocked = {
                        StudyVerseAppLockStore.clearLastBackgrounded(context)
                        isAppLocked = false
                    }
                )
            }

            if (enforcementState.isBlocked) {
                BackHandler(enabled = true) {}
                val blockReasonText = enforcementState.blockReason.ifBlank {
                    "Your account has been permanently blocked by StudyVerse Administration for policy violations."
                }
                val blockAppeal = appealsByActionId[enforcementState.blockActionId]
                AccountEnforcementFullScreenLock(
                    isBlocked = true,
                    title = "Account Blocked",
                    reason = blockReasonText,
                    durationLabel = "Permanent",
                    expiryText = null,
                    existingAppeal = blockAppeal,
                    onSubmitAppealClick = {
                        pendingAppealTarget = PendingAppealTarget(
                            actionId = enforcementState.blockActionId,
                            actionType = "block",
                            actionTitle = "Account Blocked",
                            originalReason = blockReasonText
                        )
                    },
                    onSignOut = { mainViewModel.signOut(context) }
                )
            } else if (enforcementState.isSuspended) {
                BackHandler(enabled = true) {}
                val expiryFormatted = remember(enforcementState.suspendedUntilMs) {
                    enforcementState.suspendedUntilMs?.let { ms ->
                        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(ms))
                    }
                }
                val suspensionReasonText = enforcementState.suspensionReason.ifBlank {
                    "Your account access is temporarily suspended while under moderation review."
                }
                val suspensionAppeal = appealsByActionId[enforcementState.suspensionActionId]
                AccountEnforcementFullScreenLock(
                    isBlocked = false,
                    title = "Account Suspended",
                    reason = suspensionReasonText,
                    durationLabel = enforcementState.suspensionDuration.ifBlank { "Temporary" },
                    expiryText = expiryFormatted,
                    existingAppeal = suspensionAppeal,
                    onSubmitAppealClick = {
                        pendingAppealTarget = PendingAppealTarget(
                            actionId = enforcementState.suspensionActionId,
                            actionType = "suspension",
                            actionTitle = "Account Suspended",
                            originalReason = suspensionReasonText
                        )
                    },
                    onSignOut = { mainViewModel.signOut(context) }
                )
            } else if (activeAdminWarning != null && !signedInUid.isNullOrBlank()) {
                val warning = activeAdminWarning!!
                val warningActionId = remember(warning.id) {
                    sanitizeModerationActionId("warning_${warning.id}")
                }
                val warningAppeal = appealsByActionId[warningActionId]
                AlertDialog(
                    onDismissRequest = {},
                    properties = DialogProperties(
                        dismissOnBackPress = false,
                        dismissOnClickOutside = false
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "Official Warning",
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(32.dp)
                        )
                    },
                    title = {
                        Text(
                            text = "Official Admin Warning",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = warning.reason,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Please adhere to StudyVerse community & child-safety guidelines. Repeated violations may result in suspension or permanent removal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (warningAppeal != null) {
                                AppealStatusBadgePill(
                                    status = warningAppeal.status,
                                    modifier = Modifier.testTag("admin_warning_appeal_status_pill")
                                )
                            }
                        }
                    },
                    dismissButton = if (warningAppeal == null) {
                        {
                            OutlinedButton(
                                enabled = !isAcknowledgingWarning,
                                onClick = {
                                    pendingAppealTarget = PendingAppealTarget(
                                        actionId = warningActionId,
                                        actionType = "warning",
                                        actionTitle = "Official Admin Warning",
                                        originalReason = warning.reason,
                                        warningId = warning.id
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 12.dp,
                                    vertical = 6.dp
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_warning_appeal_button")
                            ) {
                                Text(
                                    text = "Appeal Warning",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else null,
                    confirmButton = {
                        Button(
                            enabled = !isAcknowledgingWarning,
                            onClick = {
                                isAcknowledgingWarning = true
                                coroutineScope.launch {
                                    runCatching {
                                        val db = FirebaseFirestore.getInstance(
                                            context.applicationContext.getString(R.string.firestore_database_id)
                                        )
                                        db.collection("users").document(signedInUid)
                                            .collection("warnings")
                                            .document(warning.id)
                                            .update(
                                                mapOf(
                                                    "acknowledged" to true,
                                                    "acknowledgedAt" to FieldValue.serverTimestamp()
                                                )
                                            ).await()
                                    }
                                    activeAdminWarning = null
                                    isAcknowledgingWarning = false
                                }
                            },
                            modifier = Modifier.testTag("admin_warning_acknowledge_button")
                        ) {
                            Text("Acknowledge")
                        }
                    }
                )
            }

            val appealTarget = pendingAppealTarget
            if (appealTarget != null && !signedInUid.isNullOrBlank()) {
                ModerationAppealComposerSheet(
                    target = appealTarget,
                    onDismiss = { pendingAppealTarget = null },
                    onSuccess = {
                        pendingAppealTarget = null
                    }
                )
            }
        }
    }
}

private data class AccountEnforcementState(
    val isBlocked: Boolean = false,
    val blockReason: String = "",
    val blockActionId: String = "block_active",
    val isSuspended: Boolean = false,
    val suspensionDuration: String = "",
    val suspensionReason: String = "",
    val suspendedUntilMs: Long? = null,
    val suspensionActionId: String = "susp_active"
)

private data class UnreadAdminWarning(
    val id: String,
    val reason: String,
    val adminEmail: String
)

private data class PendingAppealTarget(
    val actionId: String,
    val actionType: String,
    val actionTitle: String,
    val originalReason: String,
    val warningId: String = ""
)

@Composable
private fun AppealStatusBadgePill(
    status: String,
    modifier: Modifier = Modifier
) {
    val normalized = status.trim().lowercase(Locale.ROOT)
    val (label, accentColor) = when (normalized) {
        "rejected" -> "Appeal Rejected" to MaterialTheme.colorScheme.error
        "approved" -> "Appeal Approved" to Color(0xFF059669)
        else -> "Appeal Submitted • Under Review" to Color(0xFFD97706)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModerationAppealComposerSheet(
    target: PendingAppealTarget,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var appealMessage by remember(target.actionId) { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("moderation_appeal_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Appeal ${target.actionTitle}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Penalty reason: ${target.originalReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
            Text(
                text = "You can submit only 1 appeal for this moderation action. Explain your context or request a review below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = appealMessage,
                onValueChange = { next ->
                    appealMessage = next.take(300)
                    if (errorMessage != null) errorMessage = null
                },
                label = { Text("Your Appeal (max 300 chars)") },
                placeholder = { Text("Explain what happened or why this should be reviewed...") },
                minLines = 3,
                maxLines = 5,
                supportingText = {
                    Text("${appealMessage.length}/300")
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("moderation_appeal_input")
            )
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    enabled = !isSubmitting,
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("moderation_appeal_cancel_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = !isSubmitting && appealMessage.trim().isNotEmpty(),
                    onClick = {
                        isSubmitting = true
                        errorMessage = null
                        scope.launch {
                            val result = submitModerationAppeal(
                                context = context.applicationContext,
                                actionId = target.actionId,
                                actionType = target.actionType,
                                originalReason = target.originalReason,
                                appealMessage = appealMessage,
                                warningId = target.warningId
                            )
                            isSubmitting = false
                            if (result.isSuccess) {
                                Toast.makeText(
                                    context,
                                    "Appeal submitted for admin review.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                onSuccess()
                            } else {
                                errorMessage = result.exceptionOrNull()?.localizedMessage
                                    ?: "Unable to submit appeal. Please try again."
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("moderation_appeal_send_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Send Appeal", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun AccountEnforcementFullScreenLock(
    isBlocked: Boolean,
    title: String,
    reason: String,
    durationLabel: String,
    expiryText: String?,
    existingAppeal: ModerationAppealDoc?,
    onSubmitAppealClick: () -> Unit,
    onSignOut: () -> Unit
) {
    val accent = if (isBlocked) MaterialTheme.colorScheme.error else Color(0xFFD97706)
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(99f)
            .testTag(if (isBlocked) "account_blocked_lock_screen" else "account_suspended_lock_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                tonalElevation = 4.dp,
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isBlocked) Icons.Rounded.Block else Icons.Rounded.Timer,
                            contentDescription = title,
                            tint = accent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (expiryText != null) {
                                "Duration: $durationLabel • Until $expiryText"
                            } else {
                                "Duration: $durationLabel"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Text(
                        text = reason,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (existingAppeal == null) {
                        OutlinedButton(
                            onClick = onSubmitAppealClick,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = accent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_enforcement_submit_appeal_button")
                        ) {
                            Text("Submit Appeal", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        AppealStatusBadgePill(
                            status = existingAppeal.status,
                            modifier = Modifier.testTag("account_enforcement_appeal_status_pill")
                        )
                    }
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("account_enforcement_sign_out_button")
                    ) {
                        Text("Sign Out", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyVerseBottomBar(
    selectedTab: TopLevelTab,
    onSelectTab: (TopLevelTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, StudyVerseTheme.extended.cardBorder),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            TopLevelTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag(tab.testTag),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
private fun StudyVerseNavigationRail(
    selectedTab: TopLevelTab,
    onSelectTab: (TopLevelTab) -> Unit,
    onOpenAiTutor: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, StudyVerseTheme.extended.cardBorder),
        modifier = Modifier.fillMaxHeight()
    ) {
        NavigationRail(
            containerColor = Color.Transparent,
            modifier = Modifier.statusBarsPadding(),
            header = {
                FloatingActionButton(
                    onClick = onOpenAiTutor,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Open AI Tutor"
                    )
                }
            }
        ) {
            Spacer(modifier = Modifier.width(4.dp))
            TopLevelTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label
                        )
                    },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag(tab.testTag),
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private tailrec fun Context.findFragmentActivityForAppLock(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivityForAppLock()
    else -> null
}

internal object StudyVerseAppLockStore {
    private const val PREFS_NAME = "studyverse_full_app_lock_prefs"
    private const val KEY_ENABLED = "app_lock_enabled"
    private const val KEY_PIN_HASH = "app_lock_pin_hash"
    private const val KEY_BIOMETRIC = "app_lock_biometric"
    private const val KEY_TIMEOUT_MS = "app_lock_timeout_ms"
    private const val KEY_LAST_BG_MS = "app_lock_last_bg_ms"
    private const val PIN_SALT = "StudyVerse::FullAppLock::v1::"

    const val TIMEOUT_IMMEDIATELY_MS = 0L
    const val TIMEOUT_1_MIN_MS = 60_000L
    const val TIMEOUT_5_MIN_MS = 300_000L

    private val _openSettingsSignal = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val openSettingsSignal: kotlinx.coroutines.flow.StateFlow<Long> = _openSettingsSignal

    fun requestOpenSettings() {
        _openSettingsSignal.value = System.currentTimeMillis()
    }

    fun consumeOpenSettingsSignal() {
        _openSettingsSignal.value = 0L
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun hasPin(context: Context): Boolean = !prefs(context).getString(KEY_PIN_HASH, null).isNullOrBlank()

    fun savePin(context: Context, pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        prefs(context).edit().putString(KEY_PIN_HASH, hashPin(pin)).apply()
        return true
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        val stored = prefs(context).getString(KEY_PIN_HASH, null) ?: return false
        return stored == hashPin(pin)
    }

    fun isBiometricEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_BIOMETRIC, false)

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BIOMETRIC, enabled).apply()
    }

    fun getTimeoutMs(context: Context): Long =
        prefs(context).getLong(KEY_TIMEOUT_MS, TIMEOUT_IMMEDIATELY_MS)

    fun setTimeoutMs(context: Context, timeoutMs: Long) {
        prefs(context).edit().putLong(KEY_TIMEOUT_MS, timeoutMs).apply()
    }

    fun recordBackgroundedNow(context: Context) {
        prefs(context).edit().putLong(KEY_LAST_BG_MS, System.currentTimeMillis()).apply()
    }

    fun getLastBackgroundedMs(context: Context): Long = prefs(context).getLong(KEY_LAST_BG_MS, 0L)

    fun clearLastBackgrounded(context: Context) {
        prefs(context).edit().putLong(KEY_LAST_BG_MS, 0L).apply()
    }

    fun clearAll(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, false)
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_BIOMETRIC, false)
            .putLong(KEY_LAST_BG_MS, 0L)
            .apply()
    }

    fun timeoutLabel(timeoutMs: Long): String = when (timeoutMs) {
        TIMEOUT_1_MIN_MS -> "After 1 minute"
        TIMEOUT_5_MIN_MS -> "After 5 minutes"
        else -> "Immediately"
    }

    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticateWithBiometric(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onUsePin: () -> Unit,
        onFinished: () -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onFinished()
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onFinished()
                    when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_NO_BIOMETRICS,
                        BiometricPrompt.ERROR_HW_NOT_PRESENT,
                        BiometricPrompt.ERROR_HW_UNAVAILABLE -> onUsePin()
                        else -> Unit
                    }
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock StudyVerse")
            .setSubtitle("Use your fingerprint to unlock StudyVerse")
            .setNegativeButtonText("Use 4-Digit PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(promptInfo)
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((PIN_SALT + pin).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyVerseAppLockSettingsSheet(
    isEnabled: Boolean,
    hasPin: Boolean,
    biometricEnabled: Boolean,
    timeoutMs: Long,
    onStateChanged: (enabled: Boolean, hasPin: Boolean, biometric: Boolean, timeoutMs: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val biometricHardwareReady = remember(context) { StudyVerseAppLockStore.isBiometricAvailable(context) }

    var localEnabled by remember(isEnabled) { mutableStateOf(isEnabled) }
    var localHasPin by remember(hasPin) { mutableStateOf(hasPin) }
    var localBiometric by remember(biometricEnabled) { mutableStateOf(biometricEnabled) }
    var localTimeout by remember(timeoutMs) { mutableLongStateOf(timeoutMs) }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var pinDialogTitle by remember { mutableStateOf("Set 4-Digit App Lock PIN") }
    var enableAfterPinSave by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    fun syncState() {
        onStateChanged(localEnabled, localHasPin, localBiometric, localTimeout)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "StudyVerse App Lock",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Independent of Locked Chats • Locks app on launch & resume",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Require App Lock",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (localEnabled && localHasPin) {
                                "StudyVerse locks automatically when you leave"
                            } else {
                                "Set a 4-digit PIN to lock the whole app"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = localEnabled && localHasPin,
                        onCheckedChange = { checked ->
                            if (checked) {
                                if (localHasPin) {
                                    StudyVerseAppLockStore.setEnabled(context, true)
                                    localEnabled = true
                                    syncState()
                                    Toast.makeText(context, "StudyVerse App Lock enabled", Toast.LENGTH_SHORT).show()
                                } else {
                                    pinDialogTitle = "Set 4-Digit App Lock PIN"
                                    enableAfterPinSave = true
                                    pinInput = ""
                                    confirmPinInput = ""
                                    pinError = null
                                    showPinSetupDialog = true
                                }
                            } else {
                                StudyVerseAppLockStore.setEnabled(context, false)
                                localEnabled = false
                                syncState()
                                Toast.makeText(context, "StudyVerse App Lock turned off", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("app_lock_master_toggle")
                    )
                }
            }

            // Fingerprint / Biometric Toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Fingerprint / Biometric Unlock",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (biometricHardwareReady) {
                                    "Unlock with fingerprint alongside your 4-digit PIN"
                                } else {
                                    "No device biometric enrolled on this phone"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = localBiometric && biometricHardwareReady,
                        enabled = biometricHardwareReady && localHasPin,
                        onCheckedChange = { checked ->
                            StudyVerseAppLockStore.setBiometricEnabled(context, checked)
                            localBiometric = checked
                            syncState()
                        },
                        modifier = Modifier.testTag("app_lock_biometric_toggle")
                    )
                }
            }

            // Auto-Lock Timeout selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Automatically Lock",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                val timeoutOptions = listOf(
                    Triple(StudyVerseAppLockStore.TIMEOUT_IMMEDIATELY_MS, "Immediately", "app_lock_timeout_immediate"),
                    Triple(StudyVerseAppLockStore.TIMEOUT_1_MIN_MS, "After 1 minute", "app_lock_timeout_1m"),
                    Triple(StudyVerseAppLockStore.TIMEOUT_5_MIN_MS, "After 5 minutes", "app_lock_timeout_5m")
                )
                timeoutOptions.forEach { (ms, label, tag) ->
                    val selected = localTimeout == ms
                    Surface(
                        onClick = {
                            StudyVerseAppLockStore.setTimeoutMs(context, ms)
                            localTimeout = ms
                            syncState()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag(tag)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    StudyVerseAppLockStore.setTimeoutMs(context, ms)
                                    localTimeout = ms
                                    syncState()
                                }
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        pinDialogTitle = if (localHasPin) "Change 4-Digit App Lock PIN" else "Set 4-Digit App Lock PIN"
                        enableAfterPinSave = !localHasPin
                        pinInput = ""
                        confirmPinInput = ""
                        pinError = null
                        showPinSetupDialog = true
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("app_lock_change_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pin,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (localHasPin) "Change PIN" else "Set PIN")
                }

                if (localHasPin) {
                    OutlinedButton(
                        onClick = {
                            StudyVerseAppLockStore.clearAll(context)
                            localEnabled = false
                            localHasPin = false
                            localBiometric = false
                            syncState()
                            Toast.makeText(context, "App Lock PIN removed", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("app_lock_remove_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove Lock")
                    }
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showPinSetupDialog) {
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text(pinDialogTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter a 4-digit PIN specifically for StudyVerse App Lock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            pinInput = raw.filter { it.isDigit() }.take(4)
                            pinError = null
                        },
                        label = { Text("4-Digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_lock_pin_input")
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { raw ->
                            confirmPinInput = raw.filter { it.isDigit() }.take(4)
                            pinError = null
                        },
                        label = { Text("Confirm 4-Digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_lock_pin_confirm_input")
                    )
                    if (pinError != null) {
                        Text(
                            text = pinError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pinInput.length != 4 -> pinError = "Please enter exactly 4 digits."
                            pinInput != confirmPinInput -> pinError = "PINs do not match."
                            else -> {
                                StudyVerseAppLockStore.savePin(context, pinInput)
                                localHasPin = true
                                if (enableAfterPinSave) {
                                    StudyVerseAppLockStore.setEnabled(context, true)
                                    localEnabled = true
                                }
                                syncState()
                                showPinSetupDialog = false
                                Toast.makeText(context, "App Lock PIN saved", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("app_lock_save_pin_button")
                ) {
                    Text("Save PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StudyVerseAppLockOverlay(
    biometricEnabled: Boolean,
    onBiometricInFlightChange: (Boolean) -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val canUseBiometric = remember(context, biometricEnabled) {
        biometricEnabled && StudyVerseAppLockStore.isBiometricAvailable(context)
    }
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerBiometricUnlock() {
        val activity = context.findFragmentActivityForAppLock() ?: return
        onBiometricInFlightChange(true)
        StudyVerseAppLockStore.authenticateWithBiometric(
            activity = activity,
            onSuccess = onUnlocked,
            onUsePin = { /* Stay on PIN keypad */ },
            onFinished = { onBiometricInFlightChange(false) }
        )
    }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) {
            delay(200L)
            triggerBiometricUnlock()
        }
    }

    BackHandler(enabled = true) {
        // Prevent Back button from bypassing full StudyVerse App Lock
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(120f)
            .pointerInput(Unit) {}
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0B1020),
                        Color(0xFF141E36),
                        Color(0xFF0A0E1B)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("studyverse_app_lock_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF38BDF8).copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.45f)),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "StudyVerse Locked",
                        tint = Color(0xFF7DD3FC),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "StudyVerse Locked",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "Enter your 4-digit App Lock PIN",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.74f),
                    textAlign = TextAlign.Center
                )
            }

            // 4 PIN dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) Color(0xFF38BDF8) else Color.Transparent)
                            .border(
                                width = 2.dp,
                                color = if (errorMessage != null) {
                                    Color(0xFFF87171)
                                } else if (filled) {
                                    Color(0xFF38BDF8)
                                } else {
                                    Color.White.copy(alpha = 0.45f)
                                },
                                shape = CircleShape
                            )
                    )
                }
            }

            Text(
                text = errorMessage ?: " ",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFF87171),
                textAlign = TextAlign.Center
            )

            // Numeric PIN keypad
            val keypadRows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                keypadRows.forEach { rowDigits ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowDigits.forEach { digit ->
                            AppLockDigitKey(
                                digit = digit,
                                onClick = {
                                    if (enteredPin.length < 4) {
                                        errorMessage = null
                                        val next = enteredPin + digit
                                        enteredPin = next
                                        if (next.length == 4) {
                                            if (StudyVerseAppLockStore.verifyPin(context, next)) {
                                                onUnlocked()
                                            } else {
                                                errorMessage = "Incorrect PIN. Try again."
                                                enteredPin = ""
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Bottom row: Fingerprint (if enabled), 0, Backspace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canUseBiometric) {
                        Surface(
                            onClick = { triggerBiometricUnlock() },
                            shape = CircleShape,
                            color = Color(0xFF38BDF8).copy(alpha = 0.2f),
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("app_lock_biometric_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = "Unlock with fingerprint",
                                    tint = Color(0xFF7DD3FC),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(68.dp))
                    }

                    AppLockDigitKey(
                        digit = "0",
                        onClick = {
                            if (enteredPin.length < 4) {
                                errorMessage = null
                                val next = enteredPin + "0"
                                enteredPin = next
                                if (next.length == 4) {
                                    if (StudyVerseAppLockStore.verifyPin(context, next)) {
                                        onUnlocked()
                                    } else {
                                        errorMessage = "Incorrect PIN. Try again."
                                        enteredPin = ""
                                    }
                                }
                            }
                        }
                    )

                    Surface(
                        onClick = {
                            if (enteredPin.isNotEmpty()) {
                                enteredPin = enteredPin.dropLast(1)
                                errorMessage = null
                            }
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("app_lock_backspace_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Delete digit",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockDigitKey(
    digit: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier
            .size(68.dp)
            .testTag("app_lock_key_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}
