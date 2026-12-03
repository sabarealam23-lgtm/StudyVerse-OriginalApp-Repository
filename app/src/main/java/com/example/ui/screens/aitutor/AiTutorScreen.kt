package com.example.ui.screens.aitutor

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.model.AiChatMessage
import com.example.core.model.AiConversationSummary
import com.example.core.model.AiMessageRole
import com.example.core.model.AiResponseState
import com.example.core.model.ServiceStatus
import com.example.core.model.SuggestedQuestion
import com.example.data.repository.AiResponseStyle
import com.example.data.repository.AiTutorModelOption
import com.example.data.repository.AiTutorPreferencesStore
import com.example.ui.components.ServiceStatusNoticeCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudyVerseCard
import com.example.ui.theme.StudyVerseTheme
import com.example.ui.viewmodel.AiTutorUiState
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private data class GeminiQuickActionChip(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val prefillPrompt: String
)

private val GEMINI_HOME_QUICK_ACTIONS = listOf(
    GeminiQuickActionChip(
        id = "explain_topic",
        label = "Explain Topic",
        icon = Icons.Rounded.Lightbulb,
        prefillPrompt = "Explain this topic simply with key points: "
    ),
    GeminiQuickActionChip(
        id = "solve_step_by_step",
        label = "Solve Step-by-Step",
        icon = Icons.Rounded.Calculate,
        prefillPrompt = "Solve this problem step-by-step: "
    ),
    GeminiQuickActionChip(
        id = "quiz_me",
        label = "Quiz Me",
        icon = Icons.Rounded.Quiz,
        prefillPrompt = "Quiz me with 5 exam questions on: "
    ),
    GeminiQuickActionChip(
        id = "summarize_notes",
        label = "Summarize Notes",
        icon = Icons.Rounded.Description,
        prefillPrompt = "Summarize these notes into crisp exam points: "
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiTutorScreen(
    uiState: AiTutorUiState,
    onNavigateBack: () -> Unit,
    onInputTextChange: (String) -> Unit,
    onSelectSubject: (String?) -> Unit,
    @Suppress("UNUSED_PARAMETER") onSuggestedQuestionClick: (SuggestedQuestion) -> Unit,
    onAddImageAttachment: (Uri, String, Boolean) -> Unit,
    onAddPdfAttachment: (Uri, String) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onAppendVoiceTranscript: (String) -> Unit,
    onVoiceStatusMessage: (String?) -> Unit,
    onSpeakingMessageChange: (String?) -> Unit,
    onSendQuestion: () -> Unit,
    onRegenerateLast: () -> Unit,
    onNewConversation: () -> Unit,
    onDismissResponseBanner: () -> Unit,
    onSelectSession: (String) -> Unit = {},
    onDeleteSession: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    LaunchedEffect(context) {
        AiTutorPreferencesStore.ensureInitialized(context)
    }

    val selectedModel by AiTutorPreferencesStore.selectedModel.collectAsStateWithLifecycle()
    val responseStyle by AiTutorPreferencesStore.responseStyle.collectAsStateWithLifecycle()
    val activeTryingModelLabel by AiTutorPreferencesStore.activeTryingModelLabel.collectAsStateWithLifecycle()

    var showHeaderModelMenu by remember { mutableStateOf(false) }
    var showDrawerModelPickerDialog by remember { mutableStateOf(false) }
    var sessionPendingDelete by remember { mutableStateOf<AiConversationSummary?>(null) }
    var permissionRationale by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        instance
    }

    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                onSpeakingMessageChange(null)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onSpeakingMessageChange(null)
            }
        })
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    LaunchedEffect(uiState.voiceStatusMessage) {
        uiState.voiceStatusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onVoiceStatusMessage(null)
        }
    }

    // Photo Picker (Zero-permission per Play Policy)
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val name = resolveDisplayName(context, uri) ?: "Gallery image"
            onAddImageAttachment(uri, name, false)
        }
    }

    // PDF Picker via Storage Access Framework
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val name = resolveDisplayName(context, uri) ?: "Study document.pdf"
            onAddPdfAttachment(uri, name)
        }
    }

    // Camera capture via FileProvider
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onAddImageAttachment(uri, "Camera capture", true)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempCaptureUri(context)
            pendingCameraUri = uri
            cameraCaptureLauncher.launch(uri)
        } else {
            permissionRationale = context.getString(R.string.camera_permission_rationale)
        }
    }

    // Voice Speech-to-Text Launcher
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull()
            if (!transcript.isNullOrBlank()) {
                onAppendVoiceTranscript(transcript)
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSpeechRecognizer(context, speechLauncher, onVoiceStatusMessage)
        } else {
            permissionRationale = context.getString(R.string.audio_permission_rationale)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = modifier.fillMaxSize(),
        drawerContent = {
            GeminiTutorNavigationDrawerSheet(
                uiState = uiState,
                selectedModel = selectedModel,
                responseStyle = responseStyle,
                onNewChat = {
                    onNewConversation()
                    scope.launch { drawerState.close() }
                },
                onSelectSession = { sessionId ->
                    onSelectSession(sessionId)
                    scope.launch { drawerState.close() }
                },
                onRequestDeleteSession = { session ->
                    sessionPendingDelete = session
                },
                onOpenModelPicker = {
                    showDrawerModelPickerDialog = true
                },
                onSelectResponseStyle = { style ->
                    AiTutorPreferencesStore.selectResponseStyle(context, style)
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                GeminiTutorTopBar(
                    selectedModel = selectedModel,
                    showModelMenu = showHeaderModelMenu,
                    onShowModelMenuChange = { showHeaderModelMenu = it },
                    onSelectModel = { model ->
                        AiTutorPreferencesStore.selectModel(context, model)
                        showHeaderModelMenu = false
                    },
                    onNavigateBack = onNavigateBack,
                    onOpenDrawer = {
                        scope.launch { drawerState.open() }
                    },
                    onNewConversation = onNewConversation
                )
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                    contentAlignment = Alignment.Center
                ) {
                    AiTutorComposer(
                        modifier = Modifier.widthIn(max = 820.dp),
                        inputText = uiState.inputText,
                        selectedSubject = uiState.selectedSubject,
                        pendingAttachments = uiState.pendingAttachments,
                        isLoading = uiState.responseState is AiResponseState.Loading,
                        onInputChange = onInputTextChange,
                        onClearSubject = { onSelectSubject(null) },
                        onRemoveAttachment = onRemoveAttachment,
                        onCameraClick = {
                            val hasCamera = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCamera) {
                                val uri = createTempCaptureUri(context)
                                pendingCameraUri = uri
                                cameraCaptureLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        onGalleryClick = {
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPdfClick = {
                            pdfPickerLauncher.launch(arrayOf("application/pdf"))
                        },
                        onVoiceClick = {
                            val hasAudio = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasAudio) {
                                launchSpeechRecognizer(context, speechLauncher, onVoiceStatusMessage)
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSendClick = onSendQuestion
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxSize()
                ) {
                    if (permissionRationale != null) {
                        PermissionWarningBanner(
                            message = permissionRationale.orEmpty(),
                            onOpenSettings = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            },
                            onDismiss = { permissionRationale = null }
                        )
                    }

                    if (uiState.responseState is AiResponseState.Error) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = uiState.responseState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDismissResponseBanner) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }

                    when {
                        uiState.isLoadingSessionMessages && uiState.messages.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("ai_tutor_restoring_history"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.6.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Restoring chat history...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        uiState.messages.isEmpty() -> {
                            GeminiHomeCanvas(
                                isServiceConnected = uiState.serviceStatus is ServiceStatus.Connected,
                                onQuickActionClick = { chip ->
                                    onInputTextChange(chip.prefillPrompt)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("ai_tutor_home_canvas")
                            )
                        }

                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("ai_tutor_message_list"),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(uiState.messages, key = { it.id }) { message ->
                                    val isSpeaking = uiState.speakingMessageId == message.id
                                    val (cleanText, answeredModelLabel) = remember(message.text, message.role) {
                                        if (message.role == AiMessageRole.ASSISTANT) {
                                            AiTutorPreferencesStore.parseModelBadge(message.text)
                                        } else {
                                            message.text to null
                                        }
                                    }
                                    GeminiChatMessageRow(
                                        message = message,
                                        displayText = cleanText,
                                        answeredModelLabel = answeredModelLabel,
                                        isSpeaking = isSpeaking,
                                        onReadAloudToggle = {
                                            if (!ttsReady) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Text-to-Speech engine is initializing or unavailable.")
                                                }
                                            } else if (isSpeaking) {
                                                tts.stop()
                                                onSpeakingMessageChange(null)
                                            } else {
                                                onSpeakingMessageChange(message.id)
                                                tts.speak(
                                                    cleanText,
                                                    TextToSpeech.QUEUE_FLUSH,
                                                    null,
                                                    message.id
                                                )
                                            }
                                        },
                                        onCopy = {
                                            clipboardManager.setText(AnnotatedString(cleanText))
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Copied to clipboard")
                                            }
                                        },
                                        onRegenerate = onRegenerateLast
                                    )
                                }
                                if (uiState.responseState is AiResponseState.Loading) {
                                    item {
                                        GeminiThinkingIndicatorCard(
                                            tryingModelLabel = activeTryingModelLabel,
                                            isConnected = uiState.serviceStatus is ServiceStatus.Connected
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

    if (showDrawerModelPickerDialog) {
        AlertDialog(
            onDismissRequest = { showDrawerModelPickerDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("Select Gemini Model")
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(AiTutorPreferencesStore.ALL_SELECTABLE_MODELS, key = { it.id }) { option ->
                        val isSelected = option.id == selectedModel.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    AiTutorPreferencesStore.selectModel(context, option)
                                    showDrawerModelPickerDialog = false
                                }
                                .testTag("ai_drawer_model_option_${option.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                } else {
                                    StudyVerseTheme.extended.cardBorder
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = option.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        ModelTierBadge(tierTag = option.tierTag)
                                    }
                                    Text(
                                        text = if (option.isAuto) option.subtitle else option.id,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDrawerModelPickerDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    val targetDelete = sessionPendingDelete
    if (targetDelete != null) {
        AlertDialog(
            onDismissRequest = { sessionPendingDelete = null },
            title = { Text("Delete AI Chat?") },
            text = {
                Text("Remove \"${targetDelete.title}\" and all its saved messages from your account?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSession(targetDelete.id)
                        sessionPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("ai_history_confirm_delete_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { sessionPendingDelete = null },
                    modifier = Modifier.testTag("ai_history_cancel_delete_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GeminiTutorTopBar(
    selectedModel: AiTutorModelOption,
    showModelMenu: Boolean,
    onShowModelMenuChange: (Boolean) -> Unit,
    onSelectModel: (AiTutorModelOption) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onNewConversation: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, StudyVerseTheme.extended.cardBorder.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left controls: Back + Gemini Drawer Menu (☰)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_tutor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_tutor_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open chat history drawer"
                    )
                }
            }

            // Centered sleek Model Selector Dropdown Pill
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Box {
                    Surface(
                        onClick = { onShowModelMenuChange(true) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("ai_tutor_model_selector_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = selectedModel.pillLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Select AI model",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showModelMenu,
                        onDismissRequest = { onShowModelMenuChange(false) },
                        offset = DpOffset(x = (-48).dp, y = 8.dp),
                        modifier = Modifier
                            .widthIn(min = 270.dp, max = 320.dp)
                            .heightIn(max = 420.dp)
                            .testTag("ai_tutor_model_dropdown")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Gemini Model",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Auto-failover across free models if busy",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = StudyVerseTheme.extended.cardBorder)
                        AiTutorPreferencesStore.ALL_SELECTABLE_MODELS.forEach { option ->
                            val isSelected = option.id == selectedModel.id
                            DropdownMenuItem(
                                modifier = Modifier
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .testTag("ai_model_menu_${option.id}"),
                                onClick = { onSelectModel(option) },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = option.displayName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            ModelTierBadge(tierTag = option.tierTag)
                                        }
                                        Text(
                                            text = if (option.isAuto) {
                                                "Best live free-tier model"
                                            } else {
                                                option.id
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Active model",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Right control: Quick New Chat
            IconButton(
                onClick = onNewConversation,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("ai_tutor_new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddComment,
                    contentDescription = "New chat"
                )
            }
        }
    }
}

@Composable
private fun GeminiTutorNavigationDrawerSheet(
    uiState: AiTutorUiState,
    selectedModel: AiTutorModelOption,
    responseStyle: AiResponseStyle,
    onNewChat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onRequestDeleteSession: (AiConversationSummary) -> Unit,
    onOpenModelPicker: () -> Unit,
    onSelectResponseStyle: (AiResponseStyle) -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier
            .width(316.dp)
            .fillMaxHeight()
            .testTag("ai_tutor_navigation_drawer"),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Drawer Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "StudyVerse AI",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatusPill(
                    text = if (uiState.isCloudSyncEnabled) "Synced" else "Local",
                    color = if (uiState.isCloudSyncEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Prominent Gemini-Style "+ New Chat" Pill Button
            Surface(
                onClick = onNewChat,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_drawer_new_chat_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "New Chat",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Chat History Section Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Chat History",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (uiState.recentConversations.isNotEmpty()) {
                    Text(
                        text = "${uiState.recentConversations.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Cloud-synced Chat History List
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.isHistoryLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.4.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    !uiState.isCloudSyncEnabled -> {
                        DrawerEmptyHistoryState(
                            icon = Icons.Rounded.History,
                            title = "Sign in to sync chats",
                            subtitle = "Your AI Tutor history restores automatically across phones once signed in."
                        )
                    }

                    uiState.historyErrorMessage != null -> {
                        DrawerEmptyHistoryState(
                            icon = Icons.Rounded.WarningAmber,
                            title = "Sync paused",
                            subtitle = uiState.historyErrorMessage
                        )
                    }

                    uiState.recentConversations.isEmpty() -> {
                        DrawerEmptyHistoryState(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            title = "No chats yet",
                            subtitle = "Start asking a question and your conversations will be saved here."
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("ai_history_session_list"),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(uiState.recentConversations, key = { it.id }) { session ->
                                val isActive = session.id == uiState.activeSessionId
                                GeminiDrawerHistoryRow(
                                    session = session,
                                    isActive = isActive,
                                    onClick = { onSelectSession(session.id) },
                                    onDelete = { onRequestDeleteSession(session) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = StudyVerseTheme.extended.cardBorder)
            Spacer(modifier = Modifier.height(12.dp))

            // Bottom Section: AI Model & Preferences
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "AI Model & Preferences",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Active Model Row
                Surface(
                    onClick = onOpenModelPicker,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, StudyVerseTheme.extended.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_drawer_model_selector")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Active Model",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedModel.displayName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Change AI model",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Response Style Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Response Style",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(AiResponseStyle.entries, key = { it.id }) { style ->
                            val selected = style == responseStyle
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectResponseStyle(style) },
                                label = {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag("ai_style_chip_${style.id}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiDrawerHistoryRow(
    session: AiConversationSummary,
    isActive: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            Color.Transparent
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_session_${session.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isActive) Icons.Rounded.AutoAwesome else Icons.Rounded.ChatBubbleOutline,
                contentDescription = null,
                tint = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(session.updatedLabel)
                        if (session.subject.isNotBlank()) {
                            append(" • ")
                            append(session.subject)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("ai_session_delete_${session.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete chat ${session.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun DrawerEmptyHistoryState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GeminiHomeCanvas(
    isServiceConnected: Boolean,
    onQuickActionClick: (GeminiQuickActionChip) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "gemini_orb_breathing")
    val orbScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gemini_orb_scale"
    )
    val outerGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gemini_orb_glow_alpha"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Centered Glowing Earth / Neural Orb
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(156.dp)
                        .scale(orbScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    StudyVerseTheme.extended.aiOrbGlow.copy(alpha = outerGlowAlpha),
                                    MaterialTheme.colorScheme.primary.copy(alpha = outerGlowAlpha * 0.35f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Image(
                    painter = painterResource(id = R.drawable.img_ai_tutor_orb),
                    contentDescription = "StudyVerse AI Neural Orb",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .border(2.dp, StudyVerseTheme.extended.brandGradient, CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Clean Personalized Greeting
            Text(
                text = "Hello, Ready to Learn?",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Ask a concept, snap a photo, or attach study notes",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .widthIn(max = 380.dp)
            )

            if (!isServiceConnected) {
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    ServiceStatusNoticeCard(
                        title = stringResource(R.string.ai_integration_pending_title),
                        description = stringResource(R.string.ai_integration_pending_body),
                        badgeLabel = "AI Pending"
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // 4 Compact Horizontal Scrollable Quick-Action Pill Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_home_quick_actions_row"),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GEMINI_HOME_QUICK_ACTIONS, key = { it.id }) { chip ->
                    Surface(
                        onClick = { onQuickActionClick(chip) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, StudyVerseTheme.extended.cardBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_quick_action_${chip.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = chip.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiChatMessageRow(
    message: AiChatMessage,
    displayText: String,
    answeredModelLabel: String?,
    isSpeaking: Boolean,
    onReadAloudToggle: () -> Unit,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit
) {
    val isUser = message.role == AiMessageRole.USER
    val isAssistant = message.role == AiMessageRole.ASSISTANT
    val isError = message.role == AiMessageRole.ERROR

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) {
            Box(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp))
                    .background(StudyVerseTheme.extended.brandGradient)
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!message.subjectTag.isNullOrBlank()) {
                        StatusPill(
                            text = message.subjectTag,
                            color = Color.White
                        )
                    }
                    if (message.attachments.isNotEmpty()) {
                        AttachmentPreviewStrip(
                            attachments = message.attachments,
                            onRemove = null
                        )
                    } else if (message.attachmentNames.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(message.attachmentNames) { fileName ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.18f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AttachFile,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = fileName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 140.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                    if (message.timestampLabel.isNotBlank()) {
                        Text(
                            text = message.timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        } else {
            val accent = when {
                isError -> MaterialTheme.colorScheme.error
                isAssistant -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.tertiary
            }
            StudyVerseCard(
                modifier = Modifier.widthIn(max = 600.dp),
                borderColor = accent.copy(alpha = 0.28f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isError -> Icons.Rounded.ErrorOutline
                                    isAssistant -> Icons.Rounded.AutoAwesome
                                    else -> Icons.Rounded.Schedule
                                },
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = when {
                                isError -> "Request Error"
                                isAssistant -> "StudyVerse AI"
                                else -> "StudyVerse AI • Pending"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                    }
                    if (message.timestampLabel.isNotBlank()) {
                        Text(
                            text = message.timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Subtle model badge indicating which Gemini model answered
                if (isAssistant && !answeredModelLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        border = BorderStroke(
                            0.8.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.testTag("ai_message_model_badge_${message.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = answeredModelLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = onReadAloudToggle,
                        label = { Text(if (isSpeaking) "Stop" else "Read Aloud") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                contentDescription = "Read aloud",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("ai_read_aloud_button")
                    )
                    AssistChip(
                        onClick = onCopy,
                        label = { Text("Copy") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy response",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("ai_copy_button")
                    )
                    if (message.canRegenerate) {
                        AssistChip(
                            onClick = onRegenerate,
                            label = { Text(if (isAssistant) "Regenerate" else "Retry") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Regenerate",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("ai_regenerate_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiThinkingIndicatorCard(
    tryingModelLabel: String?,
    isConnected: Boolean
) {
    StudyVerseCard(
        modifier = Modifier.widthIn(max = 380.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = when {
                    !isConnected -> "Checking AI Tutor service status..."
                    !tryingModelLabel.isNullOrBlank() -> "Thinking with $tryingModelLabel..."
                    else -> "Thinking with StudyVerse AI..."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModelTierBadge(tierTag: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    ) {
        Text(
            text = tierTag,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun PermissionWarningBanner(
    message: String,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Permission Required",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
                TextButton(onClick = onOpenSettings) {
                    Text("Open Settings")
                }
            }
        }
    }
}

private fun createTempCaptureUri(context: Context): Uri {
    val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
    val photoFile = File(capturesDir, "tutor_capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile
    )
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) {
                cursor.getString(nameIndex)
            } else {
                null
            }
        }
    }.getOrNull()
}

private fun launchSpeechRecognizer(
    context: Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
    onVoiceStatusMessage: (String?) -> Unit
) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask your StudyVerse AI Tutor question")
    }
    if (intent.resolveActivity(context.packageManager) != null) {
        launcher.launch(intent)
    } else {
        onVoiceStatusMessage("Voice recognition service is unavailable on this device.")
    }
}
