package com.example.core.model

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

const val PRESENCE_ACTIVE_WINDOW_MS: Long = 60_000L
const val TYPING_ACTIVE_WINDOW_MS: Long = 4_000L
const val RECORDING_ACTIVE_WINDOW_MS: Long = 10_000L

@IgnoreExtraProperties
data class PublicUserDirectory(
    @DocumentId val id: String = "",
    val uid: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val coverPhotoUrl: String? = null,
    val bio: String = "",
    val streakDays: Long = 0L,
    val xpPoints: Long = 0L,
    val showOnlineStatus: Boolean = true,
    val showLastSeen: Boolean = true,
    @get:PropertyName("isOnline")
    @field:PropertyName("isOnline")
    val isOnline: Boolean = false,
    @get:PropertyName("isVerified")
    @field:PropertyName("isVerified")
    val isVerified: Boolean = false,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isActivelyOnline(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!showOnlineStatus || !isOnline) return false
        val seenMs = lastSeenAt?.toDate()?.time ?: return false
        return (nowMs - seenMs) <= PRESENCE_ACTIVE_WINDOW_MS
    }

    fun formatPresenceLabel(nowMs: Long = System.currentTimeMillis()): String {
        if (isActivelyOnline(nowMs)) return "Active now"
        if (showLastSeen && lastSeenAt != null) {
            val seenDate = lastSeenAt.toDate()
            val diffMs = (nowMs - seenDate.time).coerceAtLeast(0L)
            val minutes = diffMs / 60_000L
            val hours = minutes / 60L
            return when {
                minutes < 1L -> "Last seen just now"
                minutes < 60L -> "Last seen ${minutes}m ago"
                hours < 24L -> "Last seen ${hours}h ago"
                else -> {
                    val formatted = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(seenDate)
                    "Last seen $formatted"
                }
            }
        }
        return "Offline"
    }
}

@IgnoreExtraProperties
data class PrivateUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val allowFriendRequests: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val showLastSeen: Boolean = true,
    val dailyGoalMinutes: Long = 45L,
    val activeFocusCategoryId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class BlockedUserDoc(
    @DocumentId val id: String = "",
    val blockerUid: String = "",
    val blockedUid: String = "",
    val reason: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FriendRequestDoc(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderUsername: String = "",
    val senderPhotoUrl: String? = null,
    val receiverUid: String = "",
    val receiverName: String = "",
    val receiverUsername: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FriendshipDoc(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val userAUid: String = "",
    val userBUid: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class MessageReceiptStage {
    SENT,
    DELIVERED,
    OPENED
}

@IgnoreExtraProperties
data class ConversationDoc(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val userAUid: String = "",
    val userAName: String = "",
    val userBUid: String = "",
    val userBName: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderUid: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val lastMessageDeliveredToUids: List<String> = emptyList(),
    val lastMessageReadByUids: List<String> = emptyList(),
    val mutedByUids: List<String> = emptyList(),
    val archivedBy: List<String> = emptyList(),
    val lockedBy: List<String> = emptyList(),
    val hiddenAt: Map<String, Timestamp> = emptyMap(),
    val typingBy: Map<String, Timestamp> = emptyMap(),
    val recordingBy: Map<String, Timestamp> = emptyMap(),
    val chatTheme: String = ChatThemePreset.DEFAULT.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedChatTheme(): ChatThemePreset = ChatThemePreset.fromId(chatTheme)
    fun peerUid(myUid: String): String = if (userAUid == myUid) userBUid else userAUid
    fun peerName(myUid: String): String = if (userAUid == myUid) userBName else userAName
    fun isMutedBy(myUid: String): Boolean = myUid in mutedByUids
    fun isArchivedBy(myUid: String): Boolean = myUid in archivedBy
    fun isLockedBy(myUid: String): Boolean = myUid in lockedBy
    fun isHiddenFor(myUid: String): Boolean {
        val hiddenTs = hiddenAt[myUid] ?: return false
        val msgTs = lastMessageAt ?: return true
        val hasNewerMessage = msgTs.seconds > hiddenTs.seconds ||
            (msgTs.seconds == hiddenTs.seconds && msgTs.nanoseconds > hiddenTs.nanoseconds)
        return !hasNewerMessage
    }

    fun resolveLastMessageReceiptStage(myUid: String): MessageReceiptStage? {
        if (myUid.isBlank() || lastMessageText.isBlank() || lastMessageSenderUid != myUid) return null
        val otherUid = peerUid(myUid)
        val isOpened = if (otherUid.isNotBlank()) {
            otherUid in lastMessageReadByUids
        } else {
            lastMessageReadByUids.any { it != myUid }
        }
        if (isOpened) return MessageReceiptStage.OPENED
        val isDelivered = if (otherUid.isNotBlank()) {
            otherUid in lastMessageDeliveredToUids
        } else {
            lastMessageDeliveredToUids.any { it != myUid }
        }
        return if (isDelivered) MessageReceiptStage.DELIVERED else MessageReceiptStage.SENT
    }

    fun isPeerTyping(myUid: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val otherUid = peerUid(myUid)
        if (otherUid.isBlank()) return false
        val typingTs = typingBy[otherUid] ?: return false
        return (nowMs - typingTs.toDate().time) <= TYPING_ACTIVE_WINDOW_MS
    }

    fun isPeerRecording(myUid: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val otherUid = peerUid(myUid)
        if (otherUid.isBlank()) return false
        val recordingTs = recordingBy[otherUid] ?: return false
        return (nowMs - recordingTs.toDate().time) <= RECORDING_ACTIVE_WINDOW_MS
    }
}

fun isSingleEmojiMessage(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty() || trimmed.length > 32) return false
    var i = 0
    var rootCount = 0
    var hasEmojiCodePoint = false
    var prevWasZwj = false
    var pendingRegionalPair = false
    while (i < trimmed.length) {
        val cp = Character.codePointAt(trimmed, i)
        i += Character.charCount(cp)

        if (Character.isWhitespace(cp)) return false
        when {
            cp == 0x200D -> {
                if (rootCount == 0 || prevWasZwj) return false
                prevWasZwj = true
                pendingRegionalPair = false
            }
            cp == 0xFE0F || cp == 0xFE0E || cp == 0x20E3 -> {
                if (rootCount == 0) return false
                if (cp == 0xFE0F || cp == 0x20E3) hasEmojiCodePoint = true
            }
            cp in 0x1F3FB..0x1F3FF -> {
                if (rootCount == 0) return false
                hasEmojiCodePoint = true
            }
            cp in 0xE0020..0xE007F -> {
                if (rootCount == 0) return false
                hasEmojiCodePoint = true
            }
            cp in 0x1F1E6..0x1F1FF -> {
                hasEmojiCodePoint = true
                if (pendingRegionalPair && !prevWasZwj) {
                    pendingRegionalPair = false
                } else {
                    if (!prevWasZwj) rootCount++
                    pendingRegionalPair = true
                }
                prevWasZwj = false
            }
            isEmojiBaseCodePoint(cp, trimmed, i) -> {
                hasEmojiCodePoint = true
                if (!prevWasZwj) rootCount++
                prevWasZwj = false
                pendingRegionalPair = false
            }
            else -> return false
        }
        if (rootCount > 1) return false
    }
    return hasEmojiCodePoint && rootCount == 1 && !prevWasZwj
}

private fun isEmojiBaseCodePoint(cp: Int, fullText: String, nextIndex: Int): Boolean {
    if (cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF || cp in 0x2300..0x23FF) return true
    if (cp == 0x2B50 || cp == 0x2B55 || cp == 0x2934 || cp == 0x2935 || cp in 0x25AA..0x25FE || cp in 0x2194..0x21AA) return true
    if (cp == 0x00A9 || cp == 0x00AE || cp == 0x203C || cp == 0x2049 || cp == 0x2122 || cp == 0x2139 || cp == 0x3030 || cp == 0x303D || cp == 0x3297 || cp == 0x3299) return true
    if ((cp in '0'.code..'9'.code || cp == '#'.code || cp == '*'.code) && nextIndex < fullText.length) {
        val nextCp = Character.codePointAt(fullText, nextIndex)
        if (nextCp == 0x20E3 || nextCp == 0xFE0F) return true
    }
    return false
}

@androidx.annotation.Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderUid: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val fontStyle: String? = null,
    val messageType: String = "text",
    val mediaUrl: String? = null,
    val mediaName: String? = null,
    val mediaMimeType: String? = null,
    val mediaSizeBytes: Long? = null,
    val locationLat: Double? = null,
    val locationLng: Double? = null,
    val locationLabel: String? = null,
    @get:PropertyName("isLiveLocation")
    @field:PropertyName("isLiveLocation")
    val isLiveLocation: Boolean = false,
    val liveLocationExpiresAt: Timestamp? = null,
    val replyToMessageId: String? = null,
    val replyPreviewText: String? = null,
    @get:PropertyName("isDeleted")
    @field:PropertyName("isDeleted")
    val isDeleted: Boolean = false,
    @get:PropertyName("isEdited")
    @field:PropertyName("isEdited")
    val isEdited: Boolean = false,
    val readByUids: List<String> = emptyList(),
    val deliveredToUids: List<String> = emptyList(),
    val deletedFor: List<String> = emptyList(),
    val reactions: Map<String, String> = emptyMap(),
    val savedBy: List<String> = emptyList(),
    val maxViews: Int = 0,
    val viewCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolveOutgoingReceiptStage(myUid: String, peerUid: String? = null): MessageReceiptStage? {
        if (isDeleted || senderUid != myUid || createdAt == null) return null
        val isOpened = if (!peerUid.isNullOrBlank()) {
            peerUid in readByUids
        } else {
            readByUids.any { it != myUid }
        }
        if (isOpened) return MessageReceiptStage.OPENED
        val isDelivered = if (!peerUid.isNullOrBlank()) {
            peerUid in deliveredToUids
        } else {
            deliveredToUids.any { it != myUid }
        }
        return if (isDelivered) MessageReceiptStage.DELIVERED else MessageReceiptStage.SENT
    }

    fun isLiveLocationCurrentlyActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isDeleted || messageType != "location" || !isLiveLocation) return false
        val expiresMs = liveLocationExpiresAt?.toDate()?.time ?: return false
        return expiresMs > nowMs
    }

    val isViewLimitedMedia: Boolean
        get() = maxViews > 0 && (messageType == "image" || messageType == "video")

    val isViewLimitExhausted: Boolean
        get() = isViewLimitedMedia && viewCount >= maxViews

    val remainingViews: Int
        get() = if (maxViews <= 0) Int.MAX_VALUE else (maxViews - viewCount).coerceAtLeast(0)
}

@IgnoreExtraProperties
data class ReelDoc(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val title: String = "",
    val description: String = "",
    val subjectLabel: String = "",
    val categoryTab: String = "FOR_YOU",
    val videoUrl: String = "",
    val thumbnailUrl: String? = null,
    val likedByUids: List<String> = emptyList(),
    val savedByUids: List<String> = emptyList(),
    val commentCount: Long = 0L,
    @get:PropertyName("isCuratedSeed")
    @field:PropertyName("isCuratedSeed")
    val isCuratedSeed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun deterministicPairId(uidA: String, uidB: String): String {
    return if (uidA <= uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"
}

enum class ChatThemePreset(
    val id: String,
    val displayName: String,
    val emoji: String
) {
    DEFAULT(id = "default", displayName = "Default", emoji = "💬"),
    LOVE(id = "love", displayName = "Love", emoji = "💟"),
    FRIENDS(id = "friends", displayName = "Friends", emoji = "✨"),
    NATURAL(id = "natural", displayName = "Natural", emoji = "🌿"),
    CUTE(id = "cute", displayName = "Cute", emoji = "🌸"),
    MIDNIGHT(id = "midnight", displayName = "Midnight", emoji = "🌙");

    val chipLabel: String
        get() = if (this == DEFAULT) displayName else "$displayName $emoji"

    companion object {
        fun fromId(raw: String?): ChatThemePreset {
            val normalized = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return entries.firstOrNull { it.id == normalized } ?: DEFAULT
        }
    }
}

suspend fun updateConversationChatThemeInFirestore(
    context: Context,
    conversationId: String,
    theme: ChatThemePreset
): Result<Unit> = runCatching {
    require(conversationId.isNotBlank()) { "Conversation ID is required" }
    val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    db.collection("conversations")
        .document(conversationId)
        .update(
            mapOf(
                "chatTheme" to theme.id,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        .await()
}

enum class StatusType(val wireValue: String, val label: String) {
    TEXT("text", "Text / Shayari"),
    IMAGE("image", "Photo"),
    VIDEO("video", "Short Video");

    companion object {
        fun fromWire(raw: String?): StatusType =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: TEXT
    }
}

enum class StatusPrivacyMode(val wireValue: String, val label: String, val subtitle: String) {
    ALL_FRIENDS(
        wireValue = "ALL_FRIENDS",
        label = "My Friends (All)",
        subtitle = "Share with all your StudyVerse friends"
    ),
    EXCEPT(
        wireValue = "EXCEPT",
        label = "My Friends Except...",
        subtitle = "Hide your status from selected friends"
    ),
    ONLY_WITH(
        wireValue = "ONLY_WITH",
        label = "Only Share With...",
        subtitle = "Only chosen friends can view your status"
    );

    companion object {
        fun fromWire(raw: String?): StatusPrivacyMode =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: ALL_FRIENDS
    }
}

enum class StatusFilterPreset(val wireValue: String, val label: String) {
    ORIGINAL("original", "Original"),
    WARM_GLOW("warm_glow", "Warm Glow"),
    COOL_BREEZE("cool_breeze", "Cool Breeze"),
    BW_NOIR("bw_noir", "B&W Noir"),
    VIVID_POP("vivid_pop", "Vivid Pop"),
    SUNSET_VINTAGE("sunset_vintage", "Sunset Vintage");

    companion object {
        fun fromWire(raw: String?): StatusFilterPreset =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: ORIGINAL
    }
}

enum class StatusFontPreset(val wireValue: String, val label: String) {
    CLASSIC("classic", "Classic"),
    BOLD("bold", "Bold"),
    SERIF_ITALIC("serif_italic", "Serif"),
    MONO("mono", "Mono");

    companion object {
        fun fromWire(raw: String?): StatusFontPreset =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: CLASSIC
    }
}

object StatusStudioCodec {
    private const val META_MARKER = "\u2063SV1|"
    private const val MAX_TEXT_FIELD_LENGTH = 600

    fun encodeToTextField(
        caption: String,
        filterName: String? = null,
        songTitle: String? = null,
        songUrl: String? = null,
        fontStyle: String? = null,
        overlayText: String? = null
    ): String {
        val cleanCaption = caption.trim()
        val json = JSONObject()
        val cleanFilter = filterName?.trim()?.take(24)
        if (!cleanFilter.isNullOrBlank() && !cleanFilter.equals(StatusFilterPreset.ORIGINAL.wireValue, ignoreCase = true)) {
            json.put("f", cleanFilter)
        }
        val cleanSongTitle = songTitle?.trim()?.take(48)
        if (!cleanSongTitle.isNullOrBlank()) {
            json.put("st", cleanSongTitle)
        }
        val cleanSongUrl = songUrl?.trim()?.take(260)
        if (!cleanSongUrl.isNullOrBlank() && (cleanSongUrl.startsWith("builtin:") || cleanSongUrl.startsWith("https://"))) {
            json.put("su", cleanSongUrl)
        }
        val cleanFont = fontStyle?.trim()?.take(20)
        if (!cleanFont.isNullOrBlank() && !cleanFont.equals(StatusFontPreset.CLASSIC.wireValue, ignoreCase = true)) {
            json.put("fn", cleanFont)
        }
        val cleanOverlay = overlayText?.trim()?.take(120)
        if (!cleanOverlay.isNullOrBlank()) {
            json.put("ov", cleanOverlay)
        }

        if (json.length() == 0) {
            return cleanCaption.take(MAX_TEXT_FIELD_LENGTH)
        }
        val suffix = META_MARKER + json.toString()
        if (suffix.length >= MAX_TEXT_FIELD_LENGTH) {
            // Fallback: drop songUrl if somehow oversized to stay strictly within Firestore rules
            json.remove("su")
            val reducedSuffix = META_MARKER + json.toString()
            val maxCaption = (MAX_TEXT_FIELD_LENGTH - reducedSuffix.length).coerceAtLeast(0)
            return cleanCaption.take(maxCaption) + reducedSuffix
        }
        val maxCaption = (MAX_TEXT_FIELD_LENGTH - suffix.length).coerceAtLeast(0)
        return cleanCaption.take(maxCaption) + suffix
    }

    fun stripMetadata(rawText: String): String {
        val idx = rawText.indexOf(META_MARKER)
        return if (idx >= 0) rawText.substring(0, idx).trimEnd() else rawText
    }

    fun decode(doc: UserStatusDoc): UserStatusDoc {
        val raw = doc.text
        val idx = raw.indexOf(META_MARKER)
        if (idx < 0) return doc
        val cleanCaption = raw.substring(0, idx).trimEnd()
        val jsonPayload = raw.substring(idx + META_MARKER.length)
        val parsed = runCatching { JSONObject(jsonPayload) }.getOrNull()
            ?: return doc.copy(text = cleanCaption)

        val decodedFilter = parsed.optString("f").takeIf { it.isNotBlank() }
        val decodedSongTitle = parsed.optString("st").takeIf { it.isNotBlank() }
        val decodedSongUrl = parsed.optString("su").takeIf { it.isNotBlank() }
        val decodedFont = parsed.optString("fn").takeIf { it.isNotBlank() }
        val decodedOverlay = parsed.optString("ov").takeIf { it.isNotBlank() }

        return doc.copy(
            text = cleanCaption,
            filterName = doc.filterName?.takeIf { it.isNotBlank() } ?: decodedFilter,
            songTitle = doc.songTitle?.takeIf { it.isNotBlank() } ?: decodedSongTitle,
            songUrl = doc.songUrl?.takeIf { it.isNotBlank() } ?: decodedSongUrl,
            fontStyle = doc.fontStyle?.takeIf { it.isNotBlank() } ?: decodedFont,
            overlayText = doc.overlayText?.takeIf { it.isNotBlank() } ?: decodedOverlay
        )
    }
}

@androidx.annotation.Keep
@IgnoreExtraProperties
data class UserStatusDoc(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val statusType: String = StatusType.TEXT.wireValue,
    val text: String = "",
    val backgroundColorHex: String? = null,
    val mediaUrl: String? = null,
    val filterName: String? = null,
    val songTitle: String? = null,
    val songUrl: String? = null,
    val fontStyle: String? = null,
    val overlayText: String? = null,
    val viewerUids: List<String> = emptyList(),
    val privacyMode: String = StatusPrivacyMode.ALL_FRIENDS.wireValue,
    val allowedUids: List<String> = emptyList(),
    val excludedUids: List<String> = emptyList(),
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): StatusType = StatusType.fromWire(statusType)

    fun resolvedPrivacyMode(): StatusPrivacyMode = StatusPrivacyMode.fromWire(privacyMode)

    fun effectiveCaption(): String = StatusStudioCodec.stripMetadata(text).trim()

    fun effectiveOverlayText(): String = StatusStudioCodec.decode(this).overlayText?.trim().orEmpty()

    fun effectiveFilterPreset(): StatusFilterPreset =
        StatusFilterPreset.fromWire(StatusStudioCodec.decode(this).filterName)

    fun effectiveFontPreset(): StatusFontPreset =
        StatusFontPreset.fromWire(StatusStudioCodec.decode(this).fontStyle)

    fun effectiveSongTitle(): String? =
        StatusStudioCodec.decode(this).songTitle?.trim()?.takeIf { it.isNotBlank() }

    fun effectiveSongUrl(): String? =
        StatusStudioCodec.decode(this).songUrl?.trim()?.takeIf { it.isNotBlank() }

    fun effectiveAudioUrl(): String? = effectiveSongUrl()

    fun effectiveDurationSeconds(): Int? {
        val rawFont = StatusStudioCodec.decode(this).fontStyle?.trim().orEmpty()
        if (rawFont.isEmpty()) return null
        val match = Regex("(?:^|\\|)dur=(\\d+)").find(rawFont) ?: return null
        return match.groupValues[1].toIntOrNull()?.takeIf { it in 5..120 }
    }

    @get:Exclude
    val audioUrl: String?
        get() = effectiveSongUrl()

    @get:Exclude
    val durationSeconds: Int?
        get() = effectiveDurationSeconds()

    fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        val expMs = expiresAt?.toDate()?.time ?: return false
        return expMs > nowMs
    }

    fun isVisibleTo(viewerUid: String?, friendUids: Set<String>): Boolean {
        if (viewerUid.isNullOrBlank()) return false
        if (authorUid == viewerUid) return true
        return when (resolvedPrivacyMode()) {
            StatusPrivacyMode.ALL_FRIENDS -> authorUid in friendUids
            StatusPrivacyMode.EXCEPT -> authorUid in friendUids && viewerUid !in excludedUids
            StatusPrivacyMode.ONLY_WITH -> viewerUid in allowedUids
        }
    }
}

enum class ChannelCategory(val wireValue: String, val label: String) {
    ALL("ALL", "All"),
    STUDY_EXAM("STUDY_EXAM", "Study & Exam"),
    SHAYARI_QUOTES("SHAYARI_QUOTES", "Shayari & Quotes"),
    VIDEO_STATUS("VIDEO_STATUS", "Video & Status"),
    COMMUNITY("COMMUNITY", "Community");

    companion object {
        val creatableEntries: List<ChannelCategory> = listOf(
            STUDY_EXAM,
            SHAYARI_QUOTES,
            VIDEO_STATUS,
            COMMUNITY
        )

        fun fromWire(raw: String?): ChannelCategory =
            creatableEntries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: COMMUNITY
    }
}

@androidx.annotation.Keep
@IgnoreExtraProperties
data class StudyChannelDoc(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = ChannelCategory.COMMUNITY.wireValue,
    val iconEmoji: String = "📚",
    val coverColorHex: String = "#4F46E5",
    val coverImageUrl: String? = null,
    @get:PropertyName("isPrivate")
    @field:PropertyName("isPrivate")
    val isPrivate: Boolean = false,
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 1L,
    val postCount: Long = 0L,
    val lastPostPreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(): ChannelCategory = ChannelCategory.fromWire(category)
}

enum class ChannelPostType(val wireValue: String, val label: String) {
    TEXT("text", "Text"),
    SHAYARI("shayari", "Shayari"),
    IMAGE("image", "Photo"),
    VIDEO("video", "Video");

    companion object {
        fun fromWire(raw: String?): ChannelPostType =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: TEXT
    }
}

@androidx.annotation.Keep
@IgnoreExtraProperties
data class ChannelPostDoc(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val postType: String = ChannelPostType.TEXT.wireValue,
    val text: String = "",
    val mediaUrl: String? = null,
    val accentColorHex: String? = null,
    val likedByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): ChannelPostType = ChannelPostType.fromWire(postType)
}

const val USER_NOTE_FILTER_TAG: String = "user_note"
const val USER_NOTE_MAX_CHARS: Int = 60
const val USER_NOTE_EXPIRY_MS: Long = 24L * 60L * 60L * 1000L

@androidx.annotation.Keep
@IgnoreExtraProperties
data class UserNoteDoc(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val noteText: String = "",
    val noteSongTitle: String? = null,
    val noteAudioUrl: String? = null,
    val noteClipStartMs: Long = 0L,
    val noteDurationSeconds: Int = 30,
    val noteExpiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        val expMs = noteExpiresAt?.toDate()?.time ?: return false
        return expMs > nowMs
    }

    fun hasAudio(): Boolean = !noteAudioUrl.isNullOrBlank()
}

object UserNoteCodec {
    private val clipRegex = Regex("(?:^|\\|)clip=(\\d+)")
    private val durRegex = Regex("(?:^|\\|)dur=(\\d+)")

    fun encodeFontStyle(clipStartMs: Long, durationSeconds: Int): String {
        val safeClip = clipStartMs.coerceIn(0L, 600_000L)
        val safeDur = durationSeconds.coerceIn(15, 60)
        return "clip=$safeClip|dur=$safeDur".take(32)
    }

    fun parseClipStartMs(rawFontStyle: String?): Long {
        val raw = rawFontStyle?.trim().orEmpty()
        if (raw.isEmpty()) return 0L
        return clipRegex.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    }

    fun parseDurationSeconds(rawFontStyle: String?): Int {
        val raw = rawFontStyle?.trim().orEmpty()
        if (raw.isEmpty()) return 30
        return durRegex.find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(15, 60) ?: 30
    }

    fun fromStatusDoc(doc: UserStatusDoc): UserNoteDoc? {
        val decoded = StatusStudioCodec.decode(doc)
        if (decoded.filterName != USER_NOTE_FILTER_TAG) return null
        val rawText = decoded.effectiveCaption()
        val songTitle = decoded.effectiveSongTitle()
        val audioUrl = decoded.effectiveSongUrl()
        val cleanNoteText = if (rawText == "♪" && !songTitle.isNullOrBlank()) "" else rawText
        return UserNoteDoc(
            id = doc.id,
            authorUid = doc.authorUid,
            authorName = doc.authorName,
            authorPhotoUrl = doc.authorPhotoUrl,
            noteText = cleanNoteText,
            noteSongTitle = songTitle,
            noteAudioUrl = audioUrl,
            noteClipStartMs = parseClipStartMs(decoded.fontStyle),
            noteDurationSeconds = parseDurationSeconds(decoded.fontStyle),
            noteExpiresAt = doc.expiresAt,
            createdAt = doc.createdAt
        )
    }
}
