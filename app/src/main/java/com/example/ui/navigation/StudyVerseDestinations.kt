package com.example.ui.navigation

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        route = "home",
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    STUDY(
        route = "study",
        label = "Study",
        selectedIcon = Icons.Rounded.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_tab_study"
    ),
    REELS(
        route = "updates",
        label = "Updates",
        selectedIcon = Icons.Rounded.DonutLarge,
        unselectedIcon = Icons.Outlined.DonutLarge,
        testTag = "nav_tab_updates"
    ),
    CAMERA(
        route = "camera",
        label = "Camera",
        selectedIcon = Icons.Rounded.PhotoCamera,
        unselectedIcon = Icons.Outlined.PhotoCamera,
        testTag = "nav_tab_camera"
    ),
    PROFILE(
        route = "profile",
        label = "Profile",
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_tab_profile"
    )
}

object StudyVerseRoutes {
    const val AI_TUTOR_PATTERN = "ai_tutor?subject={subject}&imageUri={imageUri}"
    const val FRIENDS_INBOX = "friends_inbox"
    const val CONVERSATION_PATTERN = "friends_conversation/{conversationId}"
    const val AUTH = "auth"

    fun aiTutor(subject: String? = null, imageUri: String? = null): String {
        val encodedSubject = Uri.encode(subject ?: "")
        val encodedUri = Uri.encode(imageUri ?: "")
        return "ai_tutor?subject=$encodedSubject&imageUri=$encodedUri"
    }

    fun conversation(conversationId: String): String {
        return "friends_conversation/${Uri.encode(conversationId)}"
    }
}
