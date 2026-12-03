package com.example.ui.screens.home

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.model.AuthSessionState
import com.example.core.model.StudyCategory
import com.example.core.model.ThemePreference
import com.example.ui.components.EmptyModuleStateCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudyVerseCard
import com.example.ui.components.StudyVerseWordmark
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.screens.camera.CameraScreen
import com.example.ui.theme.StudyVerseTheme
import com.example.ui.viewmodel.HomeUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    isDarkTheme: Boolean,
    onToggleTheme: (ThemePreference) -> Unit,
    onOpenAiTutor: (String?) -> Unit,
    onOpenStudyTab: () -> Unit,
    onOpenStudyCategory: (StudyCategory) -> Unit,
    onOpenFriendsInbox: () -> Unit,
    onOpenAuth: () -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayDateKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val focusPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("studyverse_home_focus_log", Context.MODE_PRIVATE)
    }
    var loggedFocusMinutesToday by remember(focusPrefs, todayDateKey) {
        mutableIntStateOf(focusPrefs.getInt("minutes_$todayDateKey", 0).coerceAtLeast(0))
    }
    val addLoggedFocusMinutes: (Int) -> Unit = { delta ->
        if (delta > 0) {
            val next = (loggedFocusMinutesToday + delta).coerceAtMost(600)
            loggedFocusMinutesToday = next
            focusPrefs.edit().putInt("minutes_$todayDateKey", next).apply()
        }
    }
    val effectiveCompletedMinutes = uiState.studyGoalConfig.completedMinutesToday + loggedFocusMinutesToday

    var showGoalSheet by remember { mutableStateOf(false) }
    var showProgressSheet by remember { mutableStateOf(false) }
    var showScannerDialog by remember { mutableStateOf(false) }
    var showQuickQuizSheet by remember { mutableStateOf(false) }
    var showFormulasSheet by remember { mutableStateOf(false) }
    var showFocusTimerSheet by remember { mutableStateOf(false) }
    var resumedTrackForSheet by remember { mutableStateOf<StudyCategory?>(null) }
    var answeredQuizQuestionIds by remember { mutableStateOf(setOf<String>()) }
    var answeredFormulaQuestionIds by remember { mutableStateOf(setOf<String>()) }

    val quizTrendPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("studyverse_quiz_trend", Context.MODE_PRIVATE)
    }
    var quizTrendDays by remember(quizTrendPrefs, todayDateKey) {
        mutableStateOf(loadAndPruneQuizTrend(quizTrendPrefs))
    }
    val recordCompletedQuizForTrend: (Int, Int) -> Unit = { score, total ->
        if (total > 0) {
            quizTrendDays = saveQuizResultAndPruneTrend(quizTrendPrefs, score, total)
        }
    }
    LaunchedEffect(quizTrendPrefs, todayDateKey) {
        quizTrendDays = loadAndPruneQuizTrend(quizTrendPrefs)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                HomeTopBar(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenFriendsInbox = onOpenFriendsInbox
                )
            }

            item {
                WelcomeSection(
                    sessionState = uiState.sessionState,
                    onOpenAuth = onOpenAuth
                )
            }

            item {
                AiTutorHeroShortcutCard(
                    onOpenAiTutor = { onOpenAiTutor(null) }
                )
            }

            item {
                DailyGoalAndProgressRow(
                    targetMinutes = uiState.studyGoalConfig.targetMinutesPerDay,
                    completedMinutes = effectiveCompletedMinutes,
                    activeTrackTitle = uiState.activeFocusCategory?.title,
                    onAdjustGoalClick = { showGoalSheet = true },
                    onStudyProgressClick = { showProgressSheet = true }
                )
            }

            item {
                QuickStudyToolsRow(
                    onScanNotesClick = { showScannerDialog = true },
                    onDailyQuizClick = {
                        showFormulasSheet = false
                        showQuickQuizSheet = true
                    },
                    onFormulasClick = {
                        showQuickQuizSheet = false
                        showFormulasSheet = true
                    },
                    onFocusTimerClick = { showFocusTimerSheet = true }
                )
            }

            item {
                SectionHeader(
                    title = "Study Shortcuts",
                    subtitle = "Jump directly into core boards and skills",
                    actionLabel = "All 13",
                    onActionClick = onOpenStudyTab
                )
            }

            item {
                StudyShortcutsGrid(
                    categories = uiState.quickStudyCategories,
                    onCategoryClick = onOpenStudyCategory
                )
            }

            item {
                val goalProgress = if (uiState.studyGoalConfig.targetMinutesPerDay > 0) {
                    (effectiveCompletedMinutes.toFloat() /
                        uiState.studyGoalConfig.targetMinutesPerDay.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                ContinueLearningSection(
                    activeFocusCategory = uiState.activeFocusCategory,
                    progress = goalProgress,
                    onOpenStudyTab = onOpenStudyTab,
                    onResumeCategory = { category ->
                        resumedTrackForSheet = category
                    }
                )
            }

            item {
                SectionHeader(
                    title = "Competitive Exam Shortcuts",
                    subtitle = "Structured tracks across national & state exams",
                    actionLabel = "Explore",
                    onActionClick = onOpenStudyTab
                )
            }

            item {
                val displayedCompetitiveShortcuts = remember(uiState.competitiveShortcuts) {
                    val withoutSsc = uiState.competitiveShortcuts.filterNot { it.id == "ssc" }
                    val banking = withoutSsc.firstOrNull { it.id == "banking" }
                    val railway = withoutSsc.firstOrNull { it.id == "railway" }
                    val remaining = withoutSsc.filterNot { it.id == "banking" || it.id == "railway" }
                    listOfNotNull(banking, railway) + remaining
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(displayedCompetitiveShortcuts, key = { it.id }) { category ->
                        CompetitiveShortcutChipCard(
                            category = category,
                            onClick = { onOpenStudyCategory(category) }
                        )
                    }
                }
            }

            item {
                QuizPerformanceTrendCard(days = quizTrendDays)
            }

            item {
                SectionHeader(
                    title = "Recent Activity",
                    subtitle = "Your latest study sessions & quick revision"
                )
            }

            item {
                RecentActivitySectionCard(
                    completedMinutesToday = effectiveCompletedMinutes,
                    targetMinutesPerDay = uiState.studyGoalConfig.targetMinutesPerDay,
                    activeTrackTitle = uiState.activeFocusCategory?.title,
                    onStartQuickQuiz = {
                        showFormulasSheet = false
                        showQuickQuizSheet = true
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showGoalSheet) {
        var sliderMinutes by remember(uiState.studyGoalConfig.targetMinutesPerDay) {
            mutableFloatStateOf(uiState.studyGoalConfig.targetMinutesPerDay.toFloat())
        }
        ModalBottomSheet(
            onDismissRequest = { showGoalSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Daily Study Goal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Saved locally on your device. Cloud cross-device sync activates once backend storage is connected.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "${sliderMinutes.roundToInt()} minutes / day",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = sliderMinutes,
                    onValueChange = { sliderMinutes = it },
                    valueRange = 15f..180f,
                    steps = 10,
                    modifier = Modifier.testTag("daily_goal_slider")
                )
                Spacer(modifier = Modifier.height(16.dp))
                GradientPrimaryButton(
                    text = "Save Daily Goal",
                    onClick = {
                        onUpdateDailyGoal(sliderMinutes.roundToInt())
                        showGoalSheet = false
                    },
                    icon = Icons.Rounded.CheckCircleOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_daily_goal_button")
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showProgressSheet) {
        StudyProgressBreakdownSheet(
            uiState = uiState,
            completedMinutesToday = effectiveCompletedMinutes,
            onDismiss = { showProgressSheet = false },
            onOpenStudyTab = {
                showProgressSheet = false
                onOpenStudyTab()
            },
            onOpenAiTutor = {
                showProgressSheet = false
                onOpenAiTutor(uiState.activeFocusCategory?.title)
            }
        )
    }

    if (showScannerDialog) {
        Dialog(
            onDismissRequest = { showScannerDialog = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = false
            )
        ) {
            BackHandler(enabled = true) {
                showScannerDialog = false
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .testTag("home_scan_notes_camera_dialog")
            ) {
                CameraScreen(
                    onSendToAiTutor = { _, modeLabel ->
                        showScannerDialog = false
                        onOpenAiTutor(modeLabel ?: "Scan Notes")
                    },
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, StudyVerseTheme.extended.cardBorder),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp, end = 18.dp)
                ) {
                    IconButton(
                        onClick = { showScannerDialog = false },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_scan_notes_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close notes scanner",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (showQuickQuizSheet) {
        DailyQuickQuizModalSheet(
            activeTrack = uiState.activeFocusCategory,
            answeredQuestionIds = answeredQuizQuestionIds,
            onRecordAnsweredQuestion = { questionId ->
                answeredQuizQuestionIds = answeredQuizQuestionIds + questionId
            },
            onRecyclePoolIds = { poolIds ->
                answeredQuizQuestionIds = answeredQuizQuestionIds - poolIds
            },
            onQuizCompleted = recordCompletedQuizForTrend,
            onDismiss = { showQuickQuizSheet = false }
        )
    }

    if (showFormulasSheet) {
        QuickFormulasModalSheet(
            answeredFormulaIds = answeredFormulaQuestionIds,
            onRecordAnsweredFormula = { formulaId ->
                answeredFormulaQuestionIds = answeredFormulaQuestionIds + formulaId
            },
            onRecycleFormulaPoolIds = { poolIds ->
                answeredFormulaQuestionIds = answeredFormulaQuestionIds - poolIds
            },
            onQuizCompleted = recordCompletedQuizForTrend,
            onDismiss = { showFormulasSheet = false }
        )
    }

    if (showFocusTimerSheet) {
        LiveFocusTimerModalSheet(
            loggedMinutesToday = effectiveCompletedMinutes,
            targetMinutesPerDay = uiState.studyGoalConfig.targetMinutesPerDay,
            onLogCompletedMinutes = addLoggedFocusMinutes,
            onDismiss = { showFocusTimerSheet = false }
        )
    }

    val activeTrackSheet = resumedTrackForSheet
    if (activeTrackSheet != null) {
        SelectedTrackResumeSheet(
            category = activeTrackSheet,
            onDismiss = { resumedTrackForSheet = null },
            onSelectTopic = { topic ->
                resumedTrackForSheet = null
                onOpenAiTutor("${activeTrackSheet.title} - $topic")
            },
            onStartTrackQuiz = {
                resumedTrackForSheet = null
                showFormulasSheet = false
                showQuickQuizSheet = true
            },
            onOpenInStudyHub = {
                resumedTrackForSheet = null
                onOpenStudyCategory(activeTrackSheet)
            }
        )
    }
}

@Composable
private fun HomeTopBar(
    isDarkTheme: Boolean,
    onToggleTheme: (ThemePreference) -> Unit,
    onOpenFriendsInbox: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StudyVerseWordmark(showTagline = true)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, StudyVerseTheme.extended.cardBorder)
            ) {
                IconButton(
                    onClick = onOpenFriendsInbox,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("friends_inbox_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = "Friends and Inbox",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, StudyVerseTheme.extended.cardBorder)
            ) {
                ThemeToggleIconButton(
                    isDarkActive = isDarkTheme,
                    onToggleTheme = onToggleTheme
                )
            }
        }
    }
}

@Composable
private fun WelcomeSection(
    sessionState: AuthSessionState,
    onOpenAuth: () -> Unit
) {
    StudyVerseCard(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val greeting = when (sessionState) {
                    is AuthSessionState.Authenticated -> "Welcome back, ${sessionState.displayName}"
                    AuthSessionState.Unauthenticated -> "Welcome to StudyVerse"
                }
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (sessionState is AuthSessionState.Authenticated) {
                        "Your study space and Cloud Firestore sync are active."
                    } else {
                        "Guest mode active. Sign in with Google to unlock Friends & cloud sync."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (sessionState is AuthSessionState.Unauthenticated) {
                Spacer(modifier = Modifier.width(10.dp))
                FilledTonalButton(
                    onClick = onOpenAuth,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_sign_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign In")
                }
            }
        }
    }
}

@Composable
private fun AiTutorHeroShortcutCard(
    onOpenAiTutor: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpenAiTutor)
            .testTag("home_ai_tutor_card")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_study_hero),
            contentDescription = "StudyVerse AI Tutor background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xD90A112D),
                            Color(0xB31E296B),
                            Color(0xA64C1D95)
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "StudyVerse AI Tutor",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Text, camera scan, gallery, PDF & voice-ready study companion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2E8F0)
                )
                Spacer(modifier = Modifier.height(14.dp))
                GradientPrimaryButton(
                    text = "Open AI Tutor",
                    onClick = onOpenAiTutor,
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.testTag("home_open_ai_tutor_button")
                )
            }
            Image(
                painter = painterResource(id = R.drawable.img_ai_tutor_orb),
                contentDescription = "AI Tutor Orb",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun DailyGoalAndProgressRow(
    targetMinutes: Int,
    completedMinutes: Int,
    activeTrackTitle: String?,
    onAdjustGoalClick: () -> Unit,
    onStudyProgressClick: () -> Unit
) {
    val progress = if (targetMinutes > 0) {
        (completedMinutes.toFloat() / targetMinutes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val percentComplete = (progress * 100).roundToInt()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudyVerseCard(
            modifier = Modifier.weight(1f),
            onClick = onAdjustGoalClick,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.TrackChanges,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Adjust daily goal",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Daily Study Goal",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$completedMinutes / $targetMinutes min",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap to configure",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        StudyVerseCard(
            modifier = Modifier
                .weight(1f)
                .testTag("home_study_progress_card"),
            onClick = onStudyProgressClick,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open Study Progress breakdown",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Study Progress",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = activeTrackTitle ?: "$percentComplete% Daily Goal",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap for streak, lessons & mock test breakdown.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class QuickStudyToolItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
private fun QuickStudyToolsRow(
    onScanNotesClick: () -> Unit,
    onDailyQuizClick: () -> Unit,
    onFormulasClick: () -> Unit,
    onFocusTimerClick: () -> Unit
) {
    val tools = listOf(
        QuickStudyToolItem(
            id = "scan_notes",
            label = "Scan Notes",
            icon = Icons.Rounded.DocumentScanner,
            tint = MaterialTheme.colorScheme.primary,
            onClick = onScanNotesClick
        ),
        QuickStudyToolItem(
            id = "daily_quiz",
            label = "Daily Quiz",
            icon = Icons.Rounded.Quiz,
            tint = MaterialTheme.colorScheme.secondary,
            onClick = onDailyQuizClick
        ),
        QuickStudyToolItem(
            id = "formulas",
            label = "Formulas",
            icon = Icons.Rounded.Functions,
            tint = MaterialTheme.colorScheme.tertiary,
            onClick = onFormulasClick
        ),
        QuickStudyToolItem(
            id = "focus_timer",
            label = "Focus Timer",
            icon = Icons.Rounded.Timer,
            tint = MaterialTheme.colorScheme.primary,
            onClick = onFocusTimerClick
        )
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_quick_study_tools_row"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        tools.forEach { tool ->
            StudyVerseCard(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("home_quick_tool_${tool.id}"),
                onClick = tool.onClick,
                cornerRadius = 18.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                borderColor = StudyVerseTheme.extended.cardBorder,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tool.tint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = tool.label,
                            tint = tool.tint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = tool.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyProgressBreakdownSheet(
    uiState: HomeUiState,
    completedMinutesToday: Int,
    onDismiss: () -> Unit,
    onOpenStudyTab: () -> Unit,
    onOpenAiTutor: () -> Unit
) {
    val completed = completedMinutesToday
    val target = uiState.studyGoalConfig.targetMinutesPerDay.coerceAtLeast(1)
    val goalRatio = (completed.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    val streakLabel = if (completed > 0) "1 Day Active" else "Start Today"
    val trackName = uiState.activeFocusCategory?.title ?: "No Track Pinned"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Study Progress Breakdown",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (uiState.sessionState is AuthSessionState.Authenticated) {
                            "Synced with your Cloud Firestore learner profile"
                        } else {
                            "Sign in with Google to sync streaks across devices"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = "${(goalRatio * 100).roundToInt()}% Today",
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            StudyVerseCard(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Focus Goal",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$completed / $target min",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { goalRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudyVerseCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Daily Streak",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = streakLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                StudyVerseCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Completed Lessons",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (uiState.activeFocusCategory != null) "1 Active Track" else "0 Completed",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            StudyVerseCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Quiz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mock Test Accuracy & Active Track",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Current track: $trackName • Practice a quick timed quiz with AI Tutor to log accuracy.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenAiTutor,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("progress_sheet_ai_quiz_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Practice Quiz", maxLines = 1)
                }
                GradientPrimaryButton(
                    text = "Explore Study",
                    onClick = onOpenStudyTab,
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("progress_sheet_open_study_button")
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StudyShortcutsGrid(
    categories: List<StudyCategory>,
    onCategoryClick: (StudyCategory) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        categories.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { category ->
                    StudyVerseCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_${category.id}"),
                        onClick = { onCategoryClick(category) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val shortcutIcon = when (category.id) {
                                "class_6_12" -> Icons.Rounded.School
                                "up_board" -> Icons.Rounded.AccountBalance
                                "cbse" -> Icons.Rounded.MenuBook
                                "ssc" -> Icons.Rounded.WorkspacePremium
                                else -> category.icon
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = shortcutIcon,
                                    contentDescription = category.title,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = category.group.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ContinueLearningSection(
    activeFocusCategory: StudyCategory?,
    progress: Float,
    onOpenStudyTab: () -> Unit,
    onResumeCategory: (StudyCategory) -> Unit
) {
    SectionHeader(
        title = "Continue Learning",
        subtitle = "Pick up your selected study track"
    )
    Spacer(modifier = Modifier.height(10.dp))
    if (activeFocusCategory != null) {
        StudyVerseCard(
            contentPadding = PaddingValues(18.dp),
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudyVerseTheme.extended.brandGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = activeFocusCategory.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeFocusCategory.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = activeFocusCategory.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .testTag("home_continue_learning_progress"),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenStudyTab,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Change Track")
                }
                GradientPrimaryButton(
                    text = "Resume Study",
                    onClick = { onResumeCategory(activeFocusCategory) },
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_resume_study_button")
                )
            }
        }
    } else {
        EmptyModuleStateCard(
            icon = Icons.Rounded.MenuBook,
            title = "Select your active study track",
            message = "Choose a board, subject, or competitive exam from the Study tab to pin it here.",
            actionLabel = "Browse Study Categories",
            onActionClick = onOpenStudyTab
        )
    }
}

@Composable
private fun CompetitiveShortcutChipCard(
    category: StudyCategory,
    onClick: () -> Unit
) {
    val isBanking = category.id == "banking"
    val cardIcon = if (isBanking) Icons.Rounded.AccountBalanceWallet else category.icon
    val cardSubtitle = if (isBanking) {
        "IBPS & SBI Prep"
    } else {
        category.syllabusTopics.firstOrNull().orEmpty()
    }

    StudyVerseCard(
        modifier = Modifier
            .width(164.dp)
            .testTag("competitive_shortcut_${category.id}"),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = cardIcon,
                    contentDescription = category.title,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = category.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = cardSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecentActivitySectionCard(
    completedMinutesToday: Int,
    targetMinutesPerDay: Int,
    activeTrackTitle: String?,
    onStartQuickQuiz: () -> Unit
) {
    if (completedMinutesToday > 0) {
        StudyVerseCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_recent_activity_session_card"),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Recent study session",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeTrackTitle ?: "Today's Study Session",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$completedMinutesToday of $targetMinutesPerDay min logged today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onStartQuickQuiz,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_recent_activity_continue_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Quiz")
                }
            }
        }
    } else {
        StudyVerseCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_daily_quick_revision_card"),
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Daily Quick Revision",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Quick Revision",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Warm up with a rapid practice set from your study tracks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            GradientPrimaryButton(
                text = "Start 5-Min Quiz",
                onClick = onStartQuickQuiz,
                icon = Icons.Rounded.Bolt,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_start_5_min_quiz_button")
            )
        }
    }
}

private data class QuizTrendDayRecord(
    val dateKey: String,
    val shortDayLabel: String,
    val displayDateLabel: String,
    val totalCorrect: Int,
    val totalQuestions: Int,
    val quizzesPassed: Int,
    val quizzesTaken: Int
) {
    val accuracyPercent: Int
        get() = if (totalQuestions > 0) {
            ((totalCorrect.toFloat() / totalQuestions.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
}

private fun rollingSevenDayDescriptors(): List<Triple<String, String, String>> {
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    val dateFmt = SimpleDateFormat("MMM d", Locale.US)
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -6)
    return (0 until 7).map { idx ->
        val d = cal.time
        val key = keyFmt.format(d)
        val shortLabel = if (idx == 6) "Today" else dayFmt.format(d)
        val displayDate = dateFmt.format(d)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        Triple(key, shortLabel, displayDate)
    }
}

private fun loadAndPruneQuizTrend(prefs: android.content.SharedPreferences): List<QuizTrendDayRecord> {
    val descriptors = rollingSevenDayDescriptors()
    val validKeys = descriptors.map { "day_${it.first}" }.toSet()
    val staleKeys = prefs.all.keys.filter { it !in validKeys }
    if (staleKeys.isNotEmpty()) {
        val editor = prefs.edit()
        staleKeys.forEach { editor.remove(it) }
        editor.apply()
    }
    return descriptors.map { (dateKey, shortLabel, displayDate) ->
        val raw = prefs.getString("day_$dateKey", null)
        val parts = raw?.split("|")
        val correct = parts?.getOrNull(0)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val total = parts?.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val passed = parts?.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val taken = parts?.getOrNull(3)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        QuizTrendDayRecord(
            dateKey = dateKey,
            shortDayLabel = shortLabel,
            displayDateLabel = displayDate,
            totalCorrect = correct,
            totalQuestions = total,
            quizzesPassed = passed,
            quizzesTaken = taken
        )
    }
}

private fun saveQuizResultAndPruneTrend(
    prefs: android.content.SharedPreferences,
    score: Int,
    total: Int
): List<QuizTrendDayRecord> {
    val safeTotal = total.coerceAtLeast(1)
    val safeScore = score.coerceIn(0, safeTotal)
    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val prefKey = "day_$todayKey"
    val existingParts = prefs.getString(prefKey, null)?.split("|")
    val prevCorrect = existingParts?.getOrNull(0)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val prevTotal = existingParts?.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val prevPassed = existingParts?.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val prevTaken = existingParts?.getOrNull(3)?.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val passedThisQuiz = if (((safeScore.toFloat() / safeTotal.toFloat()) * 100f) >= 50f) 1 else 0
    val nextEncoded = "${prevCorrect + safeScore}|${prevTotal + safeTotal}|${prevPassed + passedThisQuiz}|${prevTaken + 1}"

    val validKeys = rollingSevenDayDescriptors().map { "day_${it.first}" }.toSet()
    val editor = prefs.edit()
    prefs.all.keys.filter { it !in validKeys }.forEach { editor.remove(it) }
    editor.putString(prefKey, nextEncoded)
    editor.apply()

    return loadAndPruneQuizTrend(prefs)
}

@Composable
private fun QuizPerformanceTrendCard(
    days: List<QuizTrendDayRecord>,
    modifier: Modifier = Modifier
) {
    val activeIndices = remember(days) {
        days.indices.filter { days[it].quizzesTaken > 0 }
    }
    var selectedDayIdx by remember(days) {
        mutableIntStateOf(activeIndices.lastOrNull() ?: (days.lastIndex.coerceAtLeast(0)))
    }
    val todayRecord = days.lastOrNull()
    val totalPassed7Days = remember(days) { days.sumOf { it.quizzesPassed } }
    val todayAccuracy = todayRecord?.takeIf { it.quizzesTaken > 0 }?.accuracyPercent
    val previousActive = remember(days, activeIndices) {
        if (todayRecord != null && todayRecord.quizzesTaken > 0) {
            activeIndices.dropLast(1).lastOrNull()?.let { days[it].accuracyPercent }
        } else {
            activeIndices.dropLast(1).lastOrNull()?.let { days[it].accuracyPercent }
        }
    }
    val latestActiveAccuracy = activeIndices.lastOrNull()?.let { days[it].accuracyPercent } ?: 0
    val headlineAccuracy = todayAccuracy ?: latestActiveAccuracy
    val delta = when {
        activeIndices.isEmpty() -> 0
        todayAccuracy != null && previousActive != null -> todayAccuracy - previousActive
        todayAccuracy != null -> 0
        activeIndices.size >= 2 -> latestActiveAccuracy - (previousActive ?: latestActiveAccuracy)
        else -> 0
    }
    val bullGreen = Color(0xFF22C55E)
    val bearRed = Color(0xFFEF4444)
    val deltaColor = if (delta >= 0) bullGreen else bearRed
    val deltaText = if (delta >= 0) "▲ +$delta%" else "▼ -${abs(delta)}%"

    val gridLineColor = StudyVerseTheme.extended.cardBorder.copy(alpha = 0.7f)
    val mutedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryDotRing = MaterialTheme.colorScheme.surface

    StudyVerseCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_quiz_performance_trend_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Quiz Performance Trend",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "7-day rolling accuracy • $totalPassed7Days ${if (totalPassed7Days == 1) "quiz" else "quizzes"} passed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = deltaColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.35f)),
                modifier = Modifier.testTag("home_quiz_trend_delta_pill")
            ) {
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = deltaColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (todayRecord != null && todayRecord.quizzesTaken > 0) {
                        "${todayRecord.accuracyPercent}%"
                    } else if (activeIndices.isNotEmpty()) {
                        "$latestActiveAccuracy%"
                    } else {
                        "--%"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (activeIndices.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else deltaColor
                )
                Text(
                    text = if (todayRecord != null && todayRecord.quizzesTaken > 0) {
                        "Today's accuracy"
                    } else if (activeIndices.isNotEmpty()) {
                        "Latest 7d accuracy"
                    } else {
                        "Take a quiz to plot"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Text(
                text = "Tap node",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(140.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf("100%", "75%", "50%", "25%").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = mutedTextColor
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .pointerInput(days) {
                            detectTapGestures { offset ->
                                if (days.isNotEmpty() && size.width > 0) {
                                    val horizPad = 14.dp.toPx()
                                    val usableWidth = (size.width - horizPad * 2f).coerceAtLeast(1f)
                                    val step = if (days.size > 1) usableWidth / (days.size - 1) else 0f
                                    var bestIdx = 0
                                    var bestDist = Float.MAX_VALUE
                                    days.indices.forEach { idx ->
                                        val nodeX = horizPad + idx * step
                                        val dist = abs(offset.x - nodeX)
                                        if (dist < bestDist) {
                                            bestDist = dist
                                            bestIdx = idx
                                        }
                                    }
                                    selectedDayIdx = bestIdx
                                }
                            }
                        }
                        .testTag("home_quiz_trend_canvas")
                ) {
                    val horizPad = 14.dp.toPx()
                    val topPad = 10.dp.toPx()
                    val bottomPad = 10.dp.toPx()
                    val chartWidth = (size.width - horizPad * 2f).coerceAtLeast(1f)
                    val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(100, 75, 50, 25).forEach { pct ->
                        val y = topPad + chartHeight * (1f - pct / 100f)
                        drawLine(
                            color = gridLineColor,
                            start = Offset(horizPad, y),
                            end = Offset(size.width - horizPad, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }
                    val baselineY = topPad + chartHeight
                    drawLine(
                        color = gridLineColor.copy(alpha = 0.5f),
                        start = Offset(horizPad, baselineY),
                        end = Offset(size.width - horizPad, baselineY),
                        strokeWidth = 1.dp.toPx()
                    )

                    if (days.isNotEmpty()) {
                        val stepX = if (days.size > 1) chartWidth / (days.size - 1) else 0f
                        val activePoints = activeIndices.map { idx ->
                            val x = horizPad + idx * stepX
                            val y = topPad + chartHeight * (1f - days[idx].accuracyPercent / 100f)
                            idx to Offset(x, y)
                        }

                        if (selectedDayIdx in days.indices) {
                            val selX = horizPad + selectedDayIdx * stepX
                            drawLine(
                                color = mutedTextColor.copy(alpha = 0.35f),
                                start = Offset(selX, topPad),
                                end = Offset(selX, baselineY),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }

                        if (activePoints.size >= 2) {
                            for (i in 0 until activePoints.lastIndex) {
                                val (idxA, ptA) = activePoints[i]
                                val (idxB, ptB) = activePoints[i + 1]
                                val segColor = if (days[idxB].accuracyPercent >= days[idxA].accuracyPercent) {
                                    bullGreen
                                } else {
                                    bearRed
                                }
                                val fillPath = Path().apply {
                                    moveTo(ptA.x, baselineY)
                                    lineTo(ptA.x, ptA.y)
                                    lineTo(ptB.x, ptB.y)
                                    lineTo(ptB.x, baselineY)
                                    close()
                                }
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(segColor.copy(alpha = 0.26f), Color.Transparent),
                                        startY = minOf(ptA.y, ptB.y),
                                        endY = baselineY
                                    )
                                )
                                drawLine(
                                    color = segColor,
                                    start = ptA,
                                    end = ptB,
                                    strokeWidth = 2.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        } else if (activePoints.size == 1) {
                            val (idxOnly, ptOnly) = activePoints.first()
                            val singleColor = bullGreen
                            val glowBandWidth = 18.dp.toPx()
                            val fillPath = Path().apply {
                                moveTo((ptOnly.x - glowBandWidth).coerceAtLeast(horizPad), baselineY)
                                lineTo(ptOnly.x, ptOnly.y)
                                lineTo((ptOnly.x + glowBandWidth).coerceAtMost(size.width - horizPad), baselineY)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(singleColor.copy(alpha = 0.28f), Color.Transparent),
                                    startY = ptOnly.y,
                                    endY = baselineY
                                )
                            )
                            drawLine(
                                color = singleColor.copy(alpha = 0.45f),
                                start = Offset(horizPad, ptOnly.y),
                                end = Offset(size.width - horizPad, ptOnly.y),
                                strokeWidth = 1.4.dp.toPx(),
                                pathEffect = dashEffect
                            )
                            val _unused = idxOnly
                        }

                        days.forEachIndexed { idx, rec ->
                            val x = horizPad + idx * stepX
                            val isSelected = idx == selectedDayIdx
                            if (rec.quizzesTaken > 0) {
                                val y = topPad + chartHeight * (1f - rec.accuracyPercent / 100f)
                                val activePos = activeIndices.indexOf(idx)
                                val nodeColor = if (activePos > 0) {
                                    val prevIdx = activeIndices[activePos - 1]
                                    if (rec.accuracyPercent >= days[prevIdx].accuracyPercent) bullGreen else bearRed
                                } else {
                                    bullGreen
                                }
                                if (isSelected) {
                                    drawCircle(
                                        color = nodeColor.copy(alpha = 0.24f),
                                        radius = 10.dp.toPx(),
                                        center = Offset(x, y)
                                    )
                                }
                                drawCircle(
                                    color = primaryDotRing,
                                    radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                drawCircle(
                                    color = nodeColor,
                                    radius = if (isSelected) 4.5.dp.toPx() else 3.2.dp.toPx(),
                                    center = Offset(x, y)
                                )
                            } else {
                                val y = baselineY
                                drawCircle(
                                    color = mutedTextColor.copy(alpha = if (isSelected) 0.55f else 0.25f),
                                    radius = if (isSelected) 4.dp.toPx() else 2.5.dp.toPx(),
                                    center = Offset(x, y),
                                    style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 34.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEachIndexed { idx, rec ->
                val isSelected = idx == selectedDayIdx
                Text(
                    text = rec.shortDayLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else mutedTextColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { selectedDayIdx = idx }
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                )
            }
        }

        val inspected = days.getOrNull(selectedDayIdx)
        if (inspected != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, StudyVerseTheme.extended.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_quiz_trend_selected_detail")
            ) {
                Text(
                    text = if (inspected.quizzesTaken > 0) {
                        "${inspected.shortDayLabel} (${inspected.displayDateLabel}): ${inspected.accuracyPercent}% accuracy • ${inspected.quizzesPassed}/${inspected.quizzesTaken} passed (${inspected.totalCorrect}/${inspected.totalQuestions})"
                    } else {
                        "${inspected.shortDayLabel} (${inspected.displayDateLabel}): No quizzes completed yet"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

private enum class QuizLanguage(val label: String, val badge: String) {
    ENGLISH("English", "EN"),
    HINDI("हिन्दी (Hindi)", "HI"),
    BILINGUAL("Bilingual (EN + HI)", "EN+HI")
}

private enum class QuizDifficulty(val label: String, val hiLabel: String, val order: Int, val colorHex: Long) {
    EASY("Easy", "आसान", 0, 0xFF10B981),
    MEDIUM("Medium", "मध्यम", 1, 0xFFF59E0B),
    HARD("Hard", "कठिन", 2, 0xFFEF4444)
}

private enum class QuizDifficultyMode(val label: String) {
    PROGRESSIVE("Easy → Hard (Progressive)"),
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

private enum class QuickQuizSubject(val label: String, val isPoolAll: Boolean = false) {
    GENERAL("General (All Subjects)", isPoolAll = true),
    MATHEMATICS("Mathematics"),
    PHYSICS("Physics"),
    CHEMISTRY("Chemistry"),
    BIOLOGY("Biology"),
    ENGLISH("English"),
    HISTORY_CIVICS("History & Civics"),
    GEOGRAPHY("Geography"),
    REASONING_APTITUDE("Reasoning & Aptitude"),
    COMPUTER_SCIENCE("Computer Science")
}

private enum class QuizSheetStep {
    SETUP,
    IN_PROGRESS,
    SUMMARY
}

private data class HomeQuickQuizQuestion(
    val id: String,
    val subject: QuickQuizSubject,
    val difficulty: QuizDifficulty,
    val promptEn: String,
    val promptHi: String,
    val optionsEn: List<String>,
    val optionsHi: List<String> = optionsEn,
    val correctIndex: Int,
    val explanationEn: String,
    val explanationHi: String
) {
    fun localizedPrompt(lang: QuizLanguage): String = when (lang) {
        QuizLanguage.ENGLISH -> promptEn
        QuizLanguage.HINDI -> promptHi
        QuizLanguage.BILINGUAL -> "$promptEn\n$promptHi"
    }

    fun localizedOption(idx: Int, lang: QuizLanguage): String {
        val en = optionsEn.getOrElse(idx) { "" }
        val hi = optionsHi.getOrElse(idx) { en }
        return when (lang) {
            QuizLanguage.ENGLISH -> en
            QuizLanguage.HINDI -> hi
            QuizLanguage.BILINGUAL -> if (en == hi) en else "$en / $hi"
        }
    }

    fun localizedExplanation(lang: QuizLanguage): String = when (lang) {
        QuizLanguage.ENGLISH -> explanationEn
        QuizLanguage.HINDI -> explanationHi
        QuizLanguage.BILINGUAL -> "$explanationEn\n$explanationHi"
    }
}

private val HOME_QUIZ_QUESTION_BANK: List<HomeQuickQuizQuestion> = listOf(
    // --- Mathematics (23) ---
    HomeQuickQuizQuestion("math_01", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "Solve for x: 3(2x − 4) = 18.", "x का मान निकालें: 3(2x − 4) = 18.", listOf("3", "4", "5", "6"), correctIndex = 2, explanationEn = "2x − 4 = 6 gives 2x = 10, so x = 5.", explanationHi = "2x − 4 = 6 से 2x = 10, इसलिए x = 5।"),
    HomeQuickQuizQuestion("math_02", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "If the perimeter of a square is 52 cm, what is its area?", "यदि एक वर्ग का परिमाप 52 सेमी है, तो उसका क्षेत्रफल क्या होगा?", listOf("144 cm²", "169 cm²", "196 cm²", "225 cm²"), listOf("144 सेमी²", "169 सेमी²", "196 सेमी²", "225 सेमी²"), 1, "Side = 52 / 4 = 13 cm, so area = 13² = 169 cm².", "भुजा = 52 / 4 = 13 सेमी, अतः क्षेत्रफल = 13² = 169 सेमी²।"),
    HomeQuickQuizQuestion("math_03", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "What is the HCF (GCD) of 36 and 84?", "36 और 84 का महत्तम समापवर्तक (HCF) क्या है?", listOf("6", "12", "18", "24"), correctIndex = 1, explanationEn = "36 = 2² × 3² and 84 = 2² × 3 × 7, so HCF = 2² × 3 = 12.", explanationHi = "36 = 2² × 3² तथा 84 = 2² × 3 × 7, अतः HCF = 12।"),
    HomeQuickQuizQuestion("math_04", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "What is the LCM of 12, 15, and 20?", "12, 15 और 20 का लघुत्तम समापवर्त्य (LCM) क्या है?", listOf("30", "45", "60", "120"), correctIndex = 2, explanationEn = "60 is the smallest positive integer divisible by 12, 15, and 20.", explanationHi = "60 सबसे छोटी संख्या है जो 12, 15 और 20 से विभाज्य है।"),
    HomeQuickQuizQuestion("math_05", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "What is the value of tan 45° + cos 60°?", "tan 45° + cos 60° का मान क्या है?", listOf("1", "1.5", "2", "0.5"), correctIndex = 1, explanationEn = "tan 45° = 1 and cos 60° = 0.5, so 1 + 0.5 = 1.5.", explanationHi = "tan 45° = 1 और cos 60° = 0.5, इसलिए योग 1.5 है।"),
    HomeQuickQuizQuestion("math_06", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "What is the median of the data set: 14, 7, 22, 9, 18?", "डेटा 14, 7, 22, 9, 18 की माध्यिका (Median) क्या है?", listOf("9", "14", "18", "22"), correctIndex = 1, explanationEn = "Sorted values: 7, 9, 14, 18, 22. The middle value is 14.", explanationHi = "क्रमबद्ध मान: 7, 9, 14, 18, 22 में बीच की संख्या 14 है।"),
    HomeQuickQuizQuestion("math_07", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "If 2ˣ = 64, what is the value of x?", "यदि 2ˣ = 64 है, तो x का मान क्या होगा?", listOf("4", "5", "6", "8"), correctIndex = 2, explanationEn = "2⁶ = 64, so x = 6.", explanationHi = "2⁶ = 64 होता है, इसलिए x = 6।"),
    HomeQuickQuizQuestion("math_08", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "What is the sum of interior angles of a regular hexagon?", "एक सम षट्भुज के सभी आंतरिक कोणों का योग कितना होता है?", listOf("540°", "600°", "720°", "900°"), correctIndex = 2, explanationEn = "Sum = (n − 2) × 180° = (6 − 2) × 180° = 720°.", explanationHi = "योग = (6 − 2) × 180° = 720°।"),
    HomeQuickQuizQuestion("math_09", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "If sin θ = 3/5 for an acute angle θ, what is cos θ?", "यदि न्यूनकोण θ के लिए sin θ = 3/5 है, तो cos θ का मान क्या है?", listOf("4/5", "3/4", "5/4", "2/5"), correctIndex = 0, explanationEn = "Using sin²θ + cos²θ = 1, cos θ = √(1 − 9/25) = 4/5.", explanationHi = "sin²θ + cos²θ = 1 से cos θ = √(1 − 9/25) = 4/5।"),
    HomeQuickQuizQuestion("math_10", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "What is the discriminant (b² − 4ac) of x² − 6x + 9 = 0?", "समीकरण x² − 6x + 9 = 0 का विविक्तकर (b² − 4ac) क्या है?", listOf("36", "18", "0", "-9"), correctIndex = 2, explanationEn = "(-6)² − 4(1)(9) = 36 − 36 = 0, giving two equal real roots.", explanationHi = "(-6)² − 4(1)(9) = 0, अर्थात दो समान वास्तविक मूल।"),
    HomeQuickQuizQuestion("math_11", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "What is the 10th term of the arithmetic progression 4, 9, 14, 19, ...?", "समांतर श्रेणी 4, 9, 14, 19, ... का 10वाँ पद क्या है?", listOf("44", "49", "54", "59"), correctIndex = 1, explanationEn = "a₁₀ = a + 9d = 4 + 9(5) = 49.", explanationHi = "a₁₀ = a + 9d = 4 + 9 × 5 = 49।"),
    HomeQuickQuizQuestion("math_12", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "What is the slope of the line passing through (2, 3) and (6, 11)?", "बिंदु (2, 3) और (6, 11) से गुजरने वाली रेखा की ढाल (Slope) क्या है?", listOf("1", "2", "3", "4"), correctIndex = 1, explanationEn = "Slope m = (11 − 3) / (6 − 2) = 8 / 4 = 2.", explanationHi = "ढाल m = (11 − 3) / (6 − 2) = 8 / 4 = 2।"),
    HomeQuickQuizQuestion("math_13", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "A fair six-sided die is rolled once. What is the probability of getting a prime number?", "एक निष्पक्ष पासा फेंकने पर अभाज्य संख्या आने की प्रायिकता क्या है?", listOf("1/6", "1/3", "1/2", "2/3"), correctIndex = 2, explanationEn = "Prime numbers on a die are 2, 3, and 5 (3 out of 6) = 1/2.", explanationHi = "पासे पर अभाज्य संख्याएँ 2, 3, 5 हैं (3/6 = 1/2)।"),
    HomeQuickQuizQuestion("math_14", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "If f(x) = 2x² − 3x + 5, what is f(3)?", "यदि f(x) = 2x² − 3x + 5 है, तो f(3) का मान क्या है?", listOf("10", "12", "14", "16"), correctIndex = 2, explanationEn = "f(3) = 2(9) − 3(3) + 5 = 18 − 9 + 5 = 14.", explanationHi = "f(3) = 2(9) − 3(3) + 5 = 14।"),
    HomeQuickQuizQuestion("math_15", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "If a triangle has sides 5 cm, 12 cm, and 13 cm, what is its area?", "यदि एक त्रिभुज की भुजाएँ 5 सेमी, 12 सेमी और 13 सेमी हैं, तो क्षेत्रफल क्या है?", listOf("25 cm²", "30 cm²", "32.5 cm²", "60 cm²"), listOf("25 सेमी²", "30 सेमी²", "32.5 सेमी²", "60 सेमी²"), 1, "5-12-13 is a right triangle (5² + 12² = 13²), so Area = ½ × 5 × 12 = 30 cm².", "यह समकोण त्रिभुज है, अतः क्षेत्रफल = ½ × 5 × 12 = 30 सेमी²।"),
    HomeQuickQuizQuestion("math_16", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "What is the distance between points (1, 2) and (4, 6)?", "बिंदु (1, 2) और (4, 6) के बीच की दूरी क्या है?", listOf("3", "4", "5", "7"), correctIndex = 2, explanationEn = "√((4 − 1)² + (6 − 2)²) = √(9 + 16) = √25 = 5.", explanationHi = "√((4−1)² + (6−2)²) = √25 = 5।"),
    HomeQuickQuizQuestion("math_17", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "A circle has circumference 14π cm. What is its area?", "एक वृत्त की परिधि 14π सेमी है। इसका क्षेत्रफल क्या होगा?", listOf("28π cm²", "49π cm²", "98π cm²", "196π cm²"), listOf("28π सेमी²", "49π सेमी²", "98π सेमी²", "196π सेमी²"), 1, "2πr = 14π gives r = 7 cm, so Area = πr² = 49π cm².", "2πr = 14π से r = 7 सेमी, अतः क्षेत्रफल = πr² = 49π सेमी²।"),
    HomeQuickQuizQuestion("math_18", QuickQuizSubject.MATHEMATICS, QuizDifficulty.HARD, "If log₁₀(x) = 3, what is the value of x?", "यदि log₁₀(x) = 3 है, तो x का मान क्या है?", listOf("30", "100", "1000", "3000"), correctIndex = 2, explanationEn = "log₁₀(x) = 3 means x = 10³ = 1000.", explanationHi = "log₁₀(x) = 3 का अर्थ है x = 10³ = 1000।"),
    HomeQuickQuizQuestion("math_19", QuickQuizSubject.MATHEMATICS, QuizDifficulty.HARD, "What is the volume of a sphere with radius 3 cm (in terms of π)?", "3 सेमी त्रिज्या वाले गोले का आयतन (π के पदों में) क्या है?", listOf("18π cm³", "27π cm³", "36π cm³", "54π cm³"), listOf("18π सेमी³", "27π सेमी³", "36π सेमी³", "54π सेमी³"), 2, "V = (4/3)πr³ = (4/3)π(27) = 36π cm³.", "V = (4/3)πr³ = (4/3)π(27) = 36π सेमी³।"),
    HomeQuickQuizQuestion("math_20", QuickQuizSubject.MATHEMATICS, QuizDifficulty.HARD, "What is the derivative of f(x) = 5x³ − 4x + 7 with respect to x?", "f(x) = 5x³ − 4x + 7 का x के सापेक्ष अवकलज (Derivative) क्या है?", listOf("15x² − 4", "5x² − 4", "15x³ − 4", "15x² + 7"), correctIndex = 0, explanationEn = "By the power rule: d/dx(5x³ − 4x + 7) = 15x² − 4.", explanationHi = "घात नियम से d/dx(5x³ − 4x + 7) = 15x² − 4।"),
    HomeQuickQuizQuestion("math_21", QuickQuizSubject.MATHEMATICS, QuizDifficulty.HARD, "In how many distinct ways can 4 different books be arranged on a shelf?", "4 अलग-अलग किताबों को एक शेल्फ पर कितने तरीकों से सजाया जा सकता है?", listOf("12", "16", "24", "48"), correctIndex = 2, explanationEn = "4! = 4 × 3 × 2 × 1 = 24 permutations.", explanationHi = "4! = 4 × 3 × 2 × 1 = 24 तरीके।"),
    HomeQuickQuizQuestion("math_22", QuickQuizSubject.MATHEMATICS, QuizDifficulty.HARD, "What is the sum of the infinite geometric series 1 + 1/2 + 1/4 + 1/8 + ...?", "अनंत गुणोत्तर श्रेणी 1 + 1/2 + 1/4 + 1/8 + ... का योग क्या है?", listOf("1.5", "2", "2.5", "4"), correctIndex = 1, explanationEn = "S∞ = a / (1 − r) = 1 / (1 − 1/2) = 2.", explanationHi = "S∞ = a / (1 − r) = 1 / (1 − 1/2) = 2।"),
    HomeQuickQuizQuestion("math_23", QuickQuizSubject.MATHEMATICS, QuizDifficulty.HARD, "What is the remainder when x³ − 2x² + 5 is divided by (x − 2)?", "x³ − 2x² + 5 को (x − 2) से भाग देने पर शेषफल क्या बचेगा?", listOf("3", "5", "7", "9"), correctIndex = 1, explanationEn = "By Remainder Theorem, substitute x = 2: 2³ − 2(2²) + 5 = 5.", explanationHi = "शेषफल प्रमेय से x = 2 रखने पर: 8 − 8 + 5 = 5।"),

    // --- Physics (23) ---
    HomeQuickQuizQuestion("phys_01", QuickQuizSubject.PHYSICS, QuizDifficulty.EASY, "What is the SI unit of electrical resistance?", "विद्युत प्रतिरोध की SI इकाई क्या है?", listOf("Volt", "Ampere", "Ohm", "Watt"), listOf("वोल्ट", "एम्पीयर", "ओम", "वाट"), 2, "Resistance R = V / I is measured in Ohms (Ω).", "प्रतिरोध R = V / I को ओम (Ω) में मापा जाता है।"),
    HomeQuickQuizQuestion("phys_02", QuickQuizSubject.PHYSICS, QuizDifficulty.EASY, "What is the SI unit of mechanical power?", "यांत्रिक शक्ति (Power) की SI इकाई क्या है?", listOf("Joule", "Newton", "Watt", "Pascal"), listOf("जूल", "न्यूटन", "वाट", "पास्कल"), 2, "Power = Work / Time, measured in Watts (J/s).", "शक्ति = कार्य / समय, जिसे वाट (J/s) में मापा जाता है।"),
    HomeQuickQuizQuestion("phys_03", QuickQuizSubject.PHYSICS, QuizDifficulty.EASY, "Which law states that every action has an equal and opposite reaction?", "कौन-सा नियम कहता है कि प्रत्येक क्रिया की समान और विपरीत प्रतिक्रिया होती है?", listOf("Newton's First Law", "Newton's Second Law", "Newton's Third Law", "Hooke's Law"), listOf("न्यूटन का प्रथम नियम", "न्यूटन का द्वितीय नियम", "न्यूटन का तृतीय नियम", "हुक का नियम"), 2, "Newton's Third Law describes action-reaction force pairs.", "न्यूटन का तृतीय नियम क्रिया-प्रतिक्रिया बलों को बताता है।"),
    HomeQuickQuizQuestion("phys_04", QuickQuizSubject.PHYSICS, QuizDifficulty.EASY, "Which subatomic particle carries zero net electric charge?", "किस उप-परमाण्विक कण पर कोई विद्युत आवेश नहीं होता है?", listOf("Proton", "Electron", "Neutron", "Positron"), listOf("प्रोटॉन", "इलेक्ट्रॉन", "न्यूट्रॉन", "पॉज़िट्रॉन"), 2, "Neutrons are electrically neutral.", "न्यूट्रॉन विद्युत रूप से उदासीन (न्यूट्रल) होता है।"),
    HomeQuickQuizQuestion("phys_05", QuickQuizSubject.PHYSICS, QuizDifficulty.EASY, "Which device converts mechanical energy into electrical energy?", "कौन-सा उपकरण यांत्रिक ऊर्जा को विद्युत ऊर्जा में बदलता है?", listOf("Electric motor", "Transformer", "Generator", "Galvanometer"), listOf("विद्युत मोटर", "ट्रांसफॉर्मर", "जनरेटर", "गैल्वेनोमीटर"), 2, "A generator uses electromagnetic induction to produce electricity from motion.", "जनरेटर विद्युत चुंबकीय प्रेरण से यांत्रिक ऊर्जा को बिजली में बदलता है।"),
    HomeQuickQuizQuestion("phys_06", QuickQuizSubject.PHYSICS, QuizDifficulty.EASY, "What is the approximate speed of light in vacuum?", "निर्वात में प्रकाश की गति लगभग कितनी होती है?", listOf("3 × 10⁶ m/s", "3 × 10⁸ m/s", "3 × 10¹⁰ m/s", "1.5 × 10⁸ m/s"), correctIndex = 1, explanationEn = "Light travels in vacuum at c ≈ 3 × 10⁸ m/s.", explanationHi = "निर्वात में प्रकाश की चाल लगभग 3 × 10⁸ मीटर/सेकंड होती है।"),
    HomeQuickQuizQuestion("phys_07", QuickQuizSubject.PHYSICS, QuizDifficulty.EASY, "Pascal is the SI unit of which physical quantity?", "पास्कल किस भौतिक राशि की SI इकाई है?", listOf("Momentum", "Pressure", "Torque", "Capacitance"), listOf("संवेग", "दाब", "बल आघूर्ण", "धारिता"), 1, "Pressure = Force / Area, measured in Pascals (N/m²).", "दाब = बल / क्षेत्रफल, जिसे पास्कल (N/m²) में मापा जाता है।"),
    HomeQuickQuizQuestion("phys_08", QuickQuizSubject.PHYSICS, QuizDifficulty.EASY, "Which physical quantity is a vector (has both magnitude and direction)?", "निम्नलिखित में से कौन-सी राशि सदिश (Vector) है?", listOf("Speed", "Mass", "Displacement", "Temperature"), listOf("चाल", "द्रव्यमान", "विस्थापन", "तापमान"), 2, "Displacement includes direction, whereas speed, mass, and temperature are scalars.", "विस्थापन में परिमाण और दिशा दोनों होते हैं, अन्य अदिश राशियाँ हैं।"),
    HomeQuickQuizQuestion("phys_09", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "A car accelerates uniformly from rest at 4 m/s² for 5 seconds. What is its final velocity?", "एक कार विराम से 4 m/s² के त्वरण से 5 सेकंड चलती है। अंतिम वेग क्या होगा?", listOf("9 m/s", "15 m/s", "20 m/s", "25 m/s"), correctIndex = 2, explanationEn = "Using v = u + at: v = 0 + 4 × 5 = 20 m/s.", explanationHi = "v = u + at से v = 0 + 4 × 5 = 20 मीटर/सेकंड।"),
    HomeQuickQuizQuestion("phys_10", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "What is the kinetic energy of a 2 kg object moving at 6 m/s?", "6 m/s के वेग से चल रही 2 किग्रा वस्तु की गतिज ऊर्जा क्या होगी?", listOf("12 J", "18 J", "36 J", "72 J"), correctIndex = 2, explanationEn = "KE = ½mv² = ½ × 2 × 6² = 36 Joules.", explanationHi = "गतिज ऊर्जा = ½mv² = ½ × 2 × 36 = 36 जूल।"),
    HomeQuickQuizQuestion("phys_11", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "If a 12 V battery drives 3 A through a resistor, what is the resistance?", "यदि 12 V की बैटरी से 3 A धारा प्रवाहित हो, तो प्रतिरोध कितना होगा?", listOf("4 Ω", "9 Ω", "15 Ω", "36 Ω"), correctIndex = 0, explanationEn = "By Ohm's Law, R = V / I = 12 / 3 = 4 Ω.", explanationHi = "ओम के नियम से R = V / I = 12 / 3 = 4 Ω।"),
    HomeQuickQuizQuestion("phys_12", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "Which phenomenon explains why a straw looks bent in a glass of water?", "पानी के गिलास में रखा तिनका मुड़ा हुआ क्यों दिखाई देता है?", listOf("Reflection", "Refraction", "Diffraction", "Polarization"), listOf("परावर्तन", "अपवर्तन", "विवर्तन", "ध्रुवण"), 1, "Refraction bends light rays as they cross between water and air.", "प्रकाश के अपवर्तन के कारण तिनका मुड़ा हुआ दिखता है।"),
    HomeQuickQuizQuestion("phys_13", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "Which lens is diverging and used to correct myopia (nearsightedness)?", "निकट दृष्टि दोष (Myopia) को ठीक करने के लिए किस लेंस का उपयोग होता है?", listOf("Convex lens", "Concave lens", "Biconvex lens", "Planoconvex lens"), listOf("उत्तल लेंस", "अवतल लेंस", "द्वि-उत्तल लेंस", "समतलोत्तल लेंस"), 1, "A concave (diverging) lens focuses distant light onto the retina for myopia.", "अवतल लेंस अपसारी होता है और निकट दृष्टि दोष को दूर करता है।"),
    HomeQuickQuizQuestion("phys_14", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "If a wave has frequency 50 Hz and wavelength 4 m, what is its wave speed?", "यदि किसी तरंग की आवृत्ति 50 Hz और तरंगदैर्ध्य 4 मी है, तो तरंग चाल क्या है?", listOf("12.5 m/s", "54 m/s", "100 m/s", "200 m/s"), correctIndex = 3, explanationEn = "Wave speed v = f × λ = 50 × 4 = 200 m/s.", explanationHi = "तरंग वेग v = f × λ = 50 × 4 = 200 m/s।"),
    HomeQuickQuizQuestion("phys_15", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "How much work is done when a 20 N force moves an object 5 m along its direction?", "20 N का बल किसी वस्तु को अपनी दिशा में 5 मी विस्थापित करे तो कितना कार्य होगा?", listOf("4 J", "25 J", "100 J", "200 J"), correctIndex = 2, explanationEn = "Work W = F × d = 20 × 5 = 100 Joules.", explanationHi = "कार्य W = F × d = 20 × 5 = 100 जूल।"),
    HomeQuickQuizQuestion("phys_16", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "What is the momentum of a 4 kg object moving at 8 m/s?", "8 m/s से गतिमान 4 किग्रा वस्तु का संवेग (Momentum) क्या है?", listOf("2 kg·m/s", "12 kg·m/s", "32 kg·m/s", "64 kg·m/s"), correctIndex = 2, explanationEn = "Momentum p = m × v = 4 × 8 = 32 kg·m/s.", explanationHi = "संवेग p = m × v = 4 × 8 = 32 kg·m/s।"),
    HomeQuickQuizQuestion("phys_17", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "Sound waves traveling through air are classified as:", "वायु में संचरित होने वाली ध्वनि तरंगें किस प्रकार की होती हैं?", listOf("Transverse waves", "Electromagnetic waves", "Longitudinal waves", "Light waves"), listOf("अनुप्रस्थ तरंगें", "विद्युत चुंबकीय तरंगें", "अनुदैर्ध्य तरंगें", "प्रकाश तरंगें"), 2, "Sound propagates via compressions and rarefactions as longitudinal waves.", "वायु में ध्वनि संपीडन व विरलन के रूप में अनुदैर्ध्य तरंगों की तरह चलती है।"),
    HomeQuickQuizQuestion("phys_18", QuickQuizSubject.PHYSICS, QuizDifficulty.HARD, "Two resistors of 6 Ω and 3 Ω are connected in parallel. What is their equivalent resistance?", "6 Ω और 3 Ω के दो प्रतिरोध समानांतर क्रम में जुड़े हैं। तुल्य प्रतिरोध क्या होगा?", listOf("2 Ω", "4.5 Ω", "9 Ω", "18 Ω"), correctIndex = 0, explanationEn = "1/R = 1/6 + 1/3 = 3/6 = 1/2, so R = 2 Ω.", explanationHi = "1/R = 1/6 + 1/3 = 1/2, अतः तुल्य प्रतिरोध R = 2 Ω।"),
    HomeQuickQuizQuestion("phys_19", QuickQuizSubject.PHYSICS, QuizDifficulty.HARD, "What is the approximate escape velocity from Earth's surface?", "पृथ्वी की सतह से पलायन वेग (Escape Velocity) लगभग कितना होता है?", listOf("7.9 km/s", "9.8 km/s", "11.2 km/s", "15.6 km/s"), correctIndex = 2, explanationEn = "Earth's escape velocity is approximately 11.2 km/s.", explanationHi = "पृथ्वी का पलायन वेग लगभग 11.2 किमी/सेकंड होता है।"),
    HomeQuickQuizQuestion("phys_20", QuickQuizSubject.PHYSICS, QuizDifficulty.HARD, "Which electromagnetic waves have the shortest wavelength and highest frequency?", "किन विद्युत चुंबकीय तरंगों की तरंगदैर्ध्य सबसे कम और आवृत्ति सबसे अधिक होती है?", listOf("Radio waves", "Ultraviolet rays", "X-rays", "Gamma rays"), listOf("रेडियो तरंगें", "पराबैंगनी किरणें", "एक्स-रे", "गामा किरणें"), 3, "Gamma rays lie at the highest frequency and shortest wavelength end of the EM spectrum.", "गामा किरणों की आवृत्ति सर्वाधिक और तरंगदैर्ध्य सबसे कम होती है।"),
    HomeQuickQuizQuestion("phys_21", QuickQuizSubject.PHYSICS, QuizDifficulty.HARD, "What happens to gravitational force between two masses if distance is doubled?", "दो द्रव्यमानों के बीच की दूरी दोगुनी करने पर गुरुत्वाकर्षण बल कितना हो जाता है?", listOf("Becomes half", "Becomes one-fourth", "Doubles", "Quadruples"), listOf("आधा", "एक-चौथाई", "दोगुना", "चार गुना"), 1, "Gravitational force follows F ∝ 1/r², so doubling distance reduces it to 1/4.", "गुरुत्वाकर्षण बल दूरी के वर्ग के व्युत्क्रमानुपाती (1/r²) होता है, अतः एक-चौथाई।"),
    HomeQuickQuizQuestion("phys_22", QuickQuizSubject.PHYSICS, QuizDifficulty.HARD, "At what temperature do Celsius and Fahrenheit scales show the exact same reading?", "किस तापमान पर सेल्सियस और फ़ारेनहाइट पैमाने बराबर मान दिखाते हैं?", listOf("-32°", "-40°", "0°", "32°"), correctIndex = 1, explanationEn = "−40°C is equal to −40°F.", explanationHi = "−40° तापमान पर सेल्सियस और फ़ारेनहाइट दोनों समान होते हैं।"),
    HomeQuickQuizQuestion("phys_23", QuickQuizSubject.PHYSICS, QuizDifficulty.HARD, "What is the SI unit of magnetic flux?", "चुंबकीय फ्लक्स (Magnetic Flux) की SI इकाई क्या है?", listOf("Tesla", "Weber", "Henry", "Coulomb"), listOf("टेस्ला", "वेबर", "हेनरी", "कूलॉम"), 1, "Magnetic flux is measured in Webers (Wb); magnetic flux density is Tesla.", "चुंबकीय फ्लक्स की इकाई वेबर (Wb) होती है।"),

    // --- Chemistry (23) ---
    HomeQuickQuizQuestion("chem_01", QuickQuizSubject.CHEMISTRY, QuizDifficulty.EASY, "What is the pH value of pure neutral water at 25°C?", "25°C पर शुद्ध उदासीन जल का pH मान कितना होता है?", listOf("0", "5", "7", "14"), correctIndex = 2, explanationEn = "Neutral aqueous solutions have a pH of 7 at 25°C.", explanationHi = "25°C पर शुद्ध उदासीन जल का pH मान 7 होता है।"),
    HomeQuickQuizQuestion("chem_02", QuickQuizSubject.CHEMISTRY, QuizDifficulty.EASY, "What is the chemical symbol for Potassium?", "पोटैशियम (Potassium) का रासायनिक प्रतीक क्या है?", listOf("P", "Po", "Pt", "K"), correctIndex = 3, explanationEn = "K comes from Kalium, the Latin name for Potassium.", explanationHi = "K लैटिन शब्द 'Kalium' से लिया गया है।"),
    HomeQuickQuizQuestion("chem_03", QuickQuizSubject.CHEMISTRY, QuizDifficulty.EASY, "What is the atomic number of Carbon?", "कार्बन (Carbon) का परमाणु क्रमांक कितना होता है?", listOf("4", "6", "8", "12"), correctIndex = 1, explanationEn = "Carbon contains 6 protons in its nucleus, so its atomic number is 6.", explanationHi = "कार्बन के नाभिक में 6 प्रोटॉन होते हैं, अतः परमाणु क्रमांक 6 है।"),
    HomeQuickQuizQuestion("chem_04", QuickQuizSubject.CHEMISTRY, QuizDifficulty.EASY, "Which gas makes up approximately 78% of Earth's atmosphere?", "पृथ्वी के वायुमंडल में लगभग 78% भाग किस गैस का है?", listOf("Oxygen", "Carbon dioxide", "Nitrogen", "Argon"), listOf("ऑक्सीजन", "कार्बन डाइऑक्साइड", "नाइट्रोजन", "आर्गन"), 2, "Dry air is roughly 78% Nitrogen (N₂) and 21% Oxygen.", "वायुमंडल में लगभग 78% नाइट्रोजन और 21% ऑक्सीजन है।"),
    HomeQuickQuizQuestion("chem_05", QuickQuizSubject.CHEMISTRY, QuizDifficulty.EASY, "What color does blue litmus paper turn when dipped into an acid?", "नीला लिटमस पेपर अम्ल (Acid) में डुबोने पर किस रंग का हो जाता है?", listOf("Remains blue", "Turns red", "Turns green", "Turns colorless"), listOf("नीला रहता है", "लाल हो जाता है", "हरा हो जाता है", "रंगहीन हो जाता है"), 1, "Acids turn blue litmus paper red; bases turn red litmus blue.", "अम्ल नीले लिटमस पेपर को लाल कर देते हैं।"),
    HomeQuickQuizQuestion("chem_06", QuickQuizSubject.CHEMISTRY, QuizDifficulty.EASY, "Which metal is liquid at standard room temperature (25°C)?", "सामान्य कमरे के तापमान (25°C) पर कौन-सी धातु द्रव अवस्था में रहती है?", listOf("Sodium", "Mercury", "Lead", "Zinc"), listOf("सोडियम", "पारा (मर्करी)", "सीसा", "जिंक"), 1, "Mercury (Hg) melts at −38.8°C, making it liquid at room temperature.", "पारा (Hg) कमरे के तापमान पर द्रव अवस्था में पाया जाता है।"),
    HomeQuickQuizQuestion("chem_07", QuickQuizSubject.CHEMISTRY, QuizDifficulty.EASY, "Which acid is present in household vinegar?", "सिरके (Vinegar) में कौन-सा अम्ल पाया जाता है?", listOf("Citric acid", "Acetic acid", "Sulfuric acid", "Formic acid"), listOf("सिट्रिक अम्ल", "एसिटिक अम्ल", "सल्फ्यूरिक अम्ल", "फॉर्मिक अम्ल"), 1, "Vinegar is a dilute aqueous solution of acetic acid (CH₃COOH).", "सिरका एसिटिक अम्ल (CH₃COOH) का तनु विलयन होता है।"),
    HomeQuickQuizQuestion("chem_08", QuickQuizSubject.CHEMISTRY, QuizDifficulty.EASY, "Which allotrope of carbon is the hardest natural substance known?", "कार्बन का कौन-सा अपरूप सबसे कठोर प्राकृतिक पदार्थ है?", listOf("Graphite", "Coal", "Diamond", "Fullerene"), listOf("ग्रेफाइट", "कोयला", "हीरा", "फुलरीन"), 2, "Diamond's 3D tetrahedral covalent network makes it exceptionally hard.", "हीरे की त्रि-आयामी सहसंयोजक संरचना इसे अत्यंत कठोर बनाती है।"),
    HomeQuickQuizQuestion("chem_09", QuickQuizSubject.CHEMISTRY, QuizDifficulty.MEDIUM, "What is the chemical formula of baking soda (sodium bicarbonate)?", "बेकिंग सोडा (सोडियम बाइकार्बोनेट) का रासायनिक सूत्र क्या है?", listOf("Na₂CO₃", "NaHCO₃", "NaOH", "NaCl"), correctIndex = 1, explanationEn = "Sodium bicarbonate has the chemical formula NaHCO₃.", explanationHi = "सोडियम बाइकार्बोनेट का रासायनिक सूत्र NaHCO₃ है।"),
    HomeQuickQuizQuestion("chem_10", QuickQuizSubject.CHEMISTRY, QuizDifficulty.MEDIUM, "Which bond forms by transfer of electrons from a metal to a non-metal?", "धातु से अधातु में इलेक्ट्रॉन के स्थानांतरण से कौन-सा बंध बनता है?", listOf("Covalent bond", "Ionic bond", "Hydrogen bond", "Metallic bond"), listOf("सहसंयोजक बंध", "आयनिक बंध", "हाइड्रोजन बंध", "धात्विक बंध"), 1, "Electron transfer creates oppositely charged ions held by an ionic bond.", "इलेक्ट्रॉन स्थानांतरण से विपरीत आवेश वाले आयन बनते हैं, जो आयनिक बंध बनाते हैं।"),
    HomeQuickQuizQuestion("chem_11", QuickQuizSubject.CHEMISTRY, QuizDifficulty.MEDIUM, "In the modern periodic table, elements are arranged by increasing:", "आधुनिक आवर्त सारणी में तत्वों को किसके बढ़ते क्रम में रखा गया है?", listOf("Atomic mass", "Neutron count", "Atomic number", "Density"), listOf("परमाणु भार", "न्यूट्रॉन संख्या", "परमाणु क्रमांक", "घनत्व"), 2, "The modern periodic table orders elements by atomic number (proton count).", "आधुनिक आवर्त सारणी परमाणु क्रमांक (प्रोटॉन संख्या) पर आधारित है।"),
    HomeQuickQuizQuestion("chem_12", QuickQuizSubject.CHEMISTRY, QuizDifficulty.MEDIUM, "What is the molar mass of water (H₂O)? (H = 1, O = 16 g/mol)", "जल (H₂O) का मोलर द्रव्यमान कितना है? (H = 1, O = 16)", listOf("17 g/mol", "18 g/mol", "20 g/mol", "32 g/mol"), correctIndex = 1, explanationEn = "2(1) + 16 = 18 g/mol.", explanationHi = "2(1) + 16 = 18 ग्राम/मोल।"),
    HomeQuickQuizQuestion("chem_13", QuickQuizSubject.CHEMISTRY, QuizDifficulty.MEDIUM, "Which noble gas glows bright orange-red in discharge tubes?", "कौन-सी अक्रिय गैस डिस्चार्ज ट्यूब में नारंगी-लाल चमक उत्पन्न करती है?", listOf("Helium", "Neon", "Argon", "Krypton"), listOf("हीलियम", "निऑन", "आर्गन", "क्रिप्टन"), 1, "Neon emits a vivid reddish-orange glow when electrically excited.", "निऑन गैस विद्युत प्रवाह पर चमकदार नारंगी-लाल प्रकाश देती है।"),
    HomeQuickQuizQuestion("chem_14", QuickQuizSubject.CHEMISTRY, QuizDifficulty.MEDIUM, "Oxidation is chemically defined as:", "ऑक्सीकरण (Oxidation) की रासायनिक परिभाषा क्या है?", listOf("Gain of electrons", "Loss of electrons", "Gain of protons", "Loss of neutrons"), listOf("इलेक्ट्रॉन ग्रहण करना", "इलेक्ट्रॉन का त्याग करना", "प्रोटॉन ग्रहण करना", "न्यूट्रॉन का त्याग"), 1, "OIL RIG: Oxidation Is Loss of electrons; Reduction Is Gain.", "इलेक्ट्रॉन का त्याग करना ऑक्सीकरण कहलाता है।"),
    HomeQuickQuizQuestion("chem_15", QuickQuizSubject.CHEMISTRY, QuizDifficulty.MEDIUM, "Brass is an alloy primarily composed of Copper and:", "पीतल (Brass) मुख्य रूप से तांबा और किस धातु की मिश्रधातु है?", listOf("Tin", "Zinc", "Nickel", "Iron"), listOf("टिन", "जस्ता (जिंक)", "निकेल", "लोहा"), 1, "Brass is Copper + Zinc, whereas Bronze is Copper + Tin.", "पीतल तांबा व जस्ता (Cu + Zn) से बनता है, जबकि कांसा Cu + Sn से।"),
    HomeQuickQuizQuestion("chem_16", QuickQuizSubject.CHEMISTRY, QuizDifficulty.MEDIUM, "What is the common rock name for Calcium Carbonate (CaCO₃)?", "कैल्शियम कार्बोनेट (CaCO₃) का सामान्य नाम क्या है?", listOf("Quicklime", "Slaked lime", "Limestone", "Gypsum"), listOf("बिना बुझा चूना", "बुझा हुआ चूना", "चूना पत्थर", "जिप्सम"), 2, "CaCO₃ occurs naturally as limestone, chalk, and marble.", "CaCO₃ को चूना पत्थर (Limestone) या संगमरमर के रूप में जाना जाता है।"),
    HomeQuickQuizQuestion("chem_17", QuickQuizSubject.CHEMISTRY, QuizDifficulty.MEDIUM, "Which subatomic particle determines the chemical identity of an element?", "किसी तत्व की रासायनिक पहचान किस कण की संख्या से तय होती है?", listOf("Proton", "Neutron", "Photon", "Alpha particle"), listOf("प्रोटॉन", "न्यूट्रॉन", "फोटॉन", "अल्फा कण"), 0, "The atomic number Z (number of protons) uniquely identifies each element.", "प्रोटॉन की संख्या (परमाणु क्रमांक Z) किसी तत्व की पहचान तय करती है।"),
    HomeQuickQuizQuestion("chem_18", QuickQuizSubject.CHEMISTRY, QuizDifficulty.HARD, "Avogadro's constant (particles in 1 mole) is approximately:", "आवोगाद्रो स्थिरांक (1 मोल में कणों की संख्या) लगभग कितना है?", listOf("6.022 × 10²⁰", "6.022 × 10²³", "3.00 × 10⁸", "9.81 × 10²"), correctIndex = 1, explanationEn = "One mole contains 6.022 × 10²³ elementary entities.", explanationHi = "एक मोल में 6.022 × 10²³ कण होते हैं।"),
    HomeQuickQuizQuestion("chem_19", QuickQuizSubject.CHEMISTRY, QuizDifficulty.HARD, "What is the general formula of saturated alkanes?", "संतृप्त एल्केन (Alkanes) का सामान्य सूत्र क्या है?", listOf("CₙH₂ₙ", "CₙH₂ₙ₊₂", "CₙH₂ₙ₋₂", "CₙHₙ"), correctIndex = 1, explanationEn = "Alkanes follow CₙH₂ₙ₊₂ (for example, CH₄ and C₂H₆).", explanationHi = "एल्केन श्रेणी का सामान्य सूत्र CₙH₂ₙ₊₂ होता है।"),
    HomeQuickQuizQuestion("chem_20", QuickQuizSubject.CHEMISTRY, QuizDifficulty.HARD, "Which halogen is a dark red-brown liquid at room temperature?", "कमरे के तापमान पर कौन-सा हैलोजन गहरे लाल-भूरे रंग का द्रव है?", listOf("Fluorine", "Chlorine", "Bromine", "Iodine"), listOf("फ्लोरीन", "क्लोरीन", "ब्रोमीन", "आयोडीन"), 2, "Bromine (Br₂) is the only non-metal that is liquid at room temperature.", "ब्रोमीन (Br₂) एकमात्र अधातु है जो कमरे के तापमान पर द्रव है।"),
    HomeQuickQuizQuestion("chem_21", QuickQuizSubject.CHEMISTRY, QuizDifficulty.HARD, "According to Boyle's Law, at constant temperature, gas pressure is:", "बॉयल के नियम के अनुसार, स्थिर तापमान पर गैस का दाब होता है:", listOf("Directly proportional to volume", "Inversely proportional to volume", "Independent of volume", "Equal to temperature"), listOf("आयतन के समानुपाती", "आयतन के व्युत्क्रमानुपाती", "आयतन से स्वतंत्र", "तापमान के बराबर"), 1, "P₁V₁ = P₂V₂ shows pressure varies inversely with volume at constant T.", "स्थिर तापमान पर दाब, आयतन के व्युत्क्रमानुपाती (P ∝ 1/V) होता है।"),
    HomeQuickQuizQuestion("chem_22", QuickQuizSubject.CHEMISTRY, QuizDifficulty.HARD, "Which element has the highest electronegativity on the Pauling scale?", "पॉलिंग पैमाने पर किस तत्व की विद्युत ऋणात्मकता सबसे अधिक होती है?", listOf("Oxygen", "Chlorine", "Nitrogen", "Fluorine"), listOf("ऑक्सीजन", "क्लोरीन", "नाइट्रोजन", "फ्लोरीन"), 3, "Fluorine (EN ≈ 3.98) is the most electronegative element.", "फ्लोरीन (F) सर्वाधिक विद्युत ऋणात्मक तत्व है।"),
    HomeQuickQuizQuestion("chem_23", QuickQuizSubject.CHEMISTRY, QuizDifficulty.HARD, "How does a positive catalyst speed up a chemical reaction?", "एक धनात्मक उत्प्रेरक (Catalyst) रासायनिक अभिक्रिया की दर कैसे बढ़ाता है?", listOf("Increases activation energy", "Lowers activation energy", "Doubles equilibrium constant", "Raises reaction enthalpy"), listOf("सक्रियण ऊर्जा बढ़ाता है", "सक्रियण ऊर्जा कम करता है", "साम्य स्थिरांक दोगुना करता है", "एन्थैल्पी बढ़ाता है"), 1, "A catalyst provides an alternative pathway with lower activation energy.", "उत्प्रेरक कम सक्रियण ऊर्जा वाला वैकल्पिक मार्ग प्रदान करता है।"),

    // --- Biology (23) ---
    HomeQuickQuizQuestion("bio_01", QuickQuizSubject.BIOLOGY, QuizDifficulty.EASY, "Which organelle is known as the powerhouse of the cell?", "किस कोशिकांग को कोशिका का 'पावरहाउस' कहा जाता है?", listOf("Ribosome", "Nucleus", "Mitochondria", "Golgi apparatus"), listOf("राइबोसोम", "केंद्रक (न्यूक्लियस)", "माइटोकॉन्ड्रिया", "गॉल्जीकाय"), 2, "Mitochondria generate ATP energy through cellular respiration.", "माइटोकॉन्ड्रिया कोशिकीय श्वसन द्वारा ATP ऊर्जा उत्पन्न करते हैं।"),
    HomeQuickQuizQuestion("bio_02", QuickQuizSubject.BIOLOGY, QuizDifficulty.EASY, "Which gas is released during photosynthesis in green plants?", "हरे पौधों में प्रकाश संश्लेषण के दौरान कौन-सी गैस निकलती है?", listOf("Nitrogen", "Oxygen", "Carbon monoxide", "Methane"), listOf("नाइट्रोजन", "ऑक्सीजन", "कार्बन मोनोऑक्साइड", "मीथेन"), 1, "Plants convert CO₂ and water into glucose and release O₂.", "पौधे CO₂ और जल से ग्लूकोज़ बनाते हैं तथा ऑक्सीजन छोड़ते हैं।"),
    HomeQuickQuizQuestion("bio_03", QuickQuizSubject.BIOLOGY, QuizDifficulty.EASY, "What is the primary function of red blood cells (erythrocytes)?", "लाल रक्त कणिकाओं (RBC) का मुख्य कार्य क्या है?", listOf("Blood clotting", "Fighting infection", "Transporting oxygen", "Producing insulin"), listOf("रक्त का थक्का जमाना", "संक्रमण से लड़ना", "ऑक्सीजन का परिवहन", "इंसुलिन बनाना"), 2, "Hemoglobin inside RBCs binds and carries oxygen to body tissues.", "RBC में मौजूद हीमोग्लोबिन शरीर के ऊतकों तक ऑक्सीजन ले जाता है।"),
    HomeQuickQuizQuestion("bio_04", QuickQuizSubject.BIOLOGY, QuizDifficulty.EASY, "Which vitamin is synthesized in human skin upon exposure to sunlight?", "सूर्य के प्रकाश में मानव त्वचा में कौन-सा विटामिन बनता है?", listOf("Vitamin A", "Vitamin C", "Vitamin D", "Vitamin K"), listOf("विटामिन A", "विटामिन C", "विटामिन D", "विटामिन K"), 2, "UV-B sunlight triggers Vitamin D synthesis in human skin.", "सूर्य की UV-B किरणें त्वचा में विटामिन D के संश्लेषण को सक्रिय करती हैं।"),
    HomeQuickQuizQuestion("bio_05", QuickQuizSubject.BIOLOGY, QuizDifficulty.EASY, "What is the basic filtration unit of the human kidney?", "मानव गुर्दे (Kidney) की मूल निस्पंदन इकाई क्या है?", listOf("Neuron", "Nephron", "Alveolus", "Sarcomere"), listOf("न्यूरॉन", "नेफ्रॉन", "एल्वियोलस", "सार्कोमियर"), 1, "Nephrons filter blood and regulate water and electrolytes to form urine.", "नेफ्रॉन रक्त को छानते हैं और मूत्र निर्माण में सहायक होते हैं।"),
    HomeQuickQuizQuestion("bio_06", QuickQuizSubject.BIOLOGY, QuizDifficulty.EASY, "Which blood group is the universal red-cell donor?", "कौन-सा रक्त समूह सर्वदाता (Universal Donor) कहलाता है?", listOf("AB positive", "O negative", "A positive", "B negative"), listOf("AB पॉज़िटिव", "O नेगेटिव", "A पॉज़िटिव", "B नेगेटिव"), 1, "O negative red cells lack A, B, and Rh antigens.", "O नेगेटिव रक्त में A, B और Rh एंटीजन नहीं होते।"),
    HomeQuickQuizQuestion("bio_07", QuickQuizSubject.BIOLOGY, QuizDifficulty.EASY, "In plant cells, what rigid outer layer surrounds the cell membrane?", "पादप कोशिकाओं में कोशिका झिल्ली के बाहर कौन-सी कठोर परत होती है?", listOf("Nuclear envelope", "Cellulose cell wall", "Mitochondrial matrix", "Centriole"), listOf("केंद्रक झिल्ली", "सेल्युलोज़ कोशिका भित्ति", "माइटोकॉन्ड्रियल मैट्रिक्स", "सेंट्रीओल"), 1, "Plant cell walls are composed primarily of cellulose fibers.", "पादप कोशिका भित्ति मुख्य रूप से सेल्युलोज़ से बनी होती है।"),
    HomeQuickQuizQuestion("bio_08", QuickQuizSubject.BIOLOGY, QuizDifficulty.EASY, "Which hormone lowers blood glucose by promoting cellular uptake?", "कौन-सा हार्मोन रक्त में शर्करा (ग्लूकोज़) के स्तर को कम करता है?", listOf("Adrenaline", "Insulin", "Thyroxine", "Melatonin"), listOf("एड्रेनालिन", "इंसुलिन", "थायरॉक्सिन", "मेलाटोनिन"), 1, "Secreted by pancreatic beta cells, insulin regulates blood sugar.", "अग्न्याशय द्वारा स्रावित इंसुलिन रक्त शर्करा को नियंत्रित करता है।"),
    HomeQuickQuizQuestion("bio_09", QuickQuizSubject.BIOLOGY, QuizDifficulty.MEDIUM, "How many chromosomes are present in a normal human somatic cell?", "एक सामान्य मानव कायिक कोशिका में कितने गुणसूत्र होते हैं?", listOf("23", "44", "46", "48"), correctIndex = 2, explanationEn = "Human somatic cells are diploid with 23 pairs = 46 chromosomes.", explanationHi = "मानव कायिक कोशिकाओं में 23 जोड़े अर्थात 46 गुणसूत्र होते हैं।"),
    HomeQuickQuizQuestion("bio_10", QuickQuizSubject.BIOLOGY, QuizDifficulty.MEDIUM, "Which organelle is responsible for protein synthesis in cells?", "कोशिकाओं में प्रोटीन संश्लेषण के लिए कौन-सा कोशिकांग उत्तरदायी है?", listOf("Lysosome", "Ribosome", "Vacuole", "Peroxisome"), listOf("लाइसोसोम", "राइबोसोम", "रिक्तिका", "परॉक्सीसोम"), 1, "Ribosomes translate mRNA transcripts into polypeptide chains.", "राइबोसोम mRNA से पॉलीपेप्टाइड श्रृंखला (प्रोटीन) बनाते हैं।"),
    HomeQuickQuizQuestion("bio_11", QuickQuizSubject.BIOLOGY, QuizDifficulty.MEDIUM, "Which vascular plant tissue transports water upward from roots to leaves?", "कौन-सा पादप ऊतक जड़ों से पत्तियों तक जल का संवहन करता है?", listOf("Phloem", "Xylem", "Cambium", "Parenchyma"), listOf("फ्लोएम", "जाइलम", "कैम्बियम", "पैरेन्काइमा"), 1, "Xylem conducts water and minerals; phloem transports sugars.", "जाइलम जल और खनिज ले जाता है; फ्लोएम भोजन का संवहन करता है।"),
    HomeQuickQuizQuestion("bio_12", QuickQuizSubject.BIOLOGY, QuizDifficulty.MEDIUM, "Which part of the human brain coordinates balance and posture?", "मानव मस्तिष्क का कौन-सा भाग शरीर का संतुलन व मुद्रा नियंत्रित करता है?", listOf("Medulla oblongata", "Cerebellum", "Hypothalamus", "Amygdala"), listOf("मेडुला ऑब्लांगेटा", "अनुमस्तिष्क (सेरीबेलम)", "हाइपोथैलेमस", "एमीग्डाला"), 1, "The cerebellum coordinates balance and smooth voluntary motor control.", "सेरीबेलम (अनुमस्तिष्क) शरीर के संतुलन और ऐच्छिक गतियों का समन्वय करता है।"),
    HomeQuickQuizQuestion("bio_13", QuickQuizSubject.BIOLOGY, QuizDifficulty.MEDIUM, "Deficiency of Vitamin C leads to which disease?", "विटामिन C की कमी से कौन-सा रोग होता है?", listOf("Rickets", "Scurvy", "Beriberi", "Goiter"), listOf("रिकेट्स", "स्कर्वी", "बेरी-बेरी", "घेंघा"), 1, "Vitamin C is required for collagen synthesis; lack of it causes scurvy.", "विटामिन C की कमी से मसूड़ों से खून आने वाला स्कर्वी रोग होता है।"),
    HomeQuickQuizQuestion("bio_14", QuickQuizSubject.BIOLOGY, QuizDifficulty.MEDIUM, "Which nitrogenous base is present in RNA but NOT in DNA?", "कौन-सा नाइट्रोजनी क्षार RNA में होता है लेकिन DNA में नहीं?", listOf("Adenine", "Guanine", "Uracil", "Cytosine"), listOf("एडेनिन", "ग्वानिन", "यूरेसिल", "साइटोसिन"), 2, "RNA contains Uracil (U) instead of Thymine (T).", "RNA में थायमिन (T) के स्थान पर यूरेसिल (U) होता है।"),
    HomeQuickQuizQuestion("bio_15", QuickQuizSubject.BIOLOGY, QuizDifficulty.MEDIUM, "Where does gas exchange between air and blood occur inside human lungs?", "मानव फेफड़ों में हवा और रक्त के बीच गैसों का आदान-प्रदान कहाँ होता है?", listOf("Bronchi", "Trachea", "Alveoli", "Larynx"), listOf("श्वसनी (ब्रोंकाई)", "श्वास नली", "वायुकोष (एल्वियोली)", "स्वरयंत्र"), 2, "Thin-walled alveoli enable rapid O₂ and CO₂ exchange with capillaries.", "पतली भित्ति वाले एल्वियोली (वायुकोष) में O₂ व CO₂ का विनिमय होता है।"),
    HomeQuickQuizQuestion("bio_16", QuickQuizSubject.BIOLOGY, QuizDifficulty.MEDIUM, "Which enzyme in human saliva starts breaking down starch?", "मानव लार में कौन-सा एंजाइम स्टार्च का पाचन शुरू करता है?", listOf("Pepsin", "Lipase", "Salivary amylase", "Trypsin"), listOf("पेप्सिन", "लाइपेज", "लार एमाइलेज़ (टायलिन)", "ट्रिप्सिन"), 2, "Salivary amylase hydrolyzes starch into maltose.", "लार एमाइलेज़ स्टार्च को माल्टोज़ में तोड़ता है।"),
    HomeQuickQuizQuestion("bio_17", QuickQuizSubject.BIOLOGY, QuizDifficulty.MEDIUM, "Which is the largest internal organ in the human body?", "मानव शरीर का सबसे बड़ा आंतरिक अंग कौन-सा है?", listOf("Heart", "Liver", "Pancreas", "Spleen"), listOf("हृदय", "यकृत (लिवर)", "अग्न्याशय", "प्लीहा"), 1, "The liver is the largest internal organ, performing metabolism and detoxification.", "यकृत (लिवर) शरीर का सबसे बड़ा आंतरिक अंग है।"),
    HomeQuickQuizQuestion("bio_18", QuickQuizSubject.BIOLOGY, QuizDifficulty.HARD, "Which type of cell division produces four haploid gametes?", "किस प्रकार का कोशिका विभाजन चार अगुणित (Haploid) युग्मक बनाता है?", listOf("Mitosis", "Meiosis", "Binary fission", "Budding"), listOf("समसूत्री (माइटोसिस)", "अर्धसूत्री (मियोसिस)", "द्विखंडन", "मुकुलन"), 1, "Meiosis halves chromosome count from 2n to n for sexual reproduction.", "अर्धसूत्री विभाजन (मियोसिस) में गुणसूत्र संख्या आधी होकर चार युग्मक बनते हैं।"),
    HomeQuickQuizQuestion("bio_19", QuickQuizSubject.BIOLOGY, QuizDifficulty.HARD, "Which mineral is essential for thyroid hormone production?", "थायरॉइड हार्मोन के निर्माण के लिए कौन-सा खनिज आवश्यक है?", listOf("Iron", "Calcium", "Iodine", "Magnesium"), listOf("लोहा", "कैल्शियम", "आयोडीन", "मैग्नीशियम"), 2, "The thyroid gland needs iodine to synthesize thyroxine (T4) and T3.", "थायरॉइड ग्रंथि को थायरॉक्सिन बनाने के लिए आयोडीन आवश्यक होता है।"),
    HomeQuickQuizQuestion("bio_20", QuickQuizSubject.BIOLOGY, QuizDifficulty.HARD, "Tiny pores on leaf surfaces that regulate gas exchange and transpiration are called:", "पत्तियों की सतह पर गैस विनिमय व वाष्पोत्सर्जन करने वाले सूक्ष्म छिद्र क्या कहलाते हैं?", listOf("Lenticels", "Stomata", "Xylem pits", "Thylakoids"), listOf("वातरंध्र", "रंध्र (स्टोमेटा)", "जाइलम पिट्स", "थायलाकोइड"), 1, "Stomata open and close via guard cells to exchange gases and water vapor.", "रंध्र (Stomata) रक्षक कोशिकाओं की मदद से गैस व जलवाष्प का आदान-प्रदान करते हैं।"),
    HomeQuickQuizQuestion("bio_21", QuickQuizSubject.BIOLOGY, QuizDifficulty.HARD, "Which blood components help stop bleeding by forming clots at injury sites?", "रक्त का कौन-सा घटक चोट लगने पर थक्का जमाकर रक्तस्राव रोकता है?", listOf("Platelets", "Eosinophils", "Basophils", "Lymphocytes"), listOf("प्लेटलेट्स", "इओसिनोफिल्स", "बेसोफिल्स", "लिम्फोसाइट्स"), 0, "Platelets (thrombocytes) aggregate and initiate fibrin clotting.", "प्लेटलेट्स (बिम्बाणु) फाइब्रिन जाल बनाकर रक्त का थक्का जमाते हैं।"),
    HomeQuickQuizQuestion("bio_22", QuickQuizSubject.BIOLOGY, QuizDifficulty.HARD, "Who is regarded as the Father of Modern Genetics?", "आधुनिक आनुवंशिकी (Genetics) का जनक किसे माना जाता है?", listOf("Charles Darwin", "Gregor Mendel", "Louis Pasteur", "Alexander Fleming"), listOf("चार्ल्स डार्विन", "ग्रेगर मेंडल", "लुई पास्चर", "अलेक्जेंडर फ्लेमिंग"), 1, "Gregor Mendel discovered the laws of inheritance through pea plant crosses.", "ग्रेगर मेंडल ने मटर के पौधों पर प्रयोग कर वंशागति के नियम दिए।"),
    HomeQuickQuizQuestion("bio_23", QuickQuizSubject.BIOLOGY, QuizDifficulty.HARD, "Which heart chamber pumps oxygenated blood out through the aorta?", "हृदय का कौन-सा कक्ष महाधमनी (Aorta) के माध्यम से शुद्ध रक्त पंप करता है?", listOf("Right atrium", "Right ventricle", "Left atrium", "Left ventricle"), listOf("दायाँ अलिंद", "दायाँ निलय", "बायाँ अलिंद", "बायाँ निलय"), 3, "The muscular left ventricle powers systemic circulation via the aorta.", "बायाँ निलय महाधमनी द्वारा पूरे शरीर में ऑक्सीजन युक्त रक्त पंप करता है।"),

    // --- English (23) ---
    HomeQuickQuizQuestion("eng_01", QuickQuizSubject.ENGLISH, QuizDifficulty.EASY, "Choose the closest synonym for 'Benevolent':", "'Benevolent' शब्द का सबसे निकटतम समानार्थी (Synonym) चुनें:", listOf("Cruel", "Kind-hearted", "Careless", "Stubborn"), correctIndex = 1, explanationEn = "Benevolent means well-meaning and kind-hearted.", explanationHi = "'Benevolent' का अर्थ दयालु या परोपकारी (Kind-hearted) होता है।"),
    HomeQuickQuizQuestion("eng_02", QuickQuizSubject.ENGLISH, QuizDifficulty.EASY, "Choose the correct antonym for 'Ephemeral':", "'Ephemeral' (क्षणभंगुर) का सही विलोम (Antonym) चुनें:", listOf("Temporary", "Permanent", "Fragile", "Rapid"), correctIndex = 1, explanationEn = "Ephemeral means short-lived; its opposite is permanent.", explanationHi = "'Ephemeral' का अर्थ अल्पकालिक है, इसलिए इसका विलोम 'Permanent' है।"),
    HomeQuickQuizQuestion("eng_03", QuickQuizSubject.ENGLISH, QuizDifficulty.EASY, "Identify the correctly spelled word:", "सही वर्तनी (Spelling) वाला शब्द पहचानें:", listOf("Accomodate", "Acommodate", "Accommodate", "Accommadate"), correctIndex = 2, explanationEn = "'Accommodate' is spelled with double 'c' and double 'm'.", explanationHi = "'Accommodate' में दो 'c' और दो 'm' आते हैं।"),
    HomeQuickQuizQuestion("eng_04", QuickQuizSubject.ENGLISH, QuizDifficulty.EASY, "Fill in the blank: 'Neither the teacher nor the students ___ present today.'", "रिक्त स्थान भरें: 'Neither the teacher nor the students ___ present today.'", listOf("was", "is", "were", "has been"), correctIndex = 2, explanationEn = "With 'neither...nor', the verb agrees with the nearer noun ('students' → 'were').", explanationHi = "'neither...nor' में क्रिया निकटतम संज्ञा ('students') के अनुसार 'were' होगी।"),
    HomeQuickQuizQuestion("eng_05", QuickQuizSubject.ENGLISH, QuizDifficulty.EASY, "What does the idiom 'burn the midnight oil' mean?", "मुहावरे 'burn the midnight oil' का क्या अर्थ है?", listOf("Waste fuel", "Work or study late into the night", "Start an argument", "Give up early"), listOf("ईंधन बर्बाद करना", "देर रात तक मेहनत/पढ़ाई करना", "झगड़ा शुरू करना", "जल्दी हार मान लेना"), 1, "It means staying up late to study or work.", "इसका अर्थ देर रात तक जागकर अध्ययन या काम करना है।"),
    HomeQuickQuizQuestion("eng_06", QuickQuizSubject.ENGLISH, QuizDifficulty.EASY, "Choose the right preposition: 'He has been living in Delhi ___ 2019.'", "सही Preposition चुनें: 'He has been living in Delhi ___ 2019.'", listOf("for", "since", "from", "by"), correctIndex = 1, explanationEn = "Use 'since' for a specific starting point in time such as 2019.", explanationHi = "निश्चित प्रारंभिक समय (जैसे 2019) के लिए 'since' का प्रयोग होता है।"),
    HomeQuickQuizQuestion("eng_07", QuickQuizSubject.ENGLISH, QuizDifficulty.EASY, "Choose the correct article: 'He is ___ honest officer.'", "सही Article चुनें: 'He is ___ honest officer.'", listOf("a", "an", "the", "no article"), correctIndex = 1, explanationEn = "'Honest' begins with a silent 'h' and vowel sound, so 'an' is used.", explanationHi = "'Honest' का उच्चारण स्वर ध्वनि ('ऑ') से होता है, अतः 'an' लगेगा।"),
    HomeQuickQuizQuestion("eng_08", QuickQuizSubject.ENGLISH, QuizDifficulty.EASY, "Fill in the blank: 'She prefers tea ___ coffee.'", "रिक्त स्थान भरें: 'She prefers tea ___ coffee.'", listOf("than", "over", "to", "from"), correctIndex = 2, explanationEn = "The verb 'prefer' takes the preposition 'to' when comparing two nouns.", explanationHi = "'prefer' के साथ तुलना करने के लिए 'to' का प्रयोग होता है।"),
    HomeQuickQuizQuestion("eng_09", QuickQuizSubject.ENGLISH, QuizDifficulty.MEDIUM, "Convert to passive voice: 'She wrote a brilliant essay.'", "Passive Voice में बदलें: 'She wrote a brilliant essay.'", listOf("A brilliant essay is written by her.", "A brilliant essay was written by her.", "A brilliant essay had written by her.", "She was writing a brilliant essay."), correctIndex = 1, explanationEn = "Simple past active 'wrote' becomes 'was written' in passive voice.", explanationHi = "Past Indefinite ('wrote') का Passive रूप 'was written' होता है।"),
    HomeQuickQuizQuestion("eng_10", QuickQuizSubject.ENGLISH, QuizDifficulty.MEDIUM, "Which figure of speech is used in 'The wind whispered through the trees'?", "'The wind whispered through the trees' में कौन-सा अलंकार (Figure of speech) है?", listOf("Simile", "Metaphor", "Personification", "Hyperbole"), listOf("Simile (उपमा)", "Metaphor (रूपक)", "Personification (मानवीकरण)", "Hyperbole (अतिशयोक्ति)"), 2, "Giving human traits ('whispered') to wind is personification.", "निर्जीव हवा को मानवीय गुण ('फुसफुसाना') देना मानवीकरण अलंकार है।"),
    HomeQuickQuizQuestion("eng_11", QuickQuizSubject.ENGLISH, QuizDifficulty.MEDIUM, "Choose the one-word substitution for 'a person who loves books':", "'पुस्तकों से प्रेम करने वाले व्यक्ति' के लिए एक शब्द चुनें:", listOf("Philanthropist", "Bibliophile", "Polyglot", "Cartographer"), correctIndex = 1, explanationEn = "A bibliophile is a lover or collector of books.", explanationHi = "'Bibliophile' का अर्थ पुस्तक-प्रेमी होता है।"),
    HomeQuickQuizQuestion("eng_12", QuickQuizSubject.ENGLISH, QuizDifficulty.MEDIUM, "Select the grammatically correct sentence:", "व्याकरण की दृष्टि से सही वाक्य चुनें:", listOf("Each of the boys have a pen.", "Each of the boys has a pen.", "Each of the boy has a pen.", "Each of the boys are having a pen."), correctIndex = 1, explanationEn = "'Each' is singular and requires the singular verb 'has'.", explanationHi = "'Each of + plural noun' के साथ हमेशा एकवचन क्रिया 'has' आती है।"),
    HomeQuickQuizQuestion("eng_13", QuickQuizSubject.ENGLISH, QuizDifficulty.MEDIUM, "Choose the synonym for 'Pragmatic':", "'Pragmatic' (व्यावहारिक) शब्द का समानार्थी चुनें:", listOf("Idealistic", "Practical", "Reckless", "Ambiguous"), correctIndex = 1, explanationEn = "Pragmatic means dealing with situations sensibly and practically.", explanationHi = "'Pragmatic' का अर्थ व्यावहारिक या यथार्थवादी (Practical) होता है।"),
    HomeQuickQuizQuestion("eng_14", QuickQuizSubject.ENGLISH, QuizDifficulty.MEDIUM, "Identify the part of speech of 'quickly' in: 'She solved the puzzle quickly.'", "'She solved the puzzle quickly.' में 'quickly' किस Part of Speech में है?", listOf("Adjective", "Verb", "Adverb", "Preposition"), listOf("Adjective (विशेषण)", "Verb (क्रिया)", "Adverb (क्रियाविशेषण)", "Preposition (संबंधबोधक)"), 2, "'Quickly' modifies the verb 'solved', making it an adverb.", "'Quickly' क्रिया 'solved' की विशेषता बता रहा है, अतः यह Adverb है।"),
    HomeQuickQuizQuestion("eng_15", QuickQuizSubject.ENGLISH, QuizDifficulty.MEDIUM, "What does the idiom 'once in a blue moon' mean?", "मुहावरे 'once in a blue moon' का क्या अर्थ है?", listOf("Every night", "Very rarely", "During winter", "Without warning"), listOf("हर रात", "बहुत ही कम / कभी-कभार", "सर्दियों में", "बिना चेतावनी के"), 1, "'Once in a blue moon' describes something that happens very rarely.", "इसका अर्थ है कोई घटना जो बहुत दुर्लभ या कभी-कभार हो।"),
    HomeQuickQuizQuestion("eng_16", QuickQuizSubject.ENGLISH, QuizDifficulty.MEDIUM, "Choose the antonym for 'Lucid':", "'Lucid' (स्पष्ट) का विलोम शब्द चुनें:", listOf("Clear", "Bright", "Obscure", "Concise"), correctIndex = 2, explanationEn = "Lucid means clear and intelligible; obscure means unclear.", explanationHi = "'Lucid' का अर्थ स्पष्ट होता है और इसका विलोम 'Obscure' (अस्पष्ट) है।"),
    HomeQuickQuizQuestion("eng_17", QuickQuizSubject.ENGLISH, QuizDifficulty.MEDIUM, "Identify the figure of speech: 'I have told you a million times to tidy your desk.'", "'I have told you a million times...' में कौन-सा Figure of speech है?", listOf("Oxymoron", "Hyperbole", "Alliteration", "Irony"), listOf("Oxymoron (विरोधाभास)", "Hyperbole (अतिशयोक्ति)", "Alliteration (अनुप्रास)", "Irony (व्यंग्य)"), 1, "Deliberate exaggeration for emphasis ('a million times') is hyperbole.", "बात को बढ़ा-चढ़ाकर कहना अतिशयोक्ति (Hyperbole) अलंकार है।"),
    HomeQuickQuizQuestion("eng_18", QuickQuizSubject.ENGLISH, QuizDifficulty.HARD, "What is the standard plural form of the noun 'Criterion'?", "'Criterion' संज्ञा का मानक बहुवचन (Plural) रूप क्या है?", listOf("Criterions", "Criteria", "Criterias", "Criterion"), correctIndex = 1, explanationEn = "From Greek origin, the plural of 'criterion' is 'criteria'.", explanationHi = "ग्रीक मूल के 'Criterion' का बहुवचन 'Criteria' होता है।"),
    HomeQuickQuizQuestion("eng_19", QuickQuizSubject.ENGLISH, QuizDifficulty.HARD, "Fill in the blank: 'If I ___ wings, I would fly across the mountains.'", "रिक्त स्थान भरें: 'If I ___ wings, I would fly across the mountains.'", listOf("have", "had", "will have", "am having"), correctIndex = 1, explanationEn = "Second conditional uses past simple ('had') for hypothetical present states.", explanationHi = "काल्पनिक वाक्य (Second Conditional) में 'would' के साथ past simple 'had' आता है।"),
    HomeQuickQuizQuestion("eng_20", QuickQuizSubject.ENGLISH, QuizDifficulty.HARD, "One-word substitution for 'capable of using both hands equally well':", "'दोनों हाथों से समान कुशलता से काम करने में सक्षम' के लिए एक शब्द:", listOf("Ambidextrous", "Ambivalent", "Omnipotent", "Dexterous"), correctIndex = 0, explanationEn = "Ambidextrous means equally skillful with both left and right hands.", explanationHi = "'Ambidextrous' वह व्यक्ति है जो दोनों हाथों का समान रूप से प्रयोग कर सके।"),
    HomeQuickQuizQuestion("eng_21", QuickQuizSubject.ENGLISH, QuizDifficulty.HARD, "Choose the correctly punctuated sentence:", "सही विराम-चिह्न (Punctuation) वाला वाक्य चुनें:", listOf("Its raining outside, take you're umbrella.", "It's raining outside; take your umbrella.", "Its' raining outside, take your umbrella.", "It's raining outside, take you're umbrella."), correctIndex = 1, explanationEn = "'It's' means 'It is', 'your' is possessive, and the semicolon joins two clauses.", explanationHi = "'It's' का अर्थ 'It is' और 'your' संबंधवाचक है; अर्धविराम दो उपवाक्यों को जोड़ता है।"),
    HomeQuickQuizQuestion("eng_22", QuickQuizSubject.ENGLISH, QuizDifficulty.HARD, "Which word is a synonym for 'Meticulous'?", "'Meticulous' (अति सूक्ष्म/सावधान) का समानार्थी शब्द कौन-सा है?", listOf("Sloppy", "Thorough", "Hasty", "Indifferent"), correctIndex = 1, explanationEn = "Meticulous means showing careful attention to detail; thorough.", explanationHi = "'Meticulous' का अर्थ हर विवरण पर सूक्ष्म ध्यान देने वाला (Thorough) होता है।"),
    HomeQuickQuizQuestion("eng_23", QuickQuizSubject.ENGLISH, QuizDifficulty.HARD, "What does the prefix 'omni-' mean in 'omniscient' and 'omnipresent'?", "'omniscient' और 'omnipresent' में उपसर्ग 'omni-' का क्या अर्थ है?", listOf("Half", "All", "Against", "Within"), listOf("आधा", "सब / सर्व", "विरुद्ध", "भीतर"), 1, "Derived from Latin 'omnis', meaning 'all' or 'every'.", "लैटिन शब्द 'omnis' से बने 'omni-' का अर्थ 'सब' या 'सर्व' होता है।"),

    // --- History & Civics (23) ---
    HomeQuickQuizQuestion("hist_01", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.EASY, "Who was the Chairman of the Drafting Committee of the Indian Constitution?", "भारतीय संविधान की प्रारूप समिति (Drafting Committee) के अध्यक्ष कौन थे?", listOf("Dr. Rajendra Prasad", "Dr. B.R. Ambedkar", "Jawaharlal Nehru", "Sardar Vallabhbhai Patel"), listOf("डॉ. राजेंद्र प्रसाद", "डॉ. बी.आर. अंबेडकर", "जवाहरलाल नेहरू", "सरदार वल्लभभाई पटेल"), 1, "Dr. B.R. Ambedkar chaired the Constitution's Drafting Committee.", "डॉ. भीमराव अंबेडकर संविधान की प्रारूप समिति के अध्यक्ष थे।"),
    HomeQuickQuizQuestion("hist_02", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.EASY, "In which year did the Revolt of 1857 (First War of Independence) begin?", "1857 का विद्रोह (प्रथम स्वतंत्रता संग्राम) किस वर्ष शुरू हुआ था?", listOf("1757", "1857", "1885", "1905"), correctIndex = 1, explanationEn = "The uprising began in Meerut on 10 May 1857.", explanationHi = "10 मई 1857 को मेरठ से यह क्रांति शुरू हुई थी।"),
    HomeQuickQuizQuestion("hist_03", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.EASY, "Which Indus Valley site is famous for its ancient brick dockyard?", "सिंधु घाटी सभ्यता का कौन-सा स्थल प्राचीन गोदीबाड़ा (Dockyard) के लिए प्रसिद्ध है?", listOf("Harappa", "Mohenjo-daro", "Lothal", "Kalibangan"), listOf("हड़प्पा", "मोहनजोदड़ो", "लोथल", "कालीबंगा"), 2, "Lothal in Gujarat featured an engineered tidal dockyard.", "गुजरात के लोथल में ईंटों से बना प्राचीन समुद्री गोदीबाड़ा मिला है।"),
    HomeQuickQuizQuestion("hist_04", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.EASY, "Who founded the Maurya Empire in 322 BCE?", "322 ईसा पूर्व में मौर्य साम्राज्य की स्थापना किसने की थी?", listOf("Ashoka", "Bindusara", "Chandragupta Maurya", "Bimbisara"), listOf("अशोक", "बिन्दुसार", "चंद्रगुप्त मौर्य", "बिम्बिसार"), 2, "Chandragupta Maurya established the Mauryan Empire with Chanakya's guidance.", "चंद्रगुप्त मौर्य ने चाणक्य की सहायता से मौर्य साम्राज्य की स्थापना की।"),
    HomeQuickQuizQuestion("hist_05", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.EASY, "In which year was the Indian National Congress founded?", "भारतीय राष्ट्रीय कांग्रेस की स्थापना किस वर्ष हुई थी?", listOf("1858", "1875", "1885", "1906"), correctIndex = 2, explanationEn = "The Indian National Congress held its first session in Bombay in December 1885.", explanationHi = "दिसंबर 1885 में बॉम्बे में भारतीय राष्ट्रीय कांग्रेस की स्थापना हुई।"),
    HomeQuickQuizQuestion("hist_06", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.EASY, "The Dandi March of 1930 was launched by Mahatma Gandhi to protest against:", "1930 में महात्मा गांधी द्वारा दांडी मार्च किसके विरोध में शुरू किया गया था?", listOf("Rowlatt Act", "Salt Tax", "Partition of Bengal", "Simon Commission"), listOf("रॉलेट एक्ट", "नमक कर (Salt Tax)", "बंगाल विभाजन", "साइमन कमीशन"), 1, "Gandhi marched to Dandi to break the British salt monopoly.", "गांधीजी ने ब्रिटिश नमक कानून तोड़ने के लिए दांडी यात्रा की।"),
    HomeQuickQuizQuestion("hist_07", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.EASY, "When was the Constitution of India formally adopted by the Constituent Assembly?", "संविधान सभा द्वारा भारत का संविधान औपचारिक रूप से कब अंगीकृत किया गया?", listOf("15 August 1947", "26 November 1949", "26 January 1950", "2 October 1948"), listOf("15 अगस्त 1947", "26 नवंबर 1949", "26 जनवरी 1950", "2 अक्टूबर 1948"), 1, "Adopted on 26 November 1949 and enforced on 26 January 1950.", "26 नवंबर 1949 को अंगीकृत और 26 जनवरी 1950 को लागू किया गया।"),
    HomeQuickQuizQuestion("hist_08", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.EASY, "Who gave the slogan 'Do or Die' during the Quit India Movement of 1942?", "1942 के भारत छोड़ो आंदोलन के दौरान 'करो या मरो' का नारा किसने दिया?", listOf("Subhas Chandra Bose", "Bhagat Singh", "Mahatma Gandhi", "Bal Gangadhar Tilak"), listOf("सुभाष चंद्र बोस", "भगत सिंह", "महात्मा गांधी", "बाल गंगाधर तिलक"), 2, "Mahatma Gandhi gave the 'Do or Die' call on 8 August 1942.", "महात्मा गांधी ने 8 अगस्त 1942 को 'करो या मरो' का नारा दिया।"),
    HomeQuickQuizQuestion("hist_09", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.MEDIUM, "Which Article of the Indian Constitution abolishes 'Untouchability'?", "भारतीय संविधान का कौन-सा अनुच्छेद 'अस्पृश्यता' (Untouchability) को समाप्त करता है?", listOf("Article 14", "Article 17", "Article 19", "Article 21"), listOf("अनुच्छेद 14", "अनुच्छेद 17", "अनुच्छेद 19", "अनुच्छेद 21"), 1, "Article 17 abolishes untouchability and forbids its practice in any form.", "अनुच्छेद 17 अस्पृश्यता का उन्मूलन करता है।"),
    HomeQuickQuizQuestion("hist_10", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.MEDIUM, "Who is the ex-officio Chairman of the Rajya Sabha in India?", "भारत में राज्यसभा का पदेन सभापति कौन होता है?", listOf("President of India", "Prime Minister", "Vice President of India", "Speaker of Lok Sabha"), listOf("भारत के राष्ट्रपति", "प्रधानमंत्री", "भारत के उपराष्ट्रपति", "लोकसभा अध्यक्ष"), 2, "Under Article 64, the Vice President of India serves as Chairman of Rajya Sabha.", "अनुच्छेद 64 के तहत उपराष्ट्रपति राज्यसभा के पदेन सभापति होते हैं।"),
    HomeQuickQuizQuestion("hist_11", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.MEDIUM, "Which ruler introduced the silver 'Rupiya' and expanded the Grand Trunk Road?", "चाँदी का 'रुपया' और ग्रैंड ट्रंक रोड का विस्तार किस शासक ने किया?", listOf("Akbar", "Sher Shah Suri", "Babur", "Alauddin Khalji"), listOf("अकबर", "शेरशाह सूरी", "बाबर", "अलाउद्दीन खिलजी"), 1, "Sher Shah Suri standardized currency with the Rupiya and rebuilt the highway.", "शेरशाह सूरी ने 'रुपया' चलाया और ग्रैंड ट्रंक रोड का पुनर्निर्माण कराया।"),
    HomeQuickQuizQuestion("hist_12", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.MEDIUM, "What is the minimum age required to become a member of the Lok Sabha?", "लोकसभा का सदस्य बनने के लिए न्यूनतम आयु कितनी होनी चाहिए?", listOf("18 years", "21 years", "25 years", "30 years"), listOf("18 वर्ष", "21 वर्ष", "25 वर्ष", "30 वर्ष"), 2, "Minimum age is 25 years for Lok Sabha (30 years for Rajya Sabha).", "लोकसभा के लिए न्यूनतम आयु 25 वर्ष और राज्यसभा के लिए 30 वर्ष है।"),
    HomeQuickQuizQuestion("hist_13", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.MEDIUM, "The Magna Carta of 1215 was signed in which country?", "1215 का 'मैग्ना कार्टा' किस देश में हस्ताक्षरित हुआ था?", listOf("France", "England", "Italy", "Spain"), listOf("फ्रांस", "इंग्लैंड", "इटली", "स्पेन"), 1, "King John of England sealed the Magna Carta at Runnymede in 1215.", "इंग्लैंड के किंग जॉन ने 1215 में मैग्ना कार्टा पर मुहर लगाई थी।"),
    HomeQuickQuizQuestion("hist_14", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.MEDIUM, "Which ancient Indian treatise on statecraft was authored by Kautilya?", "कौटिल्य (चाणक्य) द्वारा रचित शासनकला के प्राचीन ग्रंथ का नाम क्या है?", listOf("Indica", "Arthashastra", "Manusmriti", "Rajatarangini"), listOf("इंडिका", "अर्थशास्त्र", "मनुस्मृति", "राजतरंगिणी"), 1, "Kautilya's Arthashastra covers governance, economics, and state policy.", "कौटिल्य का 'अर्थशास्त्र' राजनीति, प्रशासन और अर्थव्यवस्था पर प्रसिद्ध ग्रंथ है।"),
    HomeQuickQuizQuestion("hist_15", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.MEDIUM, "The French Revolution began with the storming of the Bastille in:", "फ्रांसीसी क्रांति की शुरुआत बास्तील के किले के पतन के साथ किस वर्ष हुई?", listOf("1776", "1789", "1815", "1848"), correctIndex = 1, explanationEn = "The Bastille fortress was stormed on 14 July 1789.", explanationHi = "14 जुलाई 1789 को बास्तील के पतन से फ्रांसीसी क्रांति शुरू हुई।"),
    HomeQuickQuizQuestion("hist_16", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.MEDIUM, "Who was the first woman President of the Indian National Congress?", "भारतीय राष्ट्रीय कांग्रेस की प्रथम महिला अध्यक्ष कौन थीं?", listOf("Sarojini Naidu", "Annie Besant", "Vijaya Lakshmi Pandit", "Sucheta Kripalani"), listOf("सरोजिनी नायडू", "एनी बेसेंट", "विजया लक्ष्मी पंडित", "सुचेता कृपलानी"), 1, "Annie Besant presided in 1917; Sarojini Naidu was the first Indian woman president in 1925.", "एनी बेसेंट 1917 में प्रथम महिला अध्यक्ष थीं (सरोजिनी नायडू 1925 में प्रथम भारतीय महिला अध्यक्ष बनीं)।"),
    HomeQuickQuizQuestion("hist_17", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.MEDIUM, "In which year was the United Nations (UN) officially founded?", "संयुक्त राष्ट्र (UN) की आधिकारिक स्थापना किस वर्ष हुई थी?", listOf("1919", "1941", "1945", "1950"), correctIndex = 2, explanationEn = "The UN Charter entered into force on 24 October 1945.", explanationHi = "24 अक्टूबर 1945 को संयुक्त राष्ट्र की स्थापना हुई थी।"),
    HomeQuickQuizQuestion("hist_18", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.HARD, "Which Constitutional Amendment lowered India's voting age from 21 to 18 years?", "किस संविधान संशोधन ने भारत में मतदान की आयु 21 से घटाकर 18 वर्ष की?", listOf("42nd Amendment", "44th Amendment", "61st Amendment", "73rd Amendment"), listOf("42वाँ संशोधन", "44वाँ संशोधन", "61वाँ संशोधन", "73वाँ संशोधन"), 2, "The 61st Amendment Act (1988) reduced the voting age to 18.", "61वें संविधान संशोधन (1988) द्वारा मतदान आयु 18 वर्ष की गई।"),
    HomeQuickQuizQuestion("hist_19", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.HARD, "How many Fundamental Duties are listed in Article 51A of India's Constitution?", "भारतीय संविधान के अनुच्छेद 51A में कितने मौलिक कर्तव्य (Fundamental Duties) हैं?", listOf("9", "10", "11", "12"), correctIndex = 2, explanationEn = "Ten duties were added in 1976 and the 11th by the 86th Amendment.", explanationHi = "वर्तमान में अनुच्छेद 51A में कुल 11 मौलिक कर्तव्य शामिल हैं।"),
    HomeQuickQuizQuestion("hist_20", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.HARD, "Which writ brings a detained person before a court to test legality of detention?", "किसी बंदी व्यक्ति को न्यायालय के समक्ष प्रस्तुत करने के लिए कौन-सी रिट जारी होती है?", listOf("Mandamus", "Certiorari", "Habeas Corpus", "Quo Warranto"), listOf("परमादेश (Mandamus)", "उत्प्रेषण (Certiorari)", "बंदी प्रत्यक्षीकरण (Habeas Corpus)", "अधिकार पृच्छा"), 2, "Habeas Corpus safeguards personal liberty against unlawful detention.", "बंदी प्रत्यक्षीकरण (Habeas Corpus) अवैध हिरासत से व्यक्तिगत स्वतंत्रता की रक्षा करता है।"),
    HomeQuickQuizQuestion("hist_21", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.HARD, "Which dynasty built the monolithic rock-cut Kailasa temple at Ellora?", "एलोरा का प्रसिद्ध एकाश्म कैलाश मंदिर किस राजवंश ने बनवाया था?", listOf("Chola", "Rashtrakuta", "Pallava", "Gupta"), listOf("चोल", "राष्ट्रकूट", "पल्लव", "गुप्त"), 1, "Rashtrakuta king Krishna I commissioned the Kailasa temple at Ellora.", "राष्ट्रकूट शासक कृष्ण प्रथम ने एलोरा का कैलाश मंदिर बनवाया था।"),
    HomeQuickQuizQuestion("hist_22", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.HARD, "The 73rd Constitutional Amendment Act (1992) gave constitutional status to:", "73वें संविधान संशोधन अधिनियम (1992) ने किसे संवैधानिक दर्जा दिया?", listOf("Municipalities", "Panchayati Raj Institutions", "High Courts", "Election Commission"), listOf("नगरपालिकाएँ", "पंचायती राज संस्थाएँ", "उच्च न्यायालय", "निर्वाचन आयोग"), 1, "The 73rd Amendment institutionalized rural Panchayati Raj self-government.", "73वें संशोधन द्वारा ग्रामीण पंचायती राज व्यवस्था को संवैधानिक दर्जा मिला।"),
    HomeQuickQuizQuestion("hist_23", QuickQuizSubject.HISTORY_CIVICS, QuizDifficulty.HARD, "Who founded the Arya Samaj in 1875?", "1875 में आर्य समाज की स्थापना किसने की थी?", listOf("Raja Ram Mohan Roy", "Swami Vivekananda", "Swami Dayananda Saraswati", "Jyotirao Phule"), listOf("राजा राममोहन राय", "स्वामी विवेकानंद", "स्वामी दयानंद सरस्वती", "ज्योतिराव फुले"), 2, "Swami Dayananda Saraswati founded Arya Samaj in Bombay in 1875.", "स्वामी दयानंद सरस्वती ने 1875 में बंबई में आर्य समाज की स्थापना की।"),

    // --- Geography (23) ---
    HomeQuickQuizQuestion("geo_01", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.EASY, "Which is the longest river flowing primarily through northern India?", "उत्तर भारत में बहने वाली सबसे लंबी नदी कौन-सी है?", listOf("Yamuna", "Ganga", "Godavari", "Narmada"), listOf("यमुना", "गंगा", "गोदावरी", "नर्मदा"), 1, "The Ganga spans approximately 2,525 km across northern India.", "गंगा नदी लगभग 2,525 किमी लंबी है।"),
    HomeQuickQuizQuestion("geo_02", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.EASY, "Which latitude line passes nearly through the middle of India?", "भारत के लगभग मध्य से होकर कौन-सी अक्षांश रेखा गुजरती है?", listOf("Equator", "Tropic of Cancer", "Tropic of Capricorn", "Arctic Circle"), listOf("भूमध्य रेखा", "कर्क रेखा", "मकर रेखा", "आर्कटिक वृत्त"), 1, "The Tropic of Cancer (23.5° N) passes through 8 Indian states.", "कर्क रेखा (23.5° N) भारत के 8 राज्यों से होकर गुजरती है।"),
    HomeQuickQuizQuestion("geo_03", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.EASY, "What is the largest ocean on Earth?", "पृथ्वी पर सबसे बड़ा महासागर कौन-सा है?", listOf("Atlantic Ocean", "Indian Ocean", "Pacific Ocean", "Arctic Ocean"), listOf("अटलांटिक महासागर", "हिंद महासागर", "प्रशांत महासागर", "आर्कटिक महासागर"), 2, "The Pacific Ocean covers nearly one-third of Earth's surface.", "प्रशांत महासागर पृथ्वी की सतह के लगभग एक-तिहाई हिस्से को घेरता है।"),
    HomeQuickQuizQuestion("geo_04", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.EASY, "Which atmospheric layer contains most of the protective ozone layer?", "रक्षात्मक ओज़ोन परत मुख्यतः वायुमंडल की किस परत में पाई जाती है?", listOf("Troposphere", "Stratosphere", "Mesosphere", "Thermosphere"), listOf("क्षोभमंडल", "समतापमंडल (Stratosphere)", "मध्यमंडल", "बाह्यमंडल"), 1, "Most atmospheric ozone is concentrated in the lower stratosphere.", "अधिकांश ओज़ोन समतापमंडल के निचले हिस्से में स्थित है।"),
    HomeQuickQuizQuestion("geo_05", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.EASY, "Which Indian soil type is also called 'Regur' and is ideal for cotton?", "किस भारतीय मिट्टी को 'रेगुर' भी कहा जाता है और यह कपास के लिए उपयुक्त है?", listOf("Alluvial soil", "Black soil", "Laterite soil", "Arid soil"), listOf("जलोढ़ मिट्टी", "काली मिट्टी", "लैटेराइट मिट्टी", "मरुस्थलीय मिट्टी"), 1, "Black (Regur) soil retains moisture effectively and suits cotton farming.", "काली (रेगुर) मिट्टी नमी धारण करती है और कपास की खेती के लिए सर्वोत्तम है।"),
    HomeQuickQuizQuestion("geo_06", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.EASY, "Which strait separates India from Sri Lanka?", "कौन-सी जलसंधि भारत को श्रीलंका से अलग करती है?", listOf("Malacca Strait", "Palk Strait", "Bering Strait", "Hormuz Strait"), listOf("मलक्का जलसंधि", "पाक जलडमरूमध्य", "बेरिंग जलसंधि", "होर्मुज जलसंधि"), 1, "The Palk Strait connects the Bay of Bengal and Gulf of Mannar.", "पाक जलडमरूमध्य भारत और श्रीलंका के बीच स्थित है।"),
    HomeQuickQuizQuestion("geo_07", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.EASY, "Which is the largest hot desert in the world?", "विश्व का सबसे बड़ा गर्म मरुस्थल कौन-सा है?", listOf("Thar Desert", "Gobi Desert", "Sahara Desert", "Kalahari Desert"), listOf("थार मरुस्थल", "गोबी मरुस्थल", "सहारा मरुस्थल", "कालाहारी मरुस्थल"), 2, "The Sahara across North Africa is the world's largest hot desert.", "उत्तरी अफ्रीका में स्थित सहारा विश्व का सबसे बड़ा गर्म मरुस्थल है।"),
    HomeQuickQuizQuestion("geo_08", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.EASY, "Which city is popularly called the 'Silicon Valley of India'?", "भारत के किस शहर को 'भारत की सिलिकॉन वैली' कहा जाता है?", listOf("Hyderabad", "Pune", "Bengaluru", "Chennai"), listOf("हैदराबाद", "पुणे", "बेंगलुरु", "चेन्नई"), 2, "Bengaluru is India's largest information technology hub.", "बेंगलुरु भारत का प्रमुख आईटी (IT) केंद्र है।"),
    HomeQuickQuizQuestion("geo_09", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.MEDIUM, "Which longitude serves as India's Standard Meridian for IST?", "भारतीय मानक समय (IST) के लिए कौन-सी देशांतर रेखा मानक मानी गई है?", listOf("75°30' E", "82°30' E", "90°00' E", "68°07' E"), listOf("75°30' पूर्व", "82°30' पूर्व", "90°00' पूर्व", "68°07' पूर्व"), 1, "82°30' E near Mirzapur sets Indian Standard Time at UTC+5:30.", "मिर्जापुर के पास से गुजरने वाली 82°30' पूर्वी देशांतर रेखा IST (UTC+5:30) तय करती है।"),
    HomeQuickQuizQuestion("geo_10", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.MEDIUM, "Which mountain range forms a natural boundary between Europe and Asia?", "कौन-सी पर्वत श्रृंखला यूरोप और एशिया के बीच प्राकृतिक सीमा बनाती है?", listOf("Alps", "Andes", "Ural Mountains", "Rockies"), listOf("आल्प्स", "एंडीज़", "यूराल पर्वत", "रॉकी पर्वत"), 2, "The Ural Mountains run north-south between Europe and Asia.", "यूराल पर्वत यूरोप और एशिया को भौगोलिक रूप से अलग करता है।"),
    HomeQuickQuizQuestion("geo_11", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.MEDIUM, "Which Indian river is known as 'Dakshin Ganga' (Ganga of the South)?", "किस भारतीय नदी को 'दक्षिण गंगा' कहा जाता है?", listOf("Krishna", "Kaveri", "Godavari", "Mahanadi"), listOf("कृष्णा", "कावेरी", "गोदावरी", "महानदी"), 2, "The Godavari is India's largest peninsular river system.", "गोदावरी प्रायद्वीपीय भारत की सबसे बड़ी नदी प्रणाली है।"),
    HomeQuickQuizQuestion("geo_12", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.MEDIUM, "Which is the highest Himalayan peak in India's territory (Sikkim border)?", "भारत की सीमा में स्थित हिमालय की सबसे ऊँची चोटी कौन-सी है?", listOf("Nanda Devi", "Kangchenjunga", "Kamet", "Anamudi"), listOf("नंदा देवी", "कंचनजंगा", "कामेत", "अनामुडी"), 1, "Kangchenjunga (8,586 m) is the third-highest mountain in the world.", "कंचनजंगा (8,586 मी) विश्व का तीसरा सबसे ऊँचा पर्वत है।"),
    HomeQuickQuizQuestion("geo_13", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.MEDIUM, "Which two major Indian rivers flow westward into the Arabian Sea?", "कौन-सी दो प्रमुख भारतीय नदियाँ पश्चिम की ओर बहकर अरब सागर में गिरती हैं?", listOf("Ganga and Brahmaputra", "Narmada and Tapi", "Mahanadi and Godavari", "Krishna and Kaveri"), listOf("गंगा और ब्रह्मपुत्र", "नर्मदा और तापी", "महानदी और गोदावरी", "कृष्णा और कावेरी"), 1, "Narmada and Tapi flow westward through rift valleys.", "नर्मदा और तापी भ्रंश घाटियों से होकर पश्चिम दिशा में बहती हैं।"),
    HomeQuickQuizQuestion("geo_14", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.MEDIUM, "Which Indian state has the longest mainland coastline?", "भारत के किस राज्य की मुख्य भूमि तटरेखा सबसे लंबी है?", listOf("Maharashtra", "Tamil Nadu", "Gujarat", "Andhra Pradesh"), listOf("महाराष्ट्र", "तमिलनाडु", "गुजरात", "आंध्र प्रदेश"), 2, "Gujarat has India's longest mainland coastline.", "गुजरात राज्य की मुख्य भूमि की तटरेखा भारत में सबसे लंबी है।"),
    HomeQuickQuizQuestion("geo_15", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.MEDIUM, "Rocks formed from cooled and solidified magma or lava are called:", "ठंडे और ठोस हुए मैग्मा या लावा से बनने वाली चट्टानें क्या कहलाती हैं?", listOf("Sedimentary", "Metamorphic", "Igneous", "Alluvial"), listOf("अवसादी (Sedimentary)", "कायांतरित (Metamorphic)", "आग्नेय (Igneous)", "जलोढ़"), 2, "Igneous rocks (like granite and basalt) solidify from molten magma or lava.", "आग्नेय चट्टानें (जैसे ग्रेनाइट व बेसाल्ट) मैग्मा/लावा के जमने से बनती हैं।"),
    HomeQuickQuizQuestion("geo_16", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.MEDIUM, "Which weather instrument measures atmospheric pressure?", "वायुमंडलीय दाब मापने वाले यंत्र को क्या कहते हैं?", listOf("Anemometer", "Hygrometer", "Barometer", "Thermometer"), listOf("एनीमोमीटर", "हाइग्रोमीटर", "बैरोमीटर", "थर्मामीटर"), 2, "A barometer measures air pressure; an anemometer measures wind speed.", "बैरोमीटर वायुदाब मापता है, जबकि एनीमोमीटर हवा की गति मापता है।"),
    HomeQuickQuizQuestion("geo_17", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.MEDIUM, "Kaziranga National Park in Assam is world-famous for conserving:", "असम का काजीरंगा राष्ट्रीय उद्यान किसके संरक्षण के लिए विश्व प्रसिद्ध है?", listOf("Asiatic Lion", "One-horned Rhinoceros", "Snow Leopard", "Great Indian Bustard"), listOf("एशियाई शेर", "एक सींग वाला गैंडा", "हिम तेंदुआ", "ग्रेट इंडियन बस्टर्ड"), 1, "Kaziranga holds the largest population of the Indian one-horned rhinoceros.", "काजीरंगा भारतीय एक सींग वाले गैंडे के लिए प्रसिद्ध है।"),
    HomeQuickQuizQuestion("geo_18", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.HARD, "Earth completes one full rotation on its axis relative to the Sun in about:", "पृथ्वी सूर्य के सापेक्ष अपनी धुरी पर एक पूरा घूर्णन लगभग कितने समय में करती है?", listOf("12 hours", "24 hours", "30 days", "365 days"), listOf("12 घंटे", "24 घंटे", "30 दिन", "365 दिन"), 1, "One solar rotation takes ~24 hours, creating day and night.", "एक सौर घूर्णन में लगभग 24 घंटे लगते हैं, जिससे दिन-रात बनते हैं।"),
    HomeQuickQuizQuestion("geo_19", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.HARD, "Which continent has no sovereign countries and is surrounded by the Southern Ocean?", "किस महाद्वीप में कोई संप्रभु देश नहीं है और वह दक्षिणी महासागर से घिरा है?", listOf("Australia", "Antarctica", "South America", "Europe"), listOf("ऑस्ट्रेलिया", "अंटार्कटिका", "दक्षिण अमेरिका", "यूरोप"), 1, "Antarctica is governed under the Antarctic Treaty for peaceful science.", "अंटार्कटिका शांत वैज्ञानिक शोध हेतु अंटार्कटिक संधि के अंतर्गत आता है।"),
    HomeQuickQuizQuestion("geo_20", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.HARD, "Chilika Lake, Asia's largest brackish water lagoon, is located in:", "एशिया की सबसे बड़ी खारे पानी की लैगून झील 'चिल्का झील' कहाँ स्थित है?", listOf("Kerala", "Odisha", "Rajasthan", "West Bengal"), listOf("केरल", "ओडिशा", "राजस्थान", "पश्चिम बंगाल"), 1, "Chilika Lake lies along the eastern coast of Odisha.", "चिल्का झील ओडिशा के पूर्वी तट पर स्थित है।"),
    HomeQuickQuizQuestion("geo_21", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.HARD, "What primarily causes rhythmic ocean tides on Earth?", "पृथ्वी पर समुद्री ज्वार-भाटा (Tides) मुख्य रूप से किस कारण से आते हैं?", listOf("Earth's magnetic field", "Gravitational pull of the Moon and Sun", "Trade winds", "Underwater volcanoes"), listOf("पृथ्वी का चुंबकीय क्षेत्र", "चंद्रमा और सूर्य का गुरुत्वाकर्षण बल", "व्यापारिक पवनें", "समुद्री ज्वालामुखी"), 1, "Gravitational attraction from the Moon (and Sun) drives ocean tides.", "चंद्रमा और सूर्य के गुरुत्वाकर्षण खिंचाव के कारण ज्वार-भाटा आते हैं।"),
    HomeQuickQuizQuestion("geo_22", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.HARD, "Which boundary separates Earth's crust from the underlying mantle?", "पृथ्वी की भूपर्पटी (Crust) को मेंटल से कौन-सी सीमा अलग करती है?", listOf("Gutenberg discontinuity", "Mohorovičić (Moho) discontinuity", "Lehmann discontinuity", "Tropopause"), listOf("गुटेनबर्ग असंबद्धता", "मोहोरोविसिक (मोहो) असंबद्धता", "लेहमैन असंबद्धता", "ट्रोपोपॉज़"), 1, "The Moho discontinuity marks the crust-mantle boundary.", "मोहो (Moho) असंबद्धता क्रस्ट और मेंटल के बीच की सीमा है।"),
    HomeQuickQuizQuestion("geo_23", QuickQuizSubject.GEOGRAPHY, QuizDifficulty.HARD, "In India, the Southwest Monsoon normally arrives first on the coast of:", "भारत में दक्षिण-पश्चिम मानसून सामान्यतः सबसे पहले किस तट पर पहुँचता है?", listOf("Gujarat", "Kerala", "Odisha", "West Bengal"), listOf("गुजरात", "केरल", "ओडिशा", "पश्चिम बंगाल"), 1, "The Southwest Monsoon typically reaches the Kerala coast in early June.", "दक्षिण-पश्चिम मानसून सामान्यतः जून की शुरुआत में केरल तट पर पहुँचता है।"),

    // --- Reasoning & Aptitude (23) ---
    HomeQuickQuizQuestion("reas_01", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "A train 150 m long passes a pole in 15 seconds. What is its speed in km/h?", "150 मीटर लंबी ट्रेन एक खंभे को 15 सेकंड में पार करती है। उसकी चाल किमी/घंटा में क्या है?", listOf("30 km/h", "36 km/h", "45 km/h", "54 km/h"), correctIndex = 1, explanationEn = "Speed = 150/15 = 10 m/s = 10 × (18/5) = 36 km/h.", explanationHi = "चाल = 150/15 = 10 मी/से = 10 × 18/5 = 36 किमी/घंटा।"),
    HomeQuickQuizQuestion("reas_02", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "An article bought for ₹400 is sold for ₹460. Find the profit percentage.", "₹400 में खरीदी गई वस्तु ₹460 में बेची गई। लाभ प्रतिशत ज्ञात करें।", listOf("12%", "15%", "18%", "20%"), correctIndex = 1, explanationEn = "Profit % = (60 / 400) × 100 = 15%.", explanationHi = "लाभ % = (60 / 400) × 100 = 15%।"),
    HomeQuickQuizQuestion("reas_03", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "Find the next number in the series: 3, 9, 27, 81, ?", "श्रृंखला में अगली संख्या ज्ञात करें: 3, 9, 27, 81, ?", listOf("162", "210", "243", "324"), correctIndex = 2, explanationEn = "Each term is multiplied by 3: 81 × 3 = 243.", explanationHi = "प्रत्येक पद 3 से गुणा होता है: 81 × 3 = 243।"),
    HomeQuickQuizQuestion("reas_04", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "Simple interest on ₹2,000 at 5% per annum for 3 years is:", "₹2,000 पर 5% वार्षिक दर से 3 वर्षों का साधारण ब्याज क्या होगा?", listOf("₹250", "₹300", "₹350", "₹400"), correctIndex = 1, explanationEn = "SI = (2000 × 5 × 3) / 100 = ₹300.", explanationHi = "साधारण ब्याज = (2000 × 5 × 3) / 100 = ₹300।"),
    HomeQuickQuizQuestion("reas_05", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "If 'CAT' is coded as '3120' (A=1, B=2, ...), how is 'DOG' coded?", "यदि 'CAT' को '3120' लिखा जाता है (A=1, B=2,...), तो 'DOG' का कोड क्या होगा?", listOf("4157", "4167", "3157", "4158"), correctIndex = 0, explanationEn = "D=4, O=15, G=7 gives 4157.", explanationHi = "D=4, O=15, G=7 से 4157 प्राप्त होता है।"),
    HomeQuickQuizQuestion("reas_06", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "What is the average of the first five positive odd numbers (1, 3, 5, 7, 9)?", "प्रथम पाँच विषम संख्याओं (1, 3, 5, 7, 9) का औसत क्या है?", listOf("3", "5", "7", "9"), correctIndex = 1, explanationEn = "(1 + 3 + 5 + 7 + 9) / 5 = 25 / 5 = 5.", explanationHi = "(1 + 3 + 5 + 7 + 9) / 5 = 25 / 5 = 5।"),
    HomeQuickQuizQuestion("reas_07", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "Find the odd one out: 16, 25, 36, 48, 64.", "भिन्न (Odd one out) चुनें: 16, 25, 36, 48, 64.", listOf("16", "25", "48", "64"), correctIndex = 2, explanationEn = "16, 25, 36, and 64 are perfect squares; 48 is not.", explanationHi = "16, 25, 36 और 64 पूर्ण वर्ग हैं, जबकि 48 नहीं है।"),
    HomeQuickQuizQuestion("reas_08", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "Complete the analogy: Book : Pages :: Tree : ?", "सादृश्य पूरा करें: पुस्तक : पृष्ठ :: वृक्ष : ?", listOf("Forest", "Leaves", "Soil", "Seed"), listOf("जंगल", "पत्तियाँ", "मिट्टी", "बीज"), 1, "A book is made up of pages; a tree bears leaves.", "पुस्तक में पृष्ठ होते हैं, उसी प्रकार वृक्ष में पत्तियाँ होती हैं।"),
    HomeQuickQuizQuestion("reas_09", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "If A : B = 2 : 3 and B : C = 4 : 5, then A : B : C equals:", "यदि A : B = 2 : 3 और B : C = 4 : 5 है, तो A : B : C क्या होगा?", listOf("8 : 12 : 15", "6 : 12 : 15", "8 : 10 : 15", "4 : 6 : 9"), correctIndex = 0, explanationEn = "Multiply A:B by 4 (8:12) and B:C by 3 (12:15) to get 8 : 12 : 15.", explanationHi = "B को समान (12) करने पर A : B : C = 8 : 12 : 15 प्राप्त होता है।"),
    HomeQuickQuizQuestion("reas_10", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "Find the missing number: 5, 11, 23, 47, ?", "लुप्त संख्या ज्ञात करें: 5, 11, 23, 47, ?", listOf("71", "89", "95", "96"), correctIndex = 2, explanationEn = "Pattern is (previous × 2) + 1: 47 × 2 + 1 = 95.", explanationHi = "पैटर्न है (पिछला × 2) + 1: 47 × 2 + 1 = 95।"),
    HomeQuickQuizQuestion("reas_11", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "A can finish a task in 12 days and B in 6 days. Together they complete it in:", "A एक कार्य 12 दिन में और B 6 दिन में करता है। दोनों मिलकर इसे कितने दिन में करेंगे?", listOf("3 days", "4 days", "5 days", "9 days"), listOf("3 दिन", "4 दिन", "5 दिन", "9 दिन"), 1, "Combined rate = 1/12 + 1/6 = 3/12 = 1/4, so 4 days.", "संयुक्त कार्य दर = 1/12 + 1/6 = 1/4, अतः 4 दिन।"),
    HomeQuickQuizQuestion("reas_12", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "Pointing to a photo, Riya says, 'He is the only son of my father's father.' Who is he?", "एक तस्वीर की ओर इशारा करते हुए रिया कहती है, 'वह मेरे पिता के पिता के इकलौते पुत्र हैं।' वह कौन हैं?", listOf("Brother", "Father", "Uncle", "Cousin"), listOf("भाई", "पिता", "चाचा", "चचेरा भाई"), 1, "The only son of Riya's paternal grandfather is Riya's father.", "रिया के दादा के इकलौते पुत्र रिया के पिता हैं।"),
    HomeQuickQuizQuestion("reas_13", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "A walks 10 m North, turns Right and walks 10 m, then turns Right and walks 10 m. Distance from start?", "A 10 मी उत्तर जाकर दाएँ मुड़ता है व 10 मी चलता है, फिर दाएँ मुड़कर 10 मी चलता है। प्रारंभ बिंदु से दूरी?", listOf("0 m", "10 m", "20 m", "30 m"), listOf("0 मी", "10 मी", "20 मी", "30 मी"), 1, "Going N 10, E 10, S 10 leaves A 10 m East of the starting point.", "वह प्रारंभिक बिंदु से 10 मीटर पूर्व में है।"),
    HomeQuickQuizQuestion("reas_14", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "Complete the letter series: AZ, BY, CX, DW, ?", "अक्षर श्रृंखला पूरी करें: AZ, BY, CX, DW, ?", listOf("EV", "EU", "FV", "EW"), correctIndex = 0, explanationEn = "First letter shifts +1 (D→E) and second shifts −1 (W→V) to give EV.", explanationHi = "पहला अक्षर +1 (E) और दूसरा −1 (V) होने पर EV बनता है।"),
    HomeQuickQuizQuestion("reas_15", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "At 3:00, what is the acute angle between the hour and minute hands of a clock?", "3:00 बजे घड़ी की घंटे और मिनट की सुइयों के बीच कितने डिग्री का कोण होता है?", listOf("60°", "75°", "90°", "120°"), correctIndex = 2, explanationEn = "At 3:00, the hands span 3 hours × 30° = 90°.", explanationHi = "3:00 बजे सुइयों के बीच 3 × 30° = 90° का कोण बनता है।"),
    HomeQuickQuizQuestion("reas_16", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "If 1st March is a Monday, what day of the week is 15th March?", "यदि 1 मार्च को सोमवार है, तो 15 मार्च को कौन-सा दिन होगा?", listOf("Sunday", "Monday", "Tuesday", "Wednesday"), listOf("रविवार", "सोमवार", "मंगलवार", "बुधवार"), 1, "15 − 1 = 14 days = 2 full weeks, so 15th March is also Monday.", "15 − 1 = 14 दिन (2 पूर्ण सप्ताह), अतः 15 मार्च को भी सोमवार होगा।"),
    HomeQuickQuizQuestion("reas_17", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "A shopkeeper gives a 20% discount on a marked price of ₹500. Selling price is:", "एक दुकानदार ₹500 के अंकित मूल्य पर 20% की छूट देता है। विक्रय मूल्य क्या है?", listOf("₹380", "₹400", "₹420", "₹450"), correctIndex = 1, explanationEn = "Discount = 20% of 500 = ₹100, so SP = 500 − 100 = ₹400.", explanationHi = "छूट = 500 का 20% = ₹100, अतः विक्रय मूल्य = ₹400।"),
    HomeQuickQuizQuestion("reas_18", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.HARD, "What is the compound interest on ₹1,000 at 10% p.a. for 2 years compounded annually?", "₹1,000 पर 10% वार्षिक दर से 2 वर्षों का चक्रवृद्धि ब्याज क्या होगा?", listOf("₹200", "₹210", "₹220", "₹250"), correctIndex = 1, explanationEn = "Amount = 1000 × (1.1)² = ₹1,210, so CI = ₹210.", explanationHi = "मिश्रधन = 1000 × (1.1)² = ₹1,210, अतः चक्रवृद्धि ब्याज = ₹210।"),
    HomeQuickQuizQuestion("reas_19", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.HARD, "If a price rises by 20% and then drops by 20%, what is the net change?", "यदि किसी कीमत में पहले 20% की वृद्धि और फिर 20% की कमी हो, तो कुल परिवर्तन क्या होगा?", listOf("0% change", "4% decrease", "4% increase", "2% decrease"), listOf("0% परिवर्तन", "4% कमी", "4% वृद्धि", "2% कमी"), 1, "Net change = +20 − 20 − (20×20)/100 = −4% (4% decrease).", "कुल परिवर्तन = 20 − 20 − (400/100) = −4% (4% की कमी)।"),
    HomeQuickQuizQuestion("reas_20", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.HARD, "A boat moves downstream at 14 km/h and upstream at 8 km/h. Speed in still water is:", "एक नाव धारा के अनुकूल 14 किमी/घंटा और प्रतिकूल 8 किमी/घंटा चलती है। शांत जल में चाल?", listOf("3 km/h", "6 km/h", "11 km/h", "22 km/h"), listOf("3 किमी/घंटा", "6 किमी/घंटा", "11 किमी/घंटा", "22 किमी/घंटा"), 2, "Still-water speed = (14 + 8) / 2 = 11 km/h.", "शांत जल में नाव की चाल = (14 + 8) / 2 = 11 किमी/घंटा।"),
    HomeQuickQuizQuestion("reas_21", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.HARD, "Find the next term: 2, 6, 12, 20, 30, ?", "अगला पद ज्ञात करें: 2, 6, 12, 20, 30, ?", listOf("38", "40", "42", "44"), correctIndex = 2, explanationEn = "Differences are +4, +6, +8, +10, +12, so 30 + 12 = 42.", explanationHi = "अंतर क्रमशः +4, +6, +8, +10, +12 है, अतः 30 + 12 = 42।"),
    HomeQuickQuizQuestion("reas_22", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.HARD, "In a row of 40 students, Rohan is 12th from left. What is his rank from right?", "40 छात्रों की पंक्ति में रोहन बाएँ से 12वें स्थान पर है। दाएँ से उसका स्थान क्या है?", listOf("28th", "29th", "30th", "27th"), listOf("28वाँ", "29वाँ", "30वाँ", "27वाँ"), 1, "Rank from right = 40 − 12 + 1 = 29th.", "दाएँ से स्थान = 40 − 12 + 1 = 29वाँ।"),
    HomeQuickQuizQuestion("reas_23", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.HARD, "What is 15% of 200 plus 25% of 80?", "200 का 15% और 80 का 25% का योग कितना होगा?", listOf("40", "45", "50", "55"), correctIndex = 2, explanationEn = "(0.15 × 200) + (0.25 × 80) = 30 + 20 = 50.", explanationHi = "(200 × 15/100) + (80 × 25/100) = 30 + 20 = 50।"),

    // --- Computer Science & Complete Computer Fundamentals (36) ---
    HomeQuickQuizQuestion("cs_01", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "How many bits make 1 byte?", "1 बाइट (Byte) में कितने बिट्स होते हैं?", listOf("4 bits", "8 bits", "16 bits", "32 bits"), listOf("4 बिट्स", "8 बिट्स", "16 बिट्स", "32 बिट्स"), 1, "One byte consists of 8 binary bits (and 4 bits = 1 nibble).", "एक बाइट में 8 बिट्स होते हैं (4 बिट्स = 1 निबल)।"),
    HomeQuickQuizQuestion("cs_02", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "What does CPU stand for?", "CPU का पूर्ण रूप क्या है?", listOf("Central Processing Unit", "Core Program Utility", "Computer Power Unit", "Central Peripheral Bus"), correctIndex = 0, explanationEn = "CPU stands for Central Processing Unit — the brain of the computer.", explanationHi = "CPU का पूरा नाम Central Processing Unit है, जिसे कंप्यूटर का मस्तिष्क कहते हैं।"),
    HomeQuickQuizQuestion("cs_03", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "Which unit of the CPU performs all arithmetic and logical comparisons?", "CPU की कौन-सी इकाई सभी अंकगणितीय और तार्किक गणनाएँ करती है?", listOf("Control Unit (CU)", "Arithmetic Logic Unit (ALU)", "ROM", "Cache"), listOf("कंट्रोल यूनिट (CU)", "अंकगणित तार्किक इकाई (ALU)", "रोम (ROM)", "कैश मेमोरी"), 1, "The ALU executes arithmetic (+, -, ×, ÷) and logic (<, >, =) operations.", "ALU सभी अंकगणितीय और तार्किक (AND/OR/तुलना) कार्य करता है।"),
    HomeQuickQuizQuestion("cs_04", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "Which type of computer memory is volatile and loses data when powered off?", "कौन-सी कंप्यूटर मेमोरी अस्थायी (Volatile) होती है जो बिजली बंद होने पर डेटा खो देती है?", listOf("ROM", "SSD", "RAM", "Flash Drive"), listOf("ROM", "SSD", "RAM", "फ्लैश ड्राइव"), 2, "RAM (Random Access Memory) is volatile primary memory.", "RAM अस्थायी (Volatile) मेमोरी है; बिजली जाने पर इसका डेटा मिट जाता है।"),
    HomeQuickQuizQuestion("cs_05", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "First-generation computers primarily used which electronic component?", "प्रथम पीढ़ी के कंप्यूटरों में मुख्य रूप से किस इलेक्ट्रॉनिक घटक का उपयोग हुआ था?", listOf("Transistors", "Integrated Circuits", "Vacuum Tubes", "Microprocessors"), listOf("ट्रांजिस्टर", "इंटीग्रेटेड सर्किट (IC)", "वैक्यूम ट्यूब", "माइक्रोप्रोसेसर"), 2, "1st Gen used Vacuum Tubes, 2nd Transistors, 3rd ICs, 4th Microprocessors.", "प्रथम पीढ़ी में वैक्यूम ट्यूब का उपयोग किया गया था।"),
    HomeQuickQuizQuestion("cs_06", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "Which of the following is exclusively an input device?", "निम्नलिखित में से कौन-सा विशुद्ध रूप से एक इनपुट डिवाइस है?", listOf("Printer", "Monitor", "Scanner", "Plotter"), listOf("प्रिंटर", "मॉनिटर", "स्कैनर", "प्लॉटर"), 2, "A scanner digitizes physical documents into computer input.", "स्कैनर कागज़ के दस्तावेज़ को कंप्यूटर में इनपुट के रूप में भेजता है।"),
    HomeQuickQuizQuestion("cs_07", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "In MS Excel, every formula must begin with which symbol?", "MS Excel में प्रत्येक फॉर्मूला किस चिह्न से शुरू होना चाहिए?", listOf("#", "=", "@", "$"), correctIndex = 1, explanationEn = "All Excel formulas start with an equals sign (=), e.g., =SUM(A1:A5).", explanationHi = "MS Excel में हर फॉर्मूला '=' चिह्न से प्रारंभ होता है।"),
    HomeQuickQuizQuestion("cs_08", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "What is the keyboard shortcut to Undo the last action in Windows / MS Office?", "Windows या MS Office में अंतिम कार्य को Undo करने की शॉर्टकट कुंजी क्या है?", listOf("Ctrl + Y", "Ctrl + Z", "Ctrl + X", "Ctrl + U"), correctIndex = 1, explanationEn = "Ctrl + Z undoes the previous action; Ctrl + Y redoes it.", explanationHi = "Ctrl + Z से Undo और Ctrl + Y से Redo किया जाता है।"),
    HomeQuickQuizQuestion("cs_09", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "1 Kilobyte (KB) in binary storage equals how many bytes?", "बाइनरी स्टोरेज में 1 किलोबाइट (KB) कितने बाइट्स के बराबर होता है?", listOf("1000 bytes", "1024 bytes", "512 bytes", "2048 bytes"), listOf("1000 बाइट्स", "1024 बाइट्स", "512 बाइट्स", "2048 बाइट्स"), 1, "1 KB = 2¹⁰ = 1024 bytes.", "1 KB = 2¹⁰ = 1024 बाइट्स होता है।"),
    HomeQuickQuizQuestion("cs_10", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "Which firmware stored in ROM initializes hardware when a computer boots?", "कंप्यूटर बूट होते समय ROM में स्थित कौन-सा प्रोग्राम हार्डवेयर की जाँच करता है?", listOf("BIOS", "Compiler", "Spreadsheet", "Firewall"), listOf("BIOS", "कंपाइलर", "स्प्रेडशीट", "फ़ायरवॉल"), 0, "BIOS (Basic Input/Output System) runs POST and boots the OS.", "BIOS (Basic Input/Output System) बूटिंग और POST की जाँच करता है।"),
    HomeQuickQuizQuestion("cs_11", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "What does HTTP stand for?", "HTTP का पूर्ण रूप क्या है?", listOf("HyperText Transfer Protocol", "High Transmission Text Process", "Hyperlink Tracking Transport Protocol", "Host Transfer Terminal Protocol"), correctIndex = 0, explanationEn = "HTTP stands for HyperText Transfer Protocol.", explanationHi = "HTTP का पूरा नाम HyperText Transfer Protocol है।"),
    HomeQuickQuizQuestion("cs_12", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "Which non-volatile storage has no moving parts and is faster than an HDD?", "किस स्थायी स्टोरेज में कोई घूमने वाला भाग नहीं होता और वह HDD से तेज़ होता है?", listOf("Floppy Disk", "Magnetic Tape", "Solid State Drive (SSD)", "CD-ROM"), listOf("फ्लॉपी डिस्क", "मैग्नेटिक टेप", "सॉलिड स्टेट ड्राइव (SSD)", "CD-ROM"), 2, "SSDs use flash memory chips, making them much faster than spinning HDDs.", "SSD फ्लैश मेमोरी का उपयोग करता है और HDD से कई गुना तेज़ होता है।"),
    HomeQuickQuizQuestion("cs_13", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "What is the binary representation of decimal 13?", "दशमलव संख्या 13 का बाइनरी (Binary) रूप क्या है?", listOf("1011", "1100", "1101", "1110"), correctIndex = 2, explanationEn = "13 = 8 + 4 + 0 + 1 = 1101 in binary.", explanationHi = "13 = 8 + 4 + 0 + 1 = 1101 (बाइनरी में)।"),
    HomeQuickQuizQuestion("cs_14", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which high-speed memory sits between the CPU and RAM to reduce access latency?", "CPU और RAM के बीच डेटा एक्सेस तेज़ करने के लिए कौन-सी हाई-स्पीड मेमोरी होती है?", listOf("Virtual Memory", "Cache Memory", "Optical Disc", "EEPROM"), listOf("वर्चुअल मेमोरी", "कैश मेमोरी (Cache)", "ऑप्टिकल डिस्क", "EEPROM"), 1, "Cache (L1/L2/L3) uses fast SRAM to store frequently accessed instructions/data.", "कैश मेमोरी (SRAM) CPU और RAM के बीच बफर का कार्य करती है।"),
    HomeQuickQuizQuestion("cs_15", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which Excel function returns the arithmetic mean of numeric cells in a range?", "MS Excel में दी गई रेंज का औसत निकालने के लिए कौन-सा फ़ंक्शन उपयोग होता है?", listOf("=MEAN()", "=AVERAGE()", "=AVG()", "=MEDIAN()"), correctIndex = 1, explanationEn = "=AVERAGE(range) computes the arithmetic mean in Excel.", explanationHi = "MS Excel में औसत निकालने के लिए =AVERAGE() फ़ंक्शन का प्रयोग होता है।"),
    HomeQuickQuizQuestion("cs_16", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which data structure follows the LIFO (Last-In, First-Out) principle?", "कौन-सी डेटा संरचना LIFO (Last-In, First-Out) सिद्धांत का पालन करती है?", listOf("Queue", "Stack", "Linked List", "Binary Tree"), listOf("क्यू (Queue)", "स्टैक (Stack)", "लिंक्ड लिस्ट", "बाइनरी ट्री"), 1, "A Stack pushes and pops elements from the top (LIFO).", "स्टैक में अंतिम डाला गया तत्व सबसे पहले बाहर निकलता है (LIFO)।"),
    HomeQuickQuizQuestion("cs_17", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which data structure follows the FIFO (First-In, First-Out) principle?", "कौन-सी डेटा संरचना FIFO (First-In, First-Out) सिद्धांत पर काम करती है?", listOf("Stack", "Queue", "Heap", "Graph"), listOf("स्टैक (Stack)", "क्यू (Queue)", "हीप (Heap)", "ग्राफ"), 1, "A Queue processes elements in arrival order (FIFO).", "क्यू (Queue) में जो पहले आता है, वह पहले प्रोसेस होता है (FIFO)।"),
    HomeQuickQuizQuestion("cs_18", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which SQL command retrieves rows from a database table?", "डेटाबेस तालिका से डेटा प्राप्त करने के लिए किस SQL कमांड का उपयोग होता है?", listOf("INSERT", "UPDATE", "SELECT", "ALTER"), correctIndex = 2, explanationEn = "SELECT queries and returns matching rows from tables.", explanationHi = "SELECT कमांड डेटाबेस टेबल से रिकॉर्ड पढ़ने के लिए प्रयुक्त होता है।"),
    HomeQuickQuizQuestion("cs_19", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which logic gate outputs 1 ONLY when ALL inputs are 1?", "कौन-सा लॉजिक गेट तभी 1 आउटपुट देता है जब सभी इनपुट 1 हों?", listOf("OR gate", "XOR gate", "AND gate", "NAND gate"), listOf("OR गेट", "XOR गेट", "AND गेट", "NAND गेट"), 2, "An AND gate outputs 1 only when every input is 1.", "AND गेट केवल तभी 1 देता है जब उसके सभी इनपुट 1 हों।"),
    HomeQuickQuizQuestion("cs_20", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which system translates domain names (like example.com) into IP addresses?", "कौन-सी प्रणाली डोमेन नाम को IP पते में परिवर्तित करती है?", listOf("DHCP", "DNS", "SMTP", "FTP"), correctIndex = 1, explanationEn = "DNS (Domain Name System) resolves domain names to IP addresses.", explanationHi = "DNS (Domain Name System) डोमेन नाम को IP एड्रेस में बदलता है।"),
    HomeQuickQuizQuestion("cs_21", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "What is the hexadecimal equivalent of decimal 255?", "दशमलव 255 का हेक्साडेसिमल (Hexadecimal) मान क्या है?", listOf("EE", "F0", "FF", "100"), correctIndex = 2, explanationEn = "15 × 16 + 15 = 255, written as FF in hexadecimal.", explanationHi = "15 × 16 + 15 = 255, जिसे हेक्साडेसिमल में FF लिखा जाता है।"),
    HomeQuickQuizQuestion("cs_22", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which Excel symbol makes a cell reference absolute (e.g., \$A\$1) when copied?", "Excel में किसी सेल संदर्भ को स्थिर (Absolute) बनाने के लिए किस चिह्न का उपयोग होता है?", listOf("&", "$", "%", "!"), correctIndex = 1, explanationEn = "The dollar sign ($) locks column and/or row references in Excel.", explanationHi = "डॉलर चिह्न ($) पंक्ति और कॉलम के संदर्भ को लॉक (Absolute) करता है।"),
    HomeQuickQuizQuestion("cs_23", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which malware disguises itself as legitimate software to trick users into running it?", "कौन-सा मैलवेयर खुद को उपयोगी वैध सॉफ़्टवेयर बताकर उपयोगकर्ता को धोखा देता है?", listOf("Worm", "Trojan Horse", "Firewall", "Antivirus"), listOf("वॉर्म (Worm)", "ट्रोजन हॉर्स (Trojan Horse)", "फ़ायरवॉल", "एंटीवायरस"), 1, "A Trojan Horse hides malicious payload inside seemingly benign software.", "ट्रोजन हॉर्स वैध प्रोग्राम के वेश में छिपकर सिस्टम को नुकसान पहुँचाता है।"),
    HomeQuickQuizQuestion("cs_24", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which TCP port is the default for encrypted HTTPS web traffic?", "एन्क्रिप्टेड HTTPS वेब ट्रैफ़िक के लिए डिफ़ॉल्ट TCP पोर्ट कौन-सा है?", listOf("21", "80", "443", "8080"), correctIndex = 2, explanationEn = "HTTPS uses port 443 by default (plain HTTP uses port 80).", explanationHi = "HTTPS डिफ़ॉल्ट रूप से पोर्ट 443 और HTTP पोर्ट 80 का उपयोग करता है।"),
    HomeQuickQuizQuestion("cs_25", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which fastest CPU internal storage holds the instruction or operand being processed?", "CPU के अंदर सबसे तेज़ मेमोरी कौन-सी है जो वर्तमान निर्देश को रखती है?", listOf("Registers", "Hard Disk", "Optical Drive", "Virtual Memory"), listOf("रजिस्टर्स (Registers)", "हार्ड डिस्क", "ऑप्टिकल ड्राइव", "वर्चुअल मेमोरी"), 0, "CPU Registers provide single-cycle access directly inside the processor.", "CPU रजिस्टर्स प्रोसेसर के अंदर स्थित सबसे तेज़ मेमोरी होते हैं।"),
    HomeQuickQuizQuestion("cs_26", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "What is the worst-case time complexity of Binary Search on n sorted items?", "n क्रमबद्ध तत्वों पर Binary Search की अधिकतम (Worst-case) समय जटिलता क्या है?", listOf("O(1)", "O(log n)", "O(n)", "O(n log n)"), correctIndex = 1, explanationEn = "Binary search halves the search space each step: O(log n).", explanationHi = "बाइनरी सर्च हर चरण में खोज क्षेत्र को आधा कर देता है: O(log n)।"),
    HomeQuickQuizQuestion("cs_27", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "Which OSI model layer handles logical IP addressing and packet routing?", "OSI मॉडल की कौन-सी परत लॉजिकल IP एड्रेसिंग और राउटिंग संभालती है?", listOf("Physical Layer", "Data Link Layer", "Network Layer", "Application Layer"), listOf("फिजिकल लेयर", "डेटा लिंक लेयर", "नेटवर्क लेयर", "एप्लीकेशन लेयर"), 2, "Layer 3 (Network Layer) manages IP addressing and routing.", "लेयर 3 (Network Layer) IP एड्रेसिंग व पैकेट राउटिंग का कार्य करती है।"),
    HomeQuickQuizQuestion("cs_28", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "In relational databases, a column that uniquely identifies each row is called a:", "रिलेशनल डेटाबेस में प्रत्येक पंक्ति की विशिष्ट पहचान करने वाला कॉलम क्या कहलाता है?", listOf("Foreign Key", "Primary Key", "Index Alias", "Trigger"), listOf("फॉरेन की", "प्राइमरी की (Primary Key)", "इंडेक्स एलियास", "ट्रिगर"), 1, "A Primary Key uniquely identifies every record and cannot be NULL.", "प्राइमरी की प्रत्येक रिकॉर्ड को विशिष्ट बनाती है और NULL नहीं हो सकती।"),
    HomeQuickQuizQuestion("cs_29", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "What is Virtual Memory in an operating system?", "ऑपरेटिंग सिस्टम में 'वर्चुअल मेमोरी' (Virtual Memory) क्या है?", listOf("Cloud storage space", "Using disk space (paging) to extend apparent RAM", "Read-only firmware", "GPU shader cache"), listOf("क्लाउड स्टोरेज", "RAM की क्षमता बढ़ाने हेतु हार्ड डिस्क/SSD स्पेस का उपयोग", "केवल पढ़ने योग्य फर्मवेयर", "GPU शेडर कैश"), 1, "Virtual memory swaps inactive RAM pages to disk so large apps can run.", "वर्चुअल मेमोरी पेजिंग के माध्यम से डिस्क स्पेस को अस्थायी RAM की तरह उपयोग करती है।"),
    HomeQuickQuizQuestion("cs_30", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "Which divide-and-conquer sorting algorithm runs in O(n log n) worst-case time?", "कौन-सा डिवाइड-एंड-कॉन्कर सॉर्टिंग एल्गोरिदम worst-case में O(n log n) समय लेता है?", listOf("Bubble Sort", "Selection Sort", "Merge Sort", "Insertion Sort"), correctIndex = 2, explanationEn = "Merge Sort splits and merges sorted subarrays in O(n log n) time.", explanationHi = "Merge Sort हर स्थिति में O(n log n) समय जटिलता में डेटा सॉर्ट करता है।"),
    HomeQuickQuizQuestion("cs_31", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "What is a deadlock in operating systems?", "ऑपरेटिंग सिस्टम में 'डेडलॉक' (Deadlock) क्या होता है?", listOf("Fast CPU caching", "Processes waiting indefinitely for resources held by each other", "Disk compression", "Automatic garbage collection"), listOf("तेज़ CPU कैशिंग", "प्रोसेस द्वारा एक-दूसरे के संसाधनों का अनंत इंतजार", "डिस्क संपीड़न", "स्वचालित मेमोरी सफाई"), 1, "Deadlock occurs when circular resource dependencies block progress.", "जब प्रक्रियाएँ चक्रीय रूप से एक-दूसरे के संसाधनों की प्रतीक्षा में रुक जाती हैं।"),
    HomeQuickQuizQuestion("cs_32", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "In OOP, bundling data and methods together while restricting direct access is:", "OOP में डेटा और विधियों को एक साथ बाँधकर प्रत्यक्ष पहुँच सीमित करना क्या कहलाता है?", listOf("Polymorphism", "Encapsulation", "Recursion", "Inlining"), listOf("पॉलीमॉर्फिज़्म", "एन्कैप्सुलेशन (Encapsulation)", "रिकर्शन", "इनलाइनिंग"), 1, "Encapsulation combines state and behavior inside a class boundary.", "एन्कैप्सुलेशन डेटा और फंक्शन को क्लास में सुरक्षित रूप से संलग्न करता है।"),
    HomeQuickQuizQuestion("cs_33", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "Which protocol automatically assigns IP addresses to devices joining a network?", "नेटवर्क से जुड़ने वाले उपकरणों को स्वतः IP पता कौन-सा प्रोटोकॉल प्रदान करता है?", listOf("SMTP", "ARP", "DHCP", "SNMP"), correctIndex = 2, explanationEn = "DHCP (Dynamic Host Configuration Protocol) leases IP addresses dynamically.", explanationHi = "DHCP (Dynamic Host Configuration Protocol) उपकरणों को स्वतः IP एड्रेस देता है।"),
    HomeQuickQuizQuestion("cs_34", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "In Git, which command creates a local copy of a remote repository?", "Git में रिमोट रिपॉजिटरी की लोकल कॉपी बनाने के लिए किस कमांड का उपयोग होता है?", listOf("git commit", "git clone", "git merge", "git status"), correctIndex = 1, explanationEn = "git clone downloads a remote repository and its commit history.", explanationHi = "git clone रिमोट रिपॉजिटरी को लोकल मशीन पर डाउनलोड करता है।"),
    HomeQuickQuizQuestion("cs_35", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "Which Python built-in collection type is immutable?", "Python में कौन-सा अंतर्निहित संग्रह प्रकार अपरिवर्तनीय (Immutable) होता है?", listOf("list", "dict", "set", "tuple"), correctIndex = 3, explanationEn = "Tuples cannot be altered after creation, unlike lists, dicts, and sets.", explanationHi = "Tuple बनने के बाद बदला नहीं जा सकता, जबकि list, dict व set परिवर्तनीय हैं।"),
    HomeQuickQuizQuestion("cs_36", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "Which base-8 number system uses only digits 0 through 7?", "आधार-8 वाली किस संख्या प्रणाली में केवल 0 से 7 तक के अंक होते हैं?", listOf("Binary", "Octal", "Decimal", "Hexadecimal"), listOf("बाइनरी", "ऑक्टल (Octal)", "दशमलव", "हेक्साडेसिमल"), 1, "Octal uses base 8 (digits 0–7), where each digit represents 3 binary bits.", "ऑक्टल संख्या प्रणाली का आधार 8 होता है और इसमें 0 से 7 तक के अंक होते हैं।")
)

private fun quizPoolForSubject(subject: QuickQuizSubject): List<HomeQuickQuizQuestion> {
    return if (subject.isPoolAll) {
        HOME_QUIZ_QUESTION_BANK
    } else {
        HOME_QUIZ_QUESTION_BANK.filter { it.subject == subject }
    }
}

private fun defaultQuizSubjectForTrack(trackId: String?): QuickQuizSubject {
    return when (trackId) {
        "ssc", "railway", "banking" -> QuickQuizSubject.REASONING_APTITUDE
        else -> QuickQuizSubject.GENERAL
    }
}

private fun pickFreshQuizQuestions(
    subject: QuickQuizSubject,
    difficultyMode: QuizDifficultyMode,
    count: Int,
    answeredQuestionIds: Set<String>,
    onRecyclePoolIds: (Set<String>) -> Unit
): List<HomeQuickQuizQuestion> {
    val subjectPool = quizPoolForSubject(subject)
    val filteredPool = when (difficultyMode) {
        QuizDifficultyMode.PROGRESSIVE -> subjectPool
        QuizDifficultyMode.EASY -> subjectPool.filter { it.difficulty == QuizDifficulty.EASY }
        QuizDifficultyMode.MEDIUM -> subjectPool.filter { it.difficulty == QuizDifficulty.MEDIUM }
        QuizDifficultyMode.HARD -> subjectPool.filter { it.difficulty == QuizDifficulty.HARD }
    }.ifEmpty { subjectPool }

    val targetCount = count.coerceIn(1, filteredPool.size)
    val unseen = filteredPool.filter { it.id !in answeredQuestionIds }.shuffled()

    val selected = if (difficultyMode == QuizDifficultyMode.PROGRESSIVE) {
        val unseenByDiff = mapOf(
            QuizDifficulty.EASY to unseen.filter { it.difficulty == QuizDifficulty.EASY }.toMutableList(),
            QuizDifficulty.MEDIUM to unseen.filter { it.difficulty == QuizDifficulty.MEDIUM }.toMutableList(),
            QuizDifficulty.HARD to unseen.filter { it.difficulty == QuizDifficulty.HARD }.toMutableList()
        )
        val picked = mutableListOf<HomeQuickQuizQuestion>()
        val easyTarget = (targetCount * 0.35f).roundToInt().coerceAtLeast(1)
        val medTarget = (targetCount * 0.35f).roundToInt().coerceAtLeast(1)
        val hardTarget = (targetCount - easyTarget - medTarget).coerceAtLeast(1)

        repeat(easyTarget) {
            unseenByDiff[QuizDifficulty.EASY]?.removeFirstOrNull()?.let { picked += it }
        }
        repeat(medTarget) {
            if (picked.size < targetCount) {
                unseenByDiff[QuizDifficulty.MEDIUM]?.removeFirstOrNull()?.let { picked += it }
            }
        }
        repeat(hardTarget) {
            if (picked.size < targetCount) {
                unseenByDiff[QuizDifficulty.HARD]?.removeFirstOrNull()?.let { picked += it }
            }
        }
        if (picked.size < targetCount) {
            val remainingUnseen = unseen.filter { q -> picked.none { it.id == q.id } }
            picked += remainingUnseen.take(targetCount - picked.size)
        }
        if (picked.size < targetCount) {
            onRecyclePoolIds(filteredPool.map { it.id }.toSet())
            val recycled = filteredPool
                .filter { q -> picked.none { it.id == q.id } }
                .shuffled()
                .take(targetCount - picked.size)
            picked += recycled
        }
        picked.sortedBy { it.difficulty.order }
    } else {
        if (unseen.size >= targetCount) {
            unseen.take(targetCount)
        } else {
            val remainingNeeded = (targetCount - unseen.size).coerceAtLeast(0)
            val recycled = filteredPool.filter { it.id in answeredQuestionIds }.shuffled().take(remainingNeeded)
            onRecyclePoolIds(filteredPool.map { it.id }.toSet())
            (unseen + recycled).shuffled()
        }
    }
    return selected
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DailyQuickQuizModalSheet(
    activeTrack: StudyCategory?,
    answeredQuestionIds: Set<String>,
    onRecordAnsweredQuestion: (String) -> Unit,
    onRecyclePoolIds: (Set<String>) -> Unit,
    onQuizCompleted: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableStateOf(QuizSheetStep.SETUP) }
    var selectedSubject by remember(activeTrack?.id) {
        mutableStateOf(defaultQuizSubjectForTrack(activeTrack?.id))
    }
    var selectedLanguage by remember { mutableStateOf(QuizLanguage.ENGLISH) }
    var selectedDifficultyMode by remember { mutableStateOf(QuizDifficultyMode.PROGRESSIVE) }
    var selectedCount by remember { mutableIntStateOf(5) }
    var sessionQuestions by remember { mutableStateOf<List<HomeQuickQuizQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }

    val startNewQuizSession: () -> Unit = {
        val picked = pickFreshQuizQuestions(
            subject = selectedSubject,
            difficultyMode = selectedDifficultyMode,
            count = selectedCount,
            answeredQuestionIds = answeredQuestionIds,
            onRecyclePoolIds = onRecyclePoolIds
        )
        sessionQuestions = picked
        currentIndex = 0
        selectedOption = null
        score = 0
        step = QuizSheetStep.IN_PROGRESS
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
                .padding(horizontal = 22.dp, vertical = 12.dp)
                .testTag("home_quick_quiz_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (step) {
                            QuizSheetStep.SETUP -> "Daily Quick Quiz"
                            QuizSheetStep.IN_PROGRESS -> "${selectedSubject.label} Quiz"
                            QuizSheetStep.SUMMARY -> "${selectedSubject.label} • Results"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (step) {
                            QuizSheetStep.SETUP -> "Bilingual EN + HI • Easy → Hard non-repeating bank"
                            QuizSheetStep.IN_PROGRESS -> "Tap the best option for instant feedback"
                            QuizSheetStep.SUMMARY -> "Practice set completed • Added to 7-day trend"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (step == QuizSheetStep.IN_PROGRESS && sessionQuestions.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                selectedLanguage = when (selectedLanguage) {
                                    QuizLanguage.ENGLISH -> QuizLanguage.HINDI
                                    QuizLanguage.HINDI -> QuizLanguage.BILINGUAL
                                    QuizLanguage.BILINGUAL -> QuizLanguage.ENGLISH
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_quiz_translate_toggle")
                        ) {
                            Text(
                                text = "अ / A • ${selectedLanguage.badge}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        StatusPill(
                            text = "${currentIndex + 1}/${sessionQuestions.size}",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_quiz_close_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close quiz",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (step) {
                QuizSheetStep.SETUP -> {
                    val subjectPool = remember(selectedSubject, selectedDifficultyMode) {
                        val base = quizPoolForSubject(selectedSubject)
                        when (selectedDifficultyMode) {
                            QuizDifficultyMode.PROGRESSIVE -> base
                            QuizDifficultyMode.EASY -> base.filter { it.difficulty == QuizDifficulty.EASY }
                            QuizDifficultyMode.MEDIUM -> base.filter { it.difficulty == QuizDifficulty.MEDIUM }
                            QuizDifficultyMode.HARD -> base.filter { it.difficulty == QuizDifficulty.HARD }
                        }.ifEmpty { base }
                    }
                    val unseenCount = remember(subjectPool, answeredQuestionIds) {
                        subjectPool.count { it.id !in answeredQuestionIds }
                    }

                    Text(
                        text = "Quiz Language",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuizLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { selectedLanguage = lang },
                                label = { Text(lang.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f),
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_quiz_lang_${lang.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }

                    Text(
                        text = "Select Subject",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickQuizSubject.entries.forEach { subject ->
                            FilterChip(
                                selected = selectedSubject == subject,
                                onClick = { selectedSubject = subject },
                                label = {
                                    Text(
                                        text = subject.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_quiz_subject_${subject.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }

                    Text(
                        text = "Difficulty Order",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuizDifficultyMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedDifficultyMode == mode,
                                onClick = { selectedDifficultyMode = mode },
                                label = { Text(mode.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_quiz_diff_${mode.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }

                    Text(
                        text = "Number of Questions",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 20).chunked(2).forEach { rowCounts ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowCounts.forEach { count ->
                                    val isSelected = selectedCount == count
                                    Surface(
                                        onClick = { selectedCount = count },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                StudyVerseTheme.extended.cardBorder
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_quiz_count_$count")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = "$count Questions",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${subjectPool.size} bilingual questions • $unseenCount fresh unseen remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    GradientPrimaryButton(
                        text = "Start Quiz",
                        onClick = startNewQuizSession,
                        icon = Icons.Rounded.PlayArrow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_quiz_start_button")
                    )
                }

                QuizSheetStep.IN_PROGRESS -> {
                    val q = sessionQuestions.getOrNull(currentIndex)
                    if (q != null) {
                        LinearProgressIndicator(
                            progress = { (currentIndex + 1).toFloat() / sessionQuestions.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = q.subject.label,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                StatusPill(
                                    text = if (selectedLanguage == QuizLanguage.HINDI) q.difficulty.hiLabel else q.difficulty.label,
                                    color = Color(q.difficulty.colorHex)
                                )
                            }
                            Text(
                                text = "Score: $score / ${sessionQuestions.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        StudyVerseCard(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = q.localizedPrompt(selectedLanguage),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            q.optionsEn.indices.forEach { idx ->
                                val optionText = q.localizedOption(idx, selectedLanguage)
                                val hasAnswered = selectedOption != null
                                val isSelected = selectedOption == idx
                                val isCorrect = idx == q.correctIndex
                                val correctGreen = Color(0xFF10B981)
                                val wrongRed = Color(0xFFEF4444)

                                val borderColor = when {
                                    hasAnswered && isCorrect -> correctGreen
                                    hasAnswered && isSelected && !isCorrect -> wrongRed
                                    else -> StudyVerseTheme.extended.cardBorder
                                }
                                val bgColor = when {
                                    hasAnswered && isCorrect -> correctGreen.copy(alpha = 0.14f)
                                    hasAnswered && isSelected && !isCorrect -> wrongRed.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surface
                                }

                                Surface(
                                    onClick = {
                                        if (!hasAnswered) {
                                            selectedOption = idx
                                            onRecordAnsweredQuestion(q.id)
                                            if (idx == q.correctIndex) {
                                                score += 1
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = bgColor,
                                    border = BorderStroke(1.5.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_quiz_option_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${('A' + idx)}. $optionText",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected || (hasAnswered && isCorrect)) FontWeight.SemiBold else FontWeight.Normal
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hasAnswered && isCorrect) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Correct option",
                                                tint = correctGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else if (hasAnswered && isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Incorrect option",
                                                tint = wrongRed,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedOption != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = q.localizedExplanation(selectedLanguage),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }

                            GradientPrimaryButton(
                                text = if (currentIndex == sessionQuestions.lastIndex) "View Score" else "Next Question",
                                onClick = {
                                    if (currentIndex < sessionQuestions.lastIndex) {
                                        currentIndex += 1
                                        selectedOption = null
                                    } else {
                                        onQuizCompleted(score, sessionQuestions.size)
                                        step = QuizSheetStep.SUMMARY
                                    }
                                },
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_quiz_next_button")
                            )
                        }
                    }
                }

                QuizSheetStep.SUMMARY -> {
                    val total = sessionQuestions.size.coerceAtLeast(1)
                    val accuracy = ((score.toFloat() / total.toFloat()) * 100f).roundToInt()
                    StudyVerseCard(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "Quiz score",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Score: $score / $total",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$accuracy% Accuracy • ${if (accuracy >= 75) "Great mastery!" else "Solid practice — keep going!"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    GradientPrimaryButton(
                        text = "New Quiz (Fresh Questions)",
                        onClick = startNewQuizSession,
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_quiz_new_fresh_button")
                    )

                    OutlinedButton(
                        onClick = {
                            selectedOption = null
                            step = QuizSheetStep.SETUP
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("home_quiz_change_subject_button")
                    ) {
                        Text("Change Subject")
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private enum class FormulaSubjectCategory(val label: String) {
    COMPUTER_EXCEL("Computer & Excel"),
    MATHS("Maths"),
    REASONING_APTITUDE("Reasoning & Aptitude"),
    PHYSICS("Physics"),
    CHEMISTRY("Chemistry")
}

private data class StudyFormulaEntry(
    val title: String,
    val expression: String,
    val note: String
)

private val QUICK_FORMULAS_BY_CATEGORY: Map<FormulaSubjectCategory, List<StudyFormulaEntry>> = mapOf(
    FormulaSubjectCategory.COMPUTER_EXCEL to listOf(
        StudyFormulaEntry("MS Excel Lookup (VLOOKUP & INDEX-MATCH)", "=VLOOKUP(key, table, colIndex, FALSE)   |   =INDEX(retRange, MATCH(key, lookupRange, 0))", "Use FALSE / 0 for exact match lookups"),
        StudyFormulaEntry("Conditional Totals (SUMIFS & COUNTIFS)", "=SUMIFS(sumRange, critRange1, crit1)   |   =COUNTIFS(range1, crit1)", "Multi-criteria Excel aggregation"),
        StudyFormulaEntry("Multi-Branch Logic (IF & IFS)", "=IF(cond, trueVal, falseVal)   |   =IFS(c1, v1, c2, v2, TRUE, default)", "Evaluates conditions cleanly left-to-right"),
        StudyFormulaEntry("Cell Locking & Text Formulas", "Absolute: \$A\$1   |   Mixed: \$A1 or A\$1   |   =CONCAT(A1, \" \", B1)", "F4 key toggles absolute/relative references"),
        StudyFormulaEntry("Binary & Storage Units", "1 Byte = 8 Bits   |   1 KB = 1024 B   |   1 MB = 1024 KB   |   1 GB = 1024 MB", "n bits represent 2ⁿ distinct states")
    ),
    FormulaSubjectCategory.MATHS to listOf(
        StudyFormulaEntry("Quadratic Roots & Discriminant", "x = (−b ± √(b² − 4ac)) / 2a   |   D = b² − 4ac", "Roots of ax² + bx + c = 0"),
        StudyFormulaEntry("Trigonometric Identities", "sin²θ + cos²θ = 1   |   1 + tan²θ = sec²θ", "1 + cot²θ = cosec²θ"),
        StudyFormulaEntry("Arithmetic Progression (AP)", "aₙ = a + (n − 1)d   |   Sₙ = n/2 [2a + (n − 1)d]", "nth term and sum of first n terms"),
        StudyFormulaEntry("Coordinate Distance & Midpoint", "d = √((x₂ − x₁)² + (y₂ − y₁)²)   |   M = ((x₁+x₂)/2, (y₁+y₂)/2)", "2D Cartesian geometry"),
        StudyFormulaEntry("Circle, Cylinder & Sphere", "Circle Area = πr²   |   Cylinder Vol = πr²h   |   Sphere Vol = (4/3)πr³", "Essential mensuration formulas")
    ),
    FormulaSubjectCategory.REASONING_APTITUDE to listOf(
        StudyFormulaEntry("Percentage & Successive Change", "% Change = ((New − Old) / Old) × 100", "Net % of a% then b% = a + b + (ab / 100)"),
        StudyFormulaEntry("Profit, Loss & Discount", "Profit % = (Profit / CP) × 100   |   SP = MP × (1 − D%/100)", "Always calculate profit/loss on Cost Price (CP)"),
        StudyFormulaEntry("Simple & Compound Interest", "SI = (P·R·T) / 100   |   A = P(1 + R/100)ᵀ", "Compound Interest CI = A − P"),
        StudyFormulaEntry("Speed, Trains & Boats", "x m/s = x × (18/5) km/h   |   Avg Speed = 2xy / (x + y)", "Still-water boat speed = (Down + Up) / 2"),
        StudyFormulaEntry("Clock Angle & Ranking", "Angle = |30H − 5.5M|°   |   Total = Left + Right − 1", "Quick shortcuts for clock and row-ranking questions")
    ),
    FormulaSubjectCategory.PHYSICS to listOf(
        StudyFormulaEntry("Equations of Motion", "v = u + at   |   s = ut + ½at²   |   v² − u² = 2as", "Uniform linear acceleration"),
        StudyFormulaEntry("Force & Momentum", "F = m × a   |   p = m × v   |   Impulse = F × Δt", "Newton's Second Law & impulse"),
        StudyFormulaEntry("Ohm's Law & Electrical Power", "V = I × R   |   P = V × I = I²R = V²/R", "DC circuits and heating power"),
        StudyFormulaEntry("Work, Kinetic & Potential Energy", "W = F·d·cosθ   |   KE = ½mv²   |   PE = mgh", "Measured in Joules (J)"),
        StudyFormulaEntry("Lens & Mirror Equations", "1/f = 1/v − 1/u (Lens)   |   1/f = 1/v + 1/u (Mirror)", "Use Cartesian sign convention")
    ),
    FormulaSubjectCategory.CHEMISTRY to listOf(
        StudyFormulaEntry("Ideal Gas Equation", "P·V = n·R·T", "R = 8.314 J/(mol·K) = 0.0821 L·atm/(mol·K)"),
        StudyFormulaEntry("Molarity & Molality", "M = moles / Solution Vol (L)   |   m = moles / Solvent Mass (kg)", "Standard concentration units"),
        StudyFormulaEntry("Mole Concept", "n = Mass / Molar Mass = N / Nₐ", "Nₐ = 6.022 × 10²³ mol⁻¹"),
        StudyFormulaEntry("pH & Ionic Product of Water", "pH = −log₁₀[H⁺]   |   pH + pOH = 14", "At 25°C (298 K)"),
        StudyFormulaEntry("Gas Laws", "P₁V₁ = P₂V₂ (const T)   |   V₁/T₁ = V₂/T₂ (const P)", "Boyle's and Charles's laws (T in Kelvin)")
    )
)

private val HOME_FORMULA_QUIZ_BANK: List<HomeQuickQuizQuestion> = listOf(
    // MS Excel & Computer Formulas (10)
    HomeQuickQuizQuestion("fq_01", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "In MS Excel, which 4th argument in =VLOOKUP(A2, D2:F20, 3, ___) forces an exact match?", "MS Excel में =VLOOKUP(A2, D2:F20, 3, ___) में सटीक मिलान (Exact Match) के लिए 4था मान क्या होता है?", listOf("TRUE", "FALSE", "1", "EXACT"), correctIndex = 1, explanationEn = "FALSE (or 0) tells VLOOKUP to perform an exact match instead of approximate.", explanationHi = "FALSE (या 0) VLOOKUP को सटीक मिलान करने का निर्देश देता है।"),
    HomeQuickQuizQuestion("fq_02", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which Excel pair replaces VLOOKUP when looking up values to the LEFT of the key column?", "कुंजी कॉलम के बाईं ओर से मान खोजने के लिए VLOOKUP के स्थान पर किस Excel जोड़ी का उपयोग होता है?", listOf("SUM + COUNT", "INDEX + MATCH", "IF + OR", "LEFT + MID"), correctIndex = 1, explanationEn = "INDEX(returnRange, MATCH(key, lookupRange, 0)) works in any column direction.", explanationHi = "INDEX + MATCH किसी भी दिशा (बाएँ या दाएँ) से मान खोज सकता है।"),
    HomeQuickQuizQuestion("fq_03", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which Excel function adds cells that satisfy multiple conditions simultaneously?", "एक साथ कई शर्तों के आधार पर सेल का योग करने के लिए कौन-सा Excel फ़ंक्शन उपयोग होता है?", listOf("=SUMIF()", "=SUMIFS()", "=COUNTIF()", "=DSUMIF()"), correctIndex = 1, explanationEn = "=SUMIFS(sumRange, criteriaRange1, criteria1, ...) supports multiple criteria.", explanationHi = "=SUMIFS() एक से अधिक शर्तों के साथ योग करता है।"),
    HomeQuickQuizQuestion("fq_04", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "Which modern Excel function checks multiple conditions in order without nested IFs?", "नेस्टेड IF के बिना क्रम में कई शर्तें जाँचने वाला Excel फ़ंक्शन कौन-सा है?", listOf("=AND()", "=IFS()", "=CHOOSE()", "=MATCH()"), correctIndex = 1, explanationEn = "=IFS(cond1, val1, cond2, val2, ...) evaluates conditions sequentially.", explanationHi = "=IFS() बिना नेस्टिंग के क्रमशः कई शर्तों की जाँच करता है।"),
    HomeQuickQuizQuestion("fq_05", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "If a formula has \$B\$5 and is copied two rows down and one column right, what does \$B\$5 become?", "यदि किसी सूत्र में \$B\$5 को दो पंक्ति नीचे व एक कॉलम दाएँ कॉपी किया जाए, तो वह क्या बनेगा?", listOf("\$C\$7", "B7", "\$B\$5", "C\$5"), correctIndex = 2, explanationEn = "Both column B and row 5 have $ locks, so the absolute reference stays \$B\$5.", explanationHi = "कॉलम व पंक्ति दोनों पर $ लगा होने से \$B\$5 अपरिवर्तित रहता है।"),
    HomeQuickQuizQuestion("fq_06", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "Which Excel shortcut key cycles a cell reference through A1 → \$A\$1 → A\$1 → \$A1?", "Excel में A1 → \$A\$1 → A\$1 → \$A1 बदलने की शॉर्टकट कुंजी क्या है?", listOf("F2", "F4", "F7", "F9"), correctIndex = 1, explanationEn = "Pressing F4 while editing a cell reference cycles absolute/mixed reference locks.", explanationHi = "F4 कुंजी सेल संदर्भ में $ (Absolute/Mixed) लॉक बदलती है।"),
    HomeQuickQuizQuestion("fq_07", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.EASY, "How many distinct values can be represented using 6 binary bits?", "6 बाइनरी बिट्स से कितनी भिन्न संख्याएँ/मान दर्शाए जा सकते हैं?", listOf("32", "64", "128", "256"), correctIndex = 1, explanationEn = "n bits represent 2ⁿ values, so 2⁶ = 64.", explanationHi = "n बिट्स से 2ⁿ मान बनते हैं, अतः 2⁶ = 64।"),
    HomeQuickQuizQuestion("fq_08", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.MEDIUM, "How many Megabytes (MB) equal 4 Gigabytes (GB) in binary storage?", "बाइनरी स्टोरेज में 4 गीगाबाइट (GB) कितने मेगाबाइट (MB) के बराबर होते हैं?", listOf("4000 MB", "4096 MB", "2048 MB", "1024 MB"), listOf("4000 MB", "4096 MB", "2048 MB", "1024 MB"), 1, "1 GB = 1024 MB, so 4 GB = 4 × 1024 = 4096 MB.", "1 GB = 1024 MB होता है, अतः 4 GB = 4096 MB।"),
    HomeQuickQuizQuestion("fq_09", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "What does the Excel formula =COUNTIF(A1:A10, \">50\") return?", "Excel फॉर्मूला =COUNTIF(A1:A10, \">50\") क्या परिणाम देता है?", listOf("Sum of cells > 50", "Number of cells in A1:A10 greater than 50", "Average of cells > 50", "Maximum value > 50"), listOf("50 से बड़े मानों का योग", "A1:A10 में 50 से बड़ी संख्याओं की गिनती", "50 से बड़े मानों का औसत", "अधिकतम मान"), 1, "COUNTIF counts how many cells in the range satisfy the given criterion.", "COUNTIF रेंज में शर्त पूरा करने वाले सेलों की संख्या गिनता है।"),
    HomeQuickQuizQuestion("fq_10", QuickQuizSubject.COMPUTER_SCIENCE, QuizDifficulty.HARD, "In a binary-to-decimal conversion, what is the decimal value of (10110)₂?", "बाइनरी संख्या (10110)₂ का दशमलव मान क्या होगा?", listOf("18", "20", "22", "26"), correctIndex = 2, explanationEn = "1×16 + 0×8 + 1×4 + 1×2 + 0×1 = 16 + 4 + 2 = 22.", explanationHi = "16 + 0 + 4 + 2 + 0 = 22।"),
    // Algebra & Trigonometry Formulas (10)
    HomeQuickQuizQuestion("fq_11", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "What is the expansion of the algebraic identity (a + b)² − (a − b)²?", "बीजगणितीय सर्वसमिका (a + b)² − (a − b)² का मान क्या होता है?", listOf("2(a² + b²)", "4ab", "2ab", "a² − b²"), correctIndex = 1, explanationEn = "(a² + 2ab + b²) − (a² − 2ab + b²) = 4ab.", explanationHi = "(a + b)² − (a − b)² = 4ab होता है।"),
    HomeQuickQuizQuestion("fq_12", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "Which algebraic identity equals (a³ − b³)?", "(a³ − b³) किस सर्वसमिका के बराबर होता है?", listOf("(a − b)(a² + ab + b²)", "(a − b)(a² − ab + b²)", "(a + b)(a² − ab + b²)", "(a − b)³"), correctIndex = 0, explanationEn = "a³ − b³ = (a − b)(a² + ab + b²).", explanationHi = "a³ − b³ = (a − b)(a² + ab + b²) होता है।"),
    HomeQuickQuizQuestion("fq_13", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "If the discriminant D = b² − 4ac of a quadratic equation is negative (D < 0), its roots are:", "यदि द्विघात समीकरण का विविक्तकर D = b² − 4ac ऋणात्मक (D < 0) हो, तो मूल कैसे होंगे?", listOf("Real and equal", "Real and distinct", "Complex / Non-real", "Always zero"), listOf("वास्तविक व समान", "वास्तविक व भिन्न", "काल्पनिक / अवास्तविक", "सदैव शून्य"), 2, "D < 0 places a negative number under the square root, giving complex roots.", "D < 0 होने पर मूल काल्पनिक (Non-real) होते हैं।"),
    HomeQuickQuizQuestion("fq_14", QuickQuizSubject.MATHEMATICS, QuizDifficulty.EASY, "Using sin²θ + cos²θ = 1, what is sec²θ − tan²θ equal to?", "sin²θ + cos²θ = 1 की तरह, sec²θ − tan²θ का मान क्या होता है?", listOf("0", "1", "−1", "2"), correctIndex = 1, explanationEn = "Since 1 + tan²θ = sec²θ, rearranging gives sec²θ − tan²θ = 1.", explanationHi = "1 + tan²θ = sec²θ से sec²θ − tan²θ = 1 होता है।"),
    HomeQuickQuizQuestion("fq_15", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "If tan θ = 4/3 (acute angle), what is sin θ?", "यदि न्यूनकोण θ के लिए tan θ = 4/3 है, तो sin θ का मान क्या होगा?", listOf("3/5", "4/5", "3/4", "5/4"), correctIndex = 1, explanationEn = "Opposite = 4, Adjacent = 3 → Hypotenuse = 5, so sin θ = 4/5.", explanationHi = "लंब = 4, आधार = 3 तो कर्ण = 5, अतः sin θ = 4/5।"),
    HomeQuickQuizQuestion("fq_16", QuickQuizSubject.MATHEMATICS, QuizDifficulty.HARD, "What is the formula for the sum of the first n natural numbers (1 + 2 + ... + n)?", "प्रथम n प्राकृतिक संख्याओं (1 + 2 + ... + n) के योग का सूत्र क्या है?", listOf("n(n − 1)/2", "n(n + 1)/2", "n²", "n(n + 1)(2n + 1)/6"), correctIndex = 1, explanationEn = "Sum of first n natural numbers = n(n + 1)/2.", explanationHi = "प्रथम n प्राकृतिक संख्याओं का योग = n(n + 1)/2 होता है।"),
    HomeQuickQuizQuestion("fq_17", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "What is the Curved Surface Area (CSA) of a right circular cylinder of radius r and height h?", "त्रिज्या r और ऊँचाई h वाले बेलन का वक्र पृष्ठीय क्षेत्रफल (CSA) क्या है?", listOf("πr²h", "2πrh", "2πr(r + h)", "πrl"), correctIndex = 1, explanationEn = "Curved surface area of cylinder = 2πrh; Total surface area = 2πr(r + h).", explanationHi = "बेलन का वक्र पृष्ठीय क्षेत्रफल = 2πrh होता है।"),
    HomeQuickQuizQuestion("fq_18", QuickQuizSubject.MATHEMATICS, QuizDifficulty.MEDIUM, "What is the Volume of a right circular cone of radius r and height h?", "त्रिज्या r और ऊँचाई h वाले शंकु (Cone) का आयतन क्या होता है?", listOf("πr²h", "(1/3)πr²h", "(4/3)πr³", "(2/3)πr³"), correctIndex = 1, explanationEn = "Volume of a cone is one-third of a cylinder: (1/3)πr²h.", explanationHi = "शंकु का आयतन बेलन के आयतन का एक-तिहाई (1/3)πr²h होता है।"),
    HomeQuickQuizQuestion("fq_19", QuickQuizSubject.MATHEMATICS, QuizDifficulty.HARD, "What is the Total Surface Area (TSA) of a solid hemisphere of radius r?", "त्रिज्या r वाले ठोस अर्धगोले का कुल पृष्ठीय क्षेत्रफल (TSA) क्या है?", listOf("2πr²", "3πr²", "4πr²", "(2/3)πr³"), correctIndex = 1, explanationEn = "Curved area (2πr²) + flat circular base (πr²) = 3πr².", explanationHi = "वक्र पृष्ठ (2πr²) + आधार वृत्त (πr²) = 3πr²।"),
    HomeQuickQuizQuestion("fq_20", QuickQuizSubject.MATHEMATICS, QuizDifficulty.HARD, "If the diagonal of a cube is 6√3 cm, what is its volume?", "यदि एक घन का विकर्ण 6√3 सेमी है, तो उसका आयतन क्या होगा?", listOf("108 cm³", "196 cm³", "216 cm³", "324 cm³"), listOf("108 सेमी³", "196 सेमी³", "216 सेमी³", "324 सेमी³"), 2, "Diagonal = a√3 = 6√3 → side a = 6 cm, so Volume = 6³ = 216 cm³.", "विकर्ण = a√3 = 6√3 से भुजा a = 6 सेमी, अतः आयतन = 6³ = 216 सेमी³।"),
    // Percentage, Profit-Loss, SI/CI & Clock/Calendar Formulas (12)
    HomeQuickQuizQuestion("fq_21", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "Discount percentage on Marked Price (MP) and Selling Price (SP) is always computed on:", "अंकित मूल्य (MP) और विक्रय मूल्य (SP) पर छूट प्रतिशत हमेशा किस पर निकाला जाता है?", listOf("Cost Price", "Marked Price", "Selling Price", "Profit"), listOf("क्रय मूल्य (CP)", "अंकित मूल्य (MP)", "विक्रय मूल्य (SP)", "लाभ"), 1, "Discount % = ((MP − SP) / MP) × 100.", "छूट % हमेशा अंकित मूल्य (MP) पर गिना जाता है।"),
    HomeQuickQuizQuestion("fq_22", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "Two successive discounts of 20% and 10% equal what single effective discount?", "20% और 10% की दो क्रमिक छूट किस एकल छूट के बराबर हैं?", listOf("30%", "28%", "26%", "25%"), correctIndex = 1, explanationEn = "Effective discount = 20 + 10 − (20×10)/100 = 28%.", explanationHi = "समतुल्य छूट = 20 + 10 − (200/100) = 28%।"),
    HomeQuickQuizQuestion("fq_23", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "Which formula gives Cost Price (CP) from Selling Price (SP) at a P% profit?", "P% लाभ होने पर विक्रय मूल्य (SP) से क्रय मूल्य (CP) निकालने का सूत्र क्या है?", listOf("SP × (100 + P) / 100", "SP × 100 / (100 + P)", "SP × 100 / (100 − P)", "SP − P"), correctIndex = 1, explanationEn = "Since SP = CP × (100 + P)/100, CP = SP × 100 / (100 + P).", explanationHi = "CP = SP × 100 / (100 + P) होता है।"),
    HomeQuickQuizQuestion("fq_24", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "If a sum doubles in 8 years at Simple Interest, what is the annual interest rate?", "यदि कोई धनराशि साधारण ब्याज पर 8 वर्षों में दोगुनी हो जाती है, तो वार्षिक दर क्या है?", listOf("10%", "12.5%", "15%", "20%"), correctIndex = 1, explanationEn = "SI = P for T = 8 → R = (100 × 1) / 8 = 12.5%.", explanationHi = "ब्याज = मूलधन, अतः R = 100 / 8 = 12.5%।"),
    HomeQuickQuizQuestion("fq_25", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.HARD, "What is the difference between Compound Interest and Simple Interest on P at R% for 2 years?", "P राशि पर R% दर से 2 वर्षों के CI और SI के अंतर का सूत्र क्या है?", listOf("P(R/100)", "P(R/100)²", "2P(R/100)", "P(R/100)³"), correctIndex = 1, explanationEn = "For 2 years, CI − SI = P × (R / 100)².", explanationHi = "2 वर्षों के लिए CI − SI = P × (R / 100)² होता है।"),
    HomeQuickQuizQuestion("fq_26", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "Using Angle = |30H − 5.5M|°, what is the angle between clock hands at 4:20?", "सूत्र |30H − 5.5M|° से 4:20 बजे घड़ी की सुइयों के बीच का कोण क्या होगा?", listOf("0°", "10°", "20°", "30°"), correctIndex = 1, explanationEn = "|30(4) − 5.5(20)| = |120 − 110| = 10°.", explanationHi = "|30×4 − 5.5×20| = |120 − 110| = 10°।"),
    HomeQuickQuizQuestion("fq_27", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "How many odd days are in one ordinary (non-leap) year of 365 days?", "365 दिनों के एक सामान्य वर्ष में कितने विषम दिन (Odd Days) होते हैं?", listOf("0", "1", "2", "3"), correctIndex = 1, explanationEn = "365 = 52 weeks + 1 day, so 1 odd day (leap year has 2).", explanationHi = "365 = 52 सप्ताह + 1 दिन, अतः 1 विषम दिन (लीप वर्ष में 2)।"),
    HomeQuickQuizQuestion("fq_28", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.MEDIUM, "A car goes A→B at 40 km/h and returns B→A at 60 km/h. What is its average speed?", "एक कार A से B 40 किमी/घंटा व वापस 60 किमी/घंटा से आती है। औसत चाल क्या है?", listOf("48 km/h", "50 km/h", "52 km/h", "45 km/h"), listOf("48 किमी/घंटा", "50 किमी/घंटा", "52 किमी/घंटा", "45 किमी/घंटा"), 0, "Equal-distance Avg Speed = 2xy/(x+y) = (2×40×60)/100 = 48 km/h.", "समान दूरी हेतु औसत चाल = 2xy/(x+y) = 4800/100 = 48 किमी/घंटा।"),
    HomeQuickQuizQuestion("fq_29", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.EASY, "To convert speed from km/h to m/s, multiply by which fraction?", "किमी/घंटा को मीटर/सेकंड में बदलने के लिए किस भिन्न से गुणा किया जाता है?", listOf("18/5", "5/18", "10/3", "3/10"), correctIndex = 1, explanationEn = "1 km/h = 1000 m / 3600 s = 5/18 m/s.", explanationHi = "1 किमी/घंटा = 1000/3600 = 5/18 मी/से।"),
    HomeQuickQuizQuestion("fq_30", QuickQuizSubject.REASONING_APTITUDE, QuizDifficulty.HARD, "How many times do the hour and minute hands of a clock coincide (0°) in 12 hours?", "12 घंटों में घड़ी की घंटे व मिनट की सुइयाँ कितनी बार एक साथ (0°) आती हैं?", listOf("10", "11", "12", "22"), correctIndex = 1, explanationEn = "They coincide 11 times in 12 hours (and 22 times in 24 hours).", explanationHi = "12 घंटों में 11 बार (और 24 घंटों में 22 बार) सुइयाँ मिलती हैं।"),
    HomeQuickQuizQuestion("fq_31", QuickQuizSubject.PHYSICS, QuizDifficulty.MEDIUM, "Using P = V²/R, if voltage across a fixed resistor is doubled, electrical power becomes:", "सूत्र P = V²/R से यदि किसी प्रतिरोध पर वोल्टेज दोगुना हो जाए, तो शक्ति कितनी हो जाएगी?", listOf("Half", "Double", "Four times", "Unchanged"), listOf("आधी", "दोगुनी", "चार गुनी", "अपरिवर्तित"), 2, "Power varies as V², so doubling V quadruples power (2² = 4×).", "शक्ति V² के समानुपाती है, अतः वोल्टेज दोगुना करने पर शक्ति 4 गुनी हो जाती है।"),
    HomeQuickQuizQuestion("fq_32", QuickQuizSubject.CHEMISTRY, QuizDifficulty.HARD, "In the Ideal Gas Law PV = nRT, if temperature T (in Kelvin) doubles at constant volume and moles, pressure P:", "आदर्श गैस समीकरण PV = nRT में स्थिर आयतन पर केल्विन ताप T दोगुना करने पर दाब P:", listOf("Halves", "Doubles", "Quadruples", "Remains same"), listOf("आधा होगा", "दोगुना होगा", "चार गुना होगा", "समान रहेगा"), 1, "At constant V and n, P is directly proportional to absolute temperature T.", "स्थिर आयतन पर दाब P, परम ताप T के सीधे समानुपाती होता है।")
)

private fun pickFreshFormulaQuestions(
    count: Int,
    answeredFormulaIds: Set<String>,
    onRecycleFormulaPoolIds: (Set<String>) -> Unit
): List<HomeQuickQuizQuestion> {
    val pool = HOME_FORMULA_QUIZ_BANK
    val targetCount = count.coerceIn(1, pool.size)
    val unseen = pool.filter { it.id !in answeredFormulaIds }.shuffled()
    if (unseen.size >= targetCount) {
        return unseen.take(targetCount)
    }
    val remaining = (targetCount - unseen.size).coerceAtLeast(0)
    val recycled = pool.filter { it.id in answeredFormulaIds }.shuffled().take(remaining)
    onRecycleFormulaPoolIds(pool.map { it.id }.toSet())
    return (unseen + recycled).shuffled()
}

private enum class FormulaSheetMode {
    REFERENCE,
    QUIZ_SETUP,
    QUIZ_ACTIVE,
    QUIZ_SUMMARY
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickFormulasModalSheet(
    answeredFormulaIds: Set<String>,
    onRecordAnsweredFormula: (String) -> Unit,
    onRecycleFormulaPoolIds: (Set<String>) -> Unit,
    onQuizCompleted: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(FormulaSheetMode.REFERENCE) }
    var selectedCategory by remember { mutableStateOf(FormulaSubjectCategory.COMPUTER_EXCEL) }
    var selectedLanguage by remember { mutableStateOf(QuizLanguage.ENGLISH) }
    var selectedCount by remember { mutableIntStateOf(5) }
    var quizQuestions by remember { mutableStateOf<List<HomeQuickQuizQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }

    val startFormulaQuiz: () -> Unit = {
        quizQuestions = pickFreshFormulaQuestions(
            count = selectedCount,
            answeredFormulaIds = answeredFormulaIds,
            onRecycleFormulaPoolIds = onRecycleFormulaPoolIds
        )
        currentIndex = 0
        selectedOption = null
        score = 0
        mode = FormulaSheetMode.QUIZ_ACTIVE
    }

    val formulas = QUICK_FORMULAS_BY_CATEGORY[selectedCategory].orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp)
                .testTag("home_quick_formulas_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (mode) {
                            FormulaSheetMode.REFERENCE -> "Quick Formulas Reference"
                            FormulaSheetMode.QUIZ_SETUP -> "Practice Formula Quiz"
                            FormulaSheetMode.QUIZ_ACTIVE -> "Formula Quiz"
                            FormulaSheetMode.QUIZ_SUMMARY -> "Formula Quiz • Results"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (mode) {
                            FormulaSheetMode.REFERENCE -> "High-yield equations and Excel shortcuts for rapid revision."
                            FormulaSheetMode.QUIZ_SETUP -> "32 unique bilingual formula MCQs • non-repeating pool"
                            FormulaSheetMode.QUIZ_ACTIVE -> "Apply the formula and tap the best option"
                            FormulaSheetMode.QUIZ_SUMMARY -> "Score logged into your 7-day Quiz Performance Trend"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (mode == FormulaSheetMode.QUIZ_ACTIVE && quizQuestions.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                selectedLanguage = when (selectedLanguage) {
                                    QuizLanguage.ENGLISH -> QuizLanguage.HINDI
                                    QuizLanguage.HINDI -> QuizLanguage.BILINGUAL
                                    QuizLanguage.BILINGUAL -> QuizLanguage.ENGLISH
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_formula_quiz_translate_toggle")
                        ) {
                            Text(
                                text = "अ / A • ${selectedLanguage.badge}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        StatusPill(
                            text = "${currentIndex + 1}/${quizQuestions.size}",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_formulas_close_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close formulas",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (mode) {
                FormulaSheetMode.REFERENCE -> {
                    GradientPrimaryButton(
                        text = "Practice Formula Quiz",
                        onClick = { mode = FormulaSheetMode.QUIZ_SETUP },
                        icon = Icons.Rounded.Functions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_practice_formula_quiz_button")
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(FormulaSubjectCategory.entries) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_formula_chip_${category.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        formulas.forEach { formula ->
                            StudyVerseCard(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Text(
                                    text = formula.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = formula.expression,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = formula.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Close")
                    }
                }

                FormulaSheetMode.QUIZ_SETUP -> {
                    val unseenFormulaCount = remember(answeredFormulaIds) {
                        HOME_FORMULA_QUIZ_BANK.count { it.id !in answeredFormulaIds }
                    }

                    Text(
                        text = "Quiz Language",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuizLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { selectedLanguage = lang },
                                label = { Text(lang.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f),
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_formula_quiz_lang_${lang.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }

                    Text(
                        text = "Number of Questions",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15).forEach { count ->
                            val isSelected = selectedCount == count
                            Surface(
                                onClick = { selectedCount = count },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        StudyVerseTheme.extended.cardBorder
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_formula_quiz_count_$count")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = "$count Qs",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${HOME_FORMULA_QUIZ_BANK.size} Excel, Binary, Algebra, Trig & Aptitude formula MCQs • $unseenFormulaCount fresh unseen remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    GradientPrimaryButton(
                        text = "Start Formula Quiz",
                        onClick = startFormulaQuiz,
                        icon = Icons.Rounded.PlayArrow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_formula_quiz_start_button")
                    )

                    OutlinedButton(
                        onClick = { mode = FormulaSheetMode.REFERENCE },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Back to Formulas")
                    }
                }

                FormulaSheetMode.QUIZ_ACTIVE -> {
                    val q = quizQuestions.getOrNull(currentIndex)
                    if (q != null) {
                        LinearProgressIndicator(
                            progress = { (currentIndex + 1).toFloat() / quizQuestions.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = q.subject.label,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                StatusPill(
                                    text = if (selectedLanguage == QuizLanguage.HINDI) q.difficulty.hiLabel else q.difficulty.label,
                                    color = Color(q.difficulty.colorHex)
                                )
                            }
                            Text(
                                text = "Score: $score / ${quizQuestions.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        StudyVerseCard(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = q.localizedPrompt(selectedLanguage),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            q.optionsEn.indices.forEach { idx ->
                                val optionText = q.localizedOption(idx, selectedLanguage)
                                val hasAnswered = selectedOption != null
                                val isSelected = selectedOption == idx
                                val isCorrect = idx == q.correctIndex
                                val correctGreen = Color(0xFF10B981)
                                val wrongRed = Color(0xFFEF4444)

                                val borderColor = when {
                                    hasAnswered && isCorrect -> correctGreen
                                    hasAnswered && isSelected && !isCorrect -> wrongRed
                                    else -> StudyVerseTheme.extended.cardBorder
                                }
                                val bgColor = when {
                                    hasAnswered && isCorrect -> correctGreen.copy(alpha = 0.14f)
                                    hasAnswered && isSelected && !isCorrect -> wrongRed.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surface
                                }

                                Surface(
                                    onClick = {
                                        if (!hasAnswered) {
                                            selectedOption = idx
                                            onRecordAnsweredFormula(q.id)
                                            if (idx == q.correctIndex) {
                                                score += 1
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = bgColor,
                                    border = BorderStroke(1.5.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_formula_quiz_option_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${('A' + idx)}. $optionText",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected || (hasAnswered && isCorrect)) FontWeight.SemiBold else FontWeight.Normal
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hasAnswered && isCorrect) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Correct option",
                                                tint = correctGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else if (hasAnswered && isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Incorrect option",
                                                tint = wrongRed,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedOption != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = q.localizedExplanation(selectedLanguage),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }

                            GradientPrimaryButton(
                                text = if (currentIndex == quizQuestions.lastIndex) "View Score" else "Next Question",
                                onClick = {
                                    if (currentIndex < quizQuestions.lastIndex) {
                                        currentIndex += 1
                                        selectedOption = null
                                    } else {
                                        onQuizCompleted(score, quizQuestions.size)
                                        mode = FormulaSheetMode.QUIZ_SUMMARY
                                    }
                                },
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_formula_quiz_next_button")
                            )
                        }
                    }
                }

                FormulaSheetMode.QUIZ_SUMMARY -> {
                    val total = quizQuestions.size.coerceAtLeast(1)
                    val accuracy = ((score.toFloat() / total.toFloat()) * 100f).roundToInt()
                    StudyVerseCard(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "Formula quiz score",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Score: $score / $total",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$accuracy% Accuracy • ${if (accuracy >= 75) "Formula pro!" else "Keep practicing formulas!"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    GradientPrimaryButton(
                        text = "New Formula Quiz",
                        onClick = startFormulaQuiz,
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_formula_quiz_new_button")
                    )

                    OutlinedButton(
                        onClick = { mode = FormulaSheetMode.REFERENCE },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("home_formula_quiz_back_to_formulas_button")
                    ) {
                        Text("Back to Formulas")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveFocusTimerModalSheet(
    loggedMinutesToday: Int,
    targetMinutesPerDay: Int,
    onLogCompletedMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val presetOptions = listOf(15 to "15 min", 25 to "25 min Pomodoro", 45 to "45 min")
    var selectedPresetMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var secondsTowardNextMinute by remember { mutableIntStateOf(0) }
    var sessionLoggedMinutes by remember { mutableIntStateOf(0) }
    var sessionCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds -= 1
            secondsTowardNextMinute += 1
            if (secondsTowardNextMinute >= 60) {
                secondsTowardNextMinute -= 60
                sessionLoggedMinutes += 1
                onLogCompletedMinutes(1)
            }
            if (remainingSeconds <= 0) {
                isRunning = false
                sessionCompleted = true
                if (secondsTowardNextMinute > 0) {
                    secondsTowardNextMinute = 0
                    sessionLoggedMinutes += 1
                    onLogCompletedMinutes(1)
                }
            }
        }
    }

    val totalSeconds = (selectedPresetMinutes * 60).coerceAtLeast(1)
    val progress = ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val formattedClock = String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp)
                .testTag("home_focus_timer_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Study Focus Timer",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Completed minutes log automatically into Daily Study Goal ($loggedMinutesToday / $targetMinutesPerDay min)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(presetOptions) { (mins, label) ->
                    FilterChip(
                        selected = selectedPresetMinutes == mins,
                        onClick = {
                            isRunning = false
                            sessionCompleted = false
                            secondsTowardNextMinute = 0
                            selectedPresetMinutes = mins
                            remainingSeconds = mins * 60
                        },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_timer_preset_$mins")
                    )
                }
            }

            StudyVerseCard(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                contentPadding = PaddingValues(22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formattedClock,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = if (sessionCompleted) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("home_focus_timer_clock")
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (sessionCompleted) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface
                    )
                    Text(
                        text = when {
                            sessionCompleted -> "Session complete! +$sessionLoggedMinutes min logged today."
                            isRunning -> "Stay focused • +$sessionLoggedMinutes min logged this session"
                            sessionLoggedMinutes > 0 -> "Paused • +$sessionLoggedMinutes min logged this session"
                            else -> "Ready for a $selectedPresetMinutes-minute focus sprint"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sessionCompleted) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        isRunning = false
                        sessionCompleted = false
                        secondsTowardNextMinute = 0
                        remainingSeconds = selectedPresetMinutes * 60
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("home_focus_timer_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }

                GradientPrimaryButton(
                    text = when {
                        sessionCompleted -> "Restart"
                        isRunning -> "Pause"
                        else -> "Start"
                    },
                    onClick = {
                        if (sessionCompleted) {
                            sessionCompleted = false
                            secondsTowardNextMinute = 0
                            remainingSeconds = selectedPresetMinutes * 60
                            isRunning = true
                        } else {
                            isRunning = !isRunning
                        }
                    },
                    icon = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_focus_timer_toggle_button")
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectedTrackResumeSheet(
    category: StudyCategory,
    onDismiss: () -> Unit,
    onSelectTopic: (String) -> Unit,
    onStartTrackQuiz: () -> Unit,
    onOpenInStudyHub: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp)
                .testTag("home_resume_track_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudyVerseTheme.extended.brandGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = category.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Lessons & Core Subjects",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                category.syllabusTopics.forEach { topic ->
                    StudyVerseCard(
                        onClick = { onSelectTopic(topic) },
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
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
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = topic,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open lesson $topic",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenInStudyHub,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Study Hub")
                }
                GradientPrimaryButton(
                    text = "Track Quiz",
                    onClick = onStartTrackQuiz,
                    icon = Icons.Rounded.Quiz,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
