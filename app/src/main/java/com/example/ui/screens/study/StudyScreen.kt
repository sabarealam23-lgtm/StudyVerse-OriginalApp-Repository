package com.example.ui.screens.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.ServiceStatus
import com.example.core.model.StudyCategory
import com.example.core.model.StudyCategoryGroup
import com.example.ui.components.EmptyModuleStateCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.ServiceStatusNoticeCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudyVerseCard
import com.example.ui.theme.StudyVerseTheme
import com.example.ui.viewmodel.StudyUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyScreen(
    uiState: StudyUiState,
    activeFocusCategoryId: String?,
    onSearchQueryChange: (String) -> Unit,
    onGroupSelected: (StudyCategoryGroup) -> Unit,
    onCategoryClick: (StudyCategory) -> Unit,
    onDismissCategoryDetail: () -> Unit,
    onSetActiveFocus: (String) -> Unit,
    onAskAiTutor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columnCount = when {
            maxWidth >= 840.dp -> 3
            maxWidth >= 520.dp -> 2
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .testTag("study_categories_grid"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text(
                        text = "Study Hub",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "School boards, competitive exams, and core skill tracks",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("study_search_input"),
                        placeholder = { Text("Search CBSE, UPSC, SSC, Computer...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search categories"
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = StudyVerseTheme.extended.cardBorder,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(StudyCategoryGroup.entries) { group ->
                            FilterChip(
                                selected = uiState.selectedGroup == group,
                                onClick = { onGroupSelected(group) },
                                label = { Text(group.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("study_filter_${group.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                val pending = uiState.contentSyncStatus as? ServiceStatus.PendingConfiguration
                if (pending != null) {
                    ServiceStatusNoticeCard(
                        title = pending.serviceName,
                        description = pending.summary,
                        badgeLabel = "Catalog Ready"
                    )
                }
            }

            if (uiState.categories.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyModuleStateCard(
                        icon = Icons.Rounded.SearchOff,
                        title = "No matching categories",
                        message = "Try a different keyword or switch back to All categories.",
                        actionLabel = "Reset Filters",
                        onActionClick = {
                            onSearchQueryChange("")
                            onGroupSelected(StudyCategoryGroup.ALL)
                        }
                    )
                }
            } else {
                items(uiState.categories, key = { it.id }) { category ->
                    StudyCategoryCard(
                        category = category,
                        isActiveFocus = category.id == activeFocusCategoryId,
                        onClick = { onCategoryClick(category) }
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    val selectedCategory = uiState.selectedCategoryForSheet
    if (selectedCategory != null) {
        ModalBottomSheet(
            onDismissRequest = onDismissCategoryDetail,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Row(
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
                            imageVector = selectedCategory.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedCategory.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = selectedCategory.group.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = selectedCategory.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Core Syllabus Areas",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap any topic to study with AI Tutor",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedCategory.syllabusTopics.forEach { topic ->
                        val topicTag = topic.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                        AssistChip(
                            onClick = {
                                onDismissCategoryDetail()
                                onAskAiTutor("${selectedCategory.title} - $topic")
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(topic) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("syllabus_topic_$topicTag")
                        )
                    }
                }
                val curriculum = uiState.selectedCategoryCurriculum
                val showCurriculumNotice = uiState.isLoadingCurriculum ||
                    curriculum != null ||
                    uiState.curriculumError != null ||
                    (uiState.isSelectedCategoryFirestoreSupported &&
                        uiState.contentSyncStatus !is ServiceStatus.Connected)
                if (showCurriculumNotice) {
                    Spacer(modifier = Modifier.height(14.dp))
                    when {
                        uiState.isLoadingCurriculum -> {
                            ServiceStatusNoticeCard(
                                title = "Syncing Live Curriculum",
                                description = "Loading lessons and mock tests for ${selectedCategory.title} from Cloud Firestore...",
                                badgeLabel = "Syncing"
                            )
                        }
                        curriculum != null -> {
                            val lessonsSummary = curriculum.lessons.joinToString("\n") { lesson ->
                                "• ${lesson.title} (${lesson.durationMinutes} min)"
                            }
                            val testsSummary = curriculum.mockTests.joinToString("\n") { test ->
                                "• ${test.title} (${test.questionCount} Qs, ${test.durationMinutes} min)"
                            }
                            val accent = MaterialTheme.colorScheme.tertiary
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Live Lessons & Mock Tests",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Lessons:\n$lessonsSummary\n\nMock Tests:\n$testsSummary",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        uiState.curriculumError != null -> {
                            ServiceStatusNoticeCard(
                                title = "Live Curriculum Sync Notice",
                                description = uiState.curriculumError,
                                badgeLabel = "Sync Retry"
                            )
                        }
                        uiState.isSelectedCategoryFirestoreSupported &&
                            uiState.contentSyncStatus !is ServiceStatus.Connected -> {
                            ServiceStatusNoticeCard(
                                title = "Sign In for Live Lessons",
                                description = "Sign in with Google from Home or Profile to load live Firestore lessons and mock tests for ${selectedCategory.title}.",
                                badgeLabel = "Sign In Required"
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                val isPinned = activeFocusCategoryId == selectedCategory.id
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isPinned) {
                        OutlinedButton(
                            onClick = {
                                onSetActiveFocus("none")
                                onDismissCategoryDetail()
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("set_focus_category_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkRemove,
                                contentDescription = "Unpin focused track",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pinned • Unpin",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                onSetActiveFocus(selectedCategory.id)
                                onDismissCategoryDetail()
                            },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("set_focus_category_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = "Pin focus track",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pin Focus",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    GradientPrimaryButton(
                        text = "Ask AI Tutor",
                        onClick = {
                            val title = selectedCategory.title
                            onDismissCategoryDetail()
                            onAskAiTutor(title)
                        },
                        icon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("category_ask_ai_button")
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StudyCategoryCard(
    category: StudyCategory,
    isActiveFocus: Boolean,
    onClick: () -> Unit
) {
    val accent = when (category.group) {
        StudyCategoryGroup.SCHOOL_BOARDS -> MaterialTheme.colorScheme.primary
        StudyCategoryGroup.COMPETITIVE_EXAMS -> MaterialTheme.colorScheme.secondary
        StudyCategoryGroup.CORE_SKILLS -> MaterialTheme.colorScheme.tertiary
        StudyCategoryGroup.ALL -> MaterialTheme.colorScheme.primary
    }

    StudyVerseCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("study_category_${category.id}"),
        onClick = onClick,
        borderColor = if (isActiveFocus) accent else StudyVerseTheme.extended.cardBorder,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (isActiveFocus) {
                StatusPill(text = "Focus", color = accent)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = category.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = category.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "${category.syllabusTopics.size} syllabus areas",
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}
