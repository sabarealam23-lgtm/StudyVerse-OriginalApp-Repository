package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.core.media.ChildSafetyCheckResult
import com.example.core.media.ChildSafetyGuard
import com.example.core.media.CloudinaryConfig
import com.example.core.media.SafetyAlertLogger
import com.example.core.model.BackendIntegrationItem
import com.example.core.model.ChannelCategory
import com.example.core.model.ChannelPostDoc
import com.example.core.model.ChannelPostType
import com.example.core.model.ReelDoc
import com.example.core.model.ReelFeedTab
import com.example.core.model.ServiceStatus
import com.example.core.model.StatusPrivacyMode
import com.example.core.model.StatusStudioCodec
import com.example.core.model.StatusType
import com.example.core.model.StudyChannelDoc
import com.example.core.model.USER_NOTE_EXPIRY_MS
import com.example.core.model.USER_NOTE_FILTER_TAG
import com.example.core.model.USER_NOTE_MAX_CHARS
import com.example.core.model.UserNoteCodec
import com.example.core.model.UserNoteDoc
import com.example.core.model.UserStatusDoc
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import java.util.Date
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

const val MAX_STATUS_VIDEO_UPLOAD_BYTES: Long = 100L * 1024L * 1024L

interface FriendsRepository {
    val serviceStatus: ServiceStatus
}

class FirestoreFriendsStatusRepository : FriendsRepository {
    override val serviceStatus: ServiceStatus = ServiceStatus.Connected
}

interface ReelsRepository {
    val serviceStatus: ServiceStatus
    fun observeReels(uid: String?, tab: ReelFeedTab? = null): Flow<List<ReelDoc>>
    fun getFallbackReels(tab: ReelFeedTab? = null): List<ReelDoc>
    suspend fun ensureSeededReels(): Result<Unit>
    suspend fun publishReel(
        title: String,
        description: String,
        subjectLabel: String,
        categoryTab: ReelFeedTab,
        videoUrl: String
    ): Result<String>

    suspend fun toggleLike(reel: ReelDoc): Result<Unit>
    suspend fun toggleBookmark(reel: ReelDoc): Result<Unit>

    // --- WhatsApp-style 24-Hour Statuses ---
    fun observeActiveStatuses(uid: String?, friendUids: Set<String> = emptySet()): Flow<List<UserStatusDoc>>
    suspend fun createStatus(
        authorName: String,
        authorPhotoUrl: String?,
        statusType: StatusType,
        text: String,
        backgroundColorHex: String?,
        mediaUrl: String?,
        privacyMode: StatusPrivacyMode = StatusPrivacyMode.ALL_FRIENDS,
        allowedUids: List<String> = emptyList(),
        excludedUids: List<String> = emptyList(),
        filterName: String? = null,
        songTitle: String? = null,
        songUrl: String? = null,
        overlayText: String? = null,
        fontStyle: String? = null,
        durationSeconds: Int? = null
    ): Result<String>
    suspend fun markStatusViewed(status: UserStatusDoc): Result<Unit>
    suspend fun markStatusScreenshot(status: UserStatusDoc): Result<Unit>
    fun observeStatusViewers(
        statusId: String,
        fallbackViewerUids: List<String> = emptyList()
    ): Flow<List<StatusViewerRecord>>
    suspend fun deleteStatus(statusId: String): Result<Unit>

    // --- Channels, Communities & Interest Groups ---
    fun observeChannels(uid: String?): Flow<List<StudyChannelDoc>>
    suspend fun createChannel(
        creatorName: String,
        name: String,
        description: String,
        category: ChannelCategory,
        iconEmoji: String,
        coverColorHex: String,
        coverImageUrl: String?,
        isPrivate: Boolean
    ): Result<String>
    suspend fun toggleJoinChannel(channel: StudyChannelDoc): Result<Unit>
    suspend fun deleteChannel(channelId: String): Result<Unit>
    fun observeChannelPosts(channelId: String, uid: String?): Flow<List<ChannelPostDoc>>
    suspend fun publishChannelPost(
        channel: StudyChannelDoc,
        authorName: String,
        authorPhotoUrl: String?,
        postType: ChannelPostType,
        text: String,
        mediaUrl: String?,
        accentColorHex: String?
    ): Result<String>
    suspend fun toggleChannelPostLike(channelId: String, post: ChannelPostDoc): Result<Unit>
    suspend fun deleteChannelPost(channelId: String, postId: String): Result<Unit>
}

data class StatusViewerRecord(
    val viewerUid: String = "",
    val displayName: String = "",
    val username: String? = null,
    val photoUrl: String? = null,
    val tookScreenshot: Boolean = false,
    val viewedAt: Timestamp? = null
)

private val LEGACY_YOUTUBE_URL_REGEX = Regex(
    "(?:youtube\\.com/(?:shorts/|watch\\?(?:.*&)?v=|embed/)|youtu\\.be/)([A-Za-z0-9_-]{11})"
)

private fun ReelDoc.normalizedForDirectExoPlayer(): ReelDoc {
    val isLegacyYouTube = LEGACY_YOUTUBE_URL_REGEX.containsMatchIn(videoUrl) || id.startsWith("yt_")
    val isDeadSampleBucket = videoUrl.contains("gtv-videos-bucket/sample/", ignoreCase = true)
    return if (isLegacyYouTube || isDeadSampleBucket) {
        val tabPool = CURATED_STUDY_REELS.filter { it.categoryTab == categoryTab }
            .ifEmpty { CURATED_STUDY_REELS }
        val index = (id.ifBlank { title }.hashCode() and Int.MAX_VALUE) % tabPool.size
        copy(
            videoUrl = tabPool[index].videoUrl,
            thumbnailUrl = null
        )
    } else {
        this
    }
}

private fun mergeReelsFeed(
    firestoreReels: List<ReelDoc>,
    pixabayReels: List<ReelDoc> = emptyList(),
    tab: ReelFeedTab?,
    fallback: List<ReelDoc>,
    reactionOverlay: Map<String, Pair<Set<String>, Set<String>>> = emptyMap()
): List<ReelDoc> {
    val tabFilter: (ReelDoc) -> Boolean = { reel -> tab == null || reel.categoryTab == tab.name }
    val userPublished = firestoreReels.filter { !it.isCuratedSeed && tabFilter(it) }
        .map { it.normalizedForDirectExoPlayer() }
    val livePixabay = pixabayReels.filter(tabFilter)
    val curatedOrSeeds = fallback.filter(tabFilter)

    val combined = buildList {
        addAll(userPublished)
        addAll(livePixabay)
        addAll(curatedOrSeeds)
    }

    val seenIds = HashSet<String>()
    return combined.mapNotNull { reel ->
        if (!seenIds.add(reel.id)) return@mapNotNull null
        val overlay = reactionOverlay[reel.id]
        if (overlay != null) {
            reel.copy(
                likedByUids = overlay.first.toList(),
                savedByUids = overlay.second.toList()
            )
        } else {
            reel
        }
    }
}

object PixabayConfig {
    private val placeholderValues = setOf(
        "PIXABAY_API_KEY_PLACEHOLDER",
        "YOUR_PIXABAY_API_KEY"
    )

    val apiKey: String
        get() = BuildConfig.PIXABAY_API_KEY.trim()

    fun isConfigured(): Boolean =
        apiKey.isNotBlank() && apiKey !in placeholderValues
}

object PixabayReelsParser {
    private val examSubjects = listOf("Science", "Space Tech", "Study Focus", "GK")

    fun queryForTab(tab: ReelFeedTab?): String = when (tab) {
        ReelFeedTab.EXAM_SHORTS,
        ReelFeedTab.QUICK_CONCEPTS -> "science space technology education"
        ReelFeedTab.FOR_YOU,
        null -> "funny animals nature travel music"
    }

    fun parseVideosResponse(json: String, tab: ReelFeedTab?): List<ReelDoc> {
        val targetTab = tab ?: ReelFeedTab.FOR_YOU
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val hits = root.optJSONArray("hits") ?: return emptyList()
        val nowSeconds = System.currentTimeMillis() / 1000L

        return buildList {
            for (index in 0 until hits.length()) {
                val hit = hits.optJSONObject(index) ?: continue
                val videos = hit.optJSONObject("videos") ?: continue
                val medium = videos.optJSONObject("medium")
                val small = videos.optJSONObject("small")
                val tiny = videos.optJSONObject("tiny")

                val videoUrl = sequenceOf(medium, small, tiny)
                    .mapNotNull { variant -> variant?.optString("url")?.trim() }
                    .firstOrNull { it.startsWith("https://") }
                    ?: continue

                val thumbnailUrl = sequenceOf(medium, small, tiny)
                    .mapNotNull { variant -> variant?.optString("thumbnail")?.trim() }
                    .firstOrNull { it.startsWith("https://") }

                val rawTags = hit.optString("tags")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                val duration = hit.optInt("duration", 15).coerceAtLeast(1)
                val creatorName = hit.optString("user").trim()
                    .takeIf { it.isNotBlank() } ?: "Pixabay Creator"
                val commentCount = hit.optLong("comments", 0L).coerceAtLeast(0L)
                val pixabayId = hit.optLong("id", index.toLong())

                val isEducational = targetTab == ReelFeedTab.EXAM_SHORTS ||
                    targetTab == ReelFeedTab.QUICK_CONCEPTS
                val subjectLabel = if (isEducational) {
                    inferEducationalSubject(rawTags, index)
                } else {
                    inferEntertainmentSubject(rawTags, index)
                }

                val formattedTags = rawTags.take(3).joinToString(" • ") { tag ->
                    tag.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                    }
                }
                val title = formattedTags.ifBlank {
                    if (isEducational) "$subjectLabel Visual Short" else "Study Break • $subjectLabel"
                }
                val description = if (isEducational) {
                    val tagSummary = rawTags.take(4).joinToString(", ").ifBlank { subjectLabel }
                    "${duration}s HD visual explainer for rapid revision • Topics: $tagSummary"
                } else {
                    val tagSummary = rawTags.take(4).joinToString(", ").ifBlank { "Entertainment" }
                    "${duration}s HD study-break reel • Featured: $tagSummary"
                }

                add(
                    ReelDoc(
                        id = "pixabay_${targetTab.name.lowercase(Locale.ROOT)}_$pixabayId",
                        creatorUid = "pixabay_curated",
                        creatorName = creatorName,
                        title = title.take(120),
                        description = description.take(400),
                        subjectLabel = subjectLabel,
                        categoryTab = targetTab.name,
                        videoUrl = videoUrl,
                        thumbnailUrl = thumbnailUrl,
                        commentCount = commentCount,
                        isCuratedSeed = true,
                        createdAt = Timestamp((nowSeconds - index).coerceAtLeast(1L), 0)
                    )
                )
            }
        }
    }

    private fun inferEducationalSubject(tags: List<String>, index: Int): String {
        val joined = tags.joinToString(" ").lowercase(Locale.ROOT)
        return when {
            joined.contains("space") || joined.contains("planet") || joined.contains("galaxy") ||
                joined.contains("cosmos") || joined.contains("astronaut") -> "Space Tech"
            joined.contains("study") || joined.contains("book") || joined.contains("library") ||
                joined.contains("classroom") -> "Study Focus"
            joined.contains("science") || joined.contains("physics") || joined.contains("lab") ||
                joined.contains("dna") || joined.contains("tech") -> "Science"
            else -> examSubjects[index % examSubjects.size]
        }
    }

    private fun inferEntertainmentSubject(tags: List<String>, index: Int): String {
        val joined = tags.joinToString(" ").lowercase(Locale.ROOT)
        return when {
            joined.contains("music") || joined.contains("concert") || joined.contains("guitar") -> "Music • For You"
            joined.contains("nature") || joined.contains("ocean") || joined.contains("mountain") -> "Nature & Travel"
            joined.contains("cat") || joined.contains("dog") || joined.contains("animal") -> "Funny & Cute"
            else -> listOf("For You", "Entertainment", "Nature & Chill", "Music & Travel")[index % 4]
        }
    }
}

object PixabayReelsService {
    private const val TAG = "PixabayReelsService"
    private const val CACHE_TTL_MS = 15L * 60L * 1000L

    private data class CacheEntry(
        val fetchedAtMs: Long,
        val reels: List<ReelDoc>
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val cacheMutex = Mutex()
    private val cache = HashMap<ReelFeedTab, CacheEntry>()

    fun getCachedReels(tab: ReelFeedTab?): List<ReelDoc> {
        val key = tab ?: ReelFeedTab.FOR_YOU
        val entry = cache[key] ?: return emptyList()
        return if (System.currentTimeMillis() - entry.fetchedAtMs <= CACHE_TTL_MS) {
            entry.reels
        } else {
            emptyList()
        }
    }

    suspend fun fetchCategoryReels(tab: ReelFeedTab?): List<ReelDoc> {
        if (!PixabayConfig.isConfigured()) return emptyList()
        val key = tab ?: ReelFeedTab.FOR_YOU

        cacheMutex.withLock {
            val cached = cache[key]
            if (cached != null && System.currentTimeMillis() - cached.fetchedAtMs <= CACHE_TTL_MS) {
                return cached.reels
            }
        }

        val query = PixabayReelsParser.queryForTab(key)
        val encodedKey = URLEncoder.encode(PixabayConfig.apiKey, "UTF-8")
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val url = "https://pixabay.com/api/videos/?key=$encodedKey&q=$encodedQuery&video_type=all&safesearch=true&per_page=15"

        val fetched = withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "Pixabay API returned HTTP ${response.code}")
                        return@withContext emptyList()
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) return@withContext emptyList()
                    PixabayReelsParser.parseVideosResponse(body, key)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Pixabay API fetch failed; using verified built-in MP4 fallbacks", e)
                emptyList()
            }
        }

        if (fetched.isNotEmpty()) {
            cacheMutex.withLock {
                cache[key] = CacheEntry(
                    fetchedAtMs = System.currentTimeMillis(),
                    reels = fetched
                )
            }
        }
        return fetched
    }
}

class PendingReelsRepository : ReelsRepository {
    override val serviceStatus: ServiceStatus = ServiceStatus.PendingConfiguration(
        serviceName = "Educational Reels & Media CDN",
        summary = "Short-form study video streaming and creator uploads require a video storage/CDN backend."
    )

    override fun observeReels(uid: String?, tab: ReelFeedTab?): Flow<List<ReelDoc>> = flow {
        val cachedPixabay = PixabayReelsService.getCachedReels(tab)
        emit(
            mergeReelsFeed(
                firestoreReels = emptyList(),
                pixabayReels = cachedPixabay,
                tab = tab,
                fallback = getFallbackReels(tab)
            )
        )
        if (cachedPixabay.isEmpty() && PixabayConfig.isConfigured()) {
            val freshPixabay = PixabayReelsService.fetchCategoryReels(tab)
            if (freshPixabay.isNotEmpty()) {
                emit(
                    mergeReelsFeed(
                        firestoreReels = emptyList(),
                        pixabayReels = freshPixabay,
                        tab = tab,
                        fallback = getFallbackReels(tab)
                    )
                )
            }
        }
    }

    override fun getFallbackReels(tab: ReelFeedTab?): List<ReelDoc> =
        CURATED_STUDY_REELS.filter { tab == null || it.categoryTab == tab.name }

    override suspend fun ensureSeededReels(): Result<Unit> = Result.success(Unit)

    override suspend fun publishReel(
        title: String,
        description: String,
        subjectLabel: String,
        categoryTab: ReelFeedTab,
        videoUrl: String
    ): Result<String> = Result.failure(IllegalStateException("Reels backend not configured."))

    override suspend fun toggleLike(reel: ReelDoc): Result<Unit> =
        Result.failure(IllegalStateException("Reels backend not configured."))

    override suspend fun toggleBookmark(reel: ReelDoc): Result<Unit> =
        Result.failure(IllegalStateException("Reels backend not configured."))

    override fun observeActiveStatuses(uid: String?, friendUids: Set<String>): Flow<List<UserStatusDoc>> = flow { emit(emptyList()) }
    override suspend fun createStatus(
        authorName: String,
        authorPhotoUrl: String?,
        statusType: StatusType,
        text: String,
        backgroundColorHex: String?,
        mediaUrl: String?,
        privacyMode: StatusPrivacyMode,
        allowedUids: List<String>,
        excludedUids: List<String>,
        filterName: String?,
        songTitle: String?,
        songUrl: String?,
        overlayText: String?,
        fontStyle: String?,
        durationSeconds: Int?
    ): Result<String> = Result.failure(IllegalStateException("Updates backend not configured."))
    override suspend fun markStatusViewed(status: UserStatusDoc): Result<Unit> = Result.success(Unit)
    override suspend fun markStatusScreenshot(status: UserStatusDoc): Result<Unit> = Result.success(Unit)
    override fun observeStatusViewers(
        statusId: String,
        fallbackViewerUids: List<String>
    ): Flow<List<StatusViewerRecord>> = flow { emit(emptyList()) }
    override suspend fun deleteStatus(statusId: String): Result<Unit> =
        Result.failure(IllegalStateException("Updates backend not configured."))

    override fun observeChannels(uid: String?): Flow<List<StudyChannelDoc>> = flow { emit(emptyList()) }
    override suspend fun createChannel(
        creatorName: String,
        name: String,
        description: String,
        category: ChannelCategory,
        iconEmoji: String,
        coverColorHex: String,
        coverImageUrl: String?,
        isPrivate: Boolean
    ): Result<String> = Result.failure(IllegalStateException("Updates backend not configured."))
    override suspend fun toggleJoinChannel(channel: StudyChannelDoc): Result<Unit> =
        Result.failure(IllegalStateException("Updates backend not configured."))
    override suspend fun deleteChannel(channelId: String): Result<Unit> =
        Result.failure(IllegalStateException("Updates backend not configured."))
    override fun observeChannelPosts(channelId: String, uid: String?): Flow<List<ChannelPostDoc>> =
        flow { emit(emptyList()) }
    override suspend fun publishChannelPost(
        channel: StudyChannelDoc,
        authorName: String,
        authorPhotoUrl: String?,
        postType: ChannelPostType,
        text: String,
        mediaUrl: String?,
        accentColorHex: String?
    ): Result<String> = Result.failure(IllegalStateException("Updates backend not configured."))
    override suspend fun toggleChannelPostLike(channelId: String, post: ChannelPostDoc): Result<Unit> =
        Result.failure(IllegalStateException("Updates backend not configured."))
    override suspend fun deleteChannelPost(channelId: String, postId: String): Result<Unit> =
        Result.failure(IllegalStateException("Updates backend not configured."))
}

class FirestoreReelsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : ReelsRepository {

    constructor(context: Context, auth: FirebaseAuth) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = auth
    )

    override val serviceStatus: ServiceStatus = ServiceStatus.Connected

    // Stores likes/bookmarks for curated MP4 reels without requiring writes to seed docs
    private val externalReactions = MutableStateFlow<Map<String, Pair<Set<String>, Set<String>>>>(emptyMap())

    override fun getFallbackReels(tab: ReelFeedTab?): List<ReelDoc> {
        return CURATED_STUDY_REELS.filter { tab == null || it.categoryTab == tab.name }
    }

    override fun observeReels(uid: String?, tab: ReelFeedTab?): Flow<List<ReelDoc>> {
        val pixabayFlow = flow {
            val cached = PixabayReelsService.getCachedReels(tab)
            emit(cached)
            if (cached.isEmpty() && PixabayConfig.isConfigured()) {
                val fresh = PixabayReelsService.fetchCategoryReels(tab)
                if (fresh.isNotEmpty()) {
                    emit(fresh)
                }
            }
        }

        if (uid.isNullOrBlank() || auth.currentUser?.uid != uid) {
            return combine(pixabayFlow, externalReactions) { pixabayReels, reactions ->
                mergeReelsFeed(
                    firestoreReels = emptyList(),
                    pixabayReels = pixabayReels,
                    tab = tab,
                    fallback = getFallbackReels(tab),
                    reactionOverlay = reactions
                )
            }
        }

        val path = REELS_COLLECTION
        val firestoreFlow = db.collection(path)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        ReelDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    Log.w(TAG, "Falling back to curated MP4 reels after Firestore error", exceptionToLog)
                }
                emit(emptyList())
            }

        return combine(firestoreFlow, pixabayFlow, externalReactions) { firestoreDocs, pixabayReels, reactions ->
            mergeReelsFeed(
                firestoreReels = firestoreDocs,
                pixabayReels = pixabayReels,
                tab = tab,
                fallback = getFallbackReels(tab),
                reactionOverlay = reactions
            )
        }
    }

    override suspend fun ensureSeededReels(): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("User must be signed in to seed reels."))
        return try {
            val existing = db.collection(REELS_COLLECTION)
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) {
                return Result.success(Unit)
            }
            val creatorName = currentUser.displayName?.trim()?.take(80)
                ?.takeIf { it.isNotBlank() } ?: "StudyVerse Educator"
            val batch = db.batch()
            CURATED_STUDY_REELS.forEach { seed ->
                val docRef = db.collection(REELS_COLLECTION).document(seed.id)
                batch.set(
                    docRef,
                    mapOf(
                        "creatorUid" to currentUser.uid,
                        "creatorName" to creatorName,
                        "title" to seed.title,
                        "description" to seed.description,
                        "subjectLabel" to seed.subjectLabel,
                        "categoryTab" to seed.categoryTab,
                        "videoUrl" to seed.videoUrl,
                        "likedByUids" to emptyList<String>(),
                        "savedByUids" to emptyList<String>(),
                        "commentCount" to seed.commentCount,
                        "isCuratedSeed" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, REELS_COLLECTION)
            Result.failure(e)
        }
    }

    override suspend fun publishReel(
        title: String,
        description: String,
        subjectLabel: String,
        categoryTab: ReelFeedTab,
        videoUrl: String
    ): Result<String> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google to publish an educational reel."))
        val trimmedTitle = title.trim().take(120)
        val trimmedDesc = description.trim().take(400)
        val trimmedSubject = subjectLabel.trim().take(50).ifBlank { categoryTab.label }
        val trimmedUrl = videoUrl.trim().take(1000)

        if (trimmedTitle.length < 2) {
            return Result.failure(IllegalArgumentException("Reel title must be at least 2 characters."))
        }
        if (trimmedDesc.length < 2) {
            return Result.failure(IllegalArgumentException("Reel description must be at least 2 characters."))
        }
        if (!trimmedUrl.startsWith("https://") || trimmedUrl.length < 12) {
            return Result.failure(IllegalArgumentException("Provide a valid public HTTPS video URL."))
        }

        val reelId = "reel_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docRef = db.collection(REELS_COLLECTION).document(reelId)
        val creatorName = currentUser.displayName?.trim()?.take(80)
            ?.takeIf { it.isNotBlank() } ?: "StudyVerse Learner"

        val payload = buildMap<String, Any> {
            put("creatorUid", currentUser.uid)
            put("creatorName", creatorName)
            put("title", trimmedTitle)
            put("description", trimmedDesc)
            put("subjectLabel", trimmedSubject)
            put("categoryTab", categoryTab.name)
            put("videoUrl", trimmedUrl)
            put("likedByUids", emptyList<String>())
            put("savedByUids", emptyList<String>())
            put("commentCount", 0L)
            put("isCuratedSeed", false)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return try {
            docRef.set(payload).await()
            Result.success(reelId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleLike(reel: ReelDoc): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to like reels."))
        if (reel.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid reel reference."))
        }
        if (reel.isCuratedSeed) {
            externalReactions.update { current ->
                val prev = current[reel.id] ?: (reel.likedByUids.toSet() to reel.savedByUids.toSet())
                val nextLikes = if (uid in prev.first) prev.first - uid else prev.first + uid
                current + (reel.id to (nextLikes to prev.second))
            }
            return Result.success(Unit)
        }
        val docRef = db.collection(REELS_COLLECTION).document(reel.id)
        val alreadyLiked = uid in reel.likedByUids
        val updatedLikes = if (alreadyLiked) {
            reel.likedByUids.filterNot { it == uid }
        } else {
            (reel.likedByUids + uid).distinct().take(500)
        }
        return try {
            docRef.update(
                mapOf(
                    "likedByUids" to updatedLikes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleBookmark(reel: ReelDoc): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to bookmark reels."))
        if (reel.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid reel reference."))
        }
        if (reel.isCuratedSeed) {
            externalReactions.update { current ->
                val prev = current[reel.id] ?: (reel.likedByUids.toSet() to reel.savedByUids.toSet())
                val nextSaves = if (uid in prev.second) prev.second - uid else prev.second + uid
                current + (reel.id to (prev.first to nextSaves))
            }
            return Result.success(Unit)
        }
        val docRef = db.collection(REELS_COLLECTION).document(reel.id)
        val alreadySaved = uid in reel.savedByUids
        val updatedSaves = if (alreadySaved) {
            reel.savedByUids.filterNot { it == uid }
        } else {
            (reel.savedByUids + uid).distinct().take(500)
        }
        return try {
            docRef.update(
                mapOf(
                    "savedByUids" to updatedSaves,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override fun observeActiveStatuses(uid: String?, friendUids: Set<String>): Flow<List<UserStatusDoc>> {
        if (uid.isNullOrBlank() || auth.currentUser?.uid != uid) {
            return flow { emit(emptyList()) }
        }
        val path = USER_STATUSES_COLLECTION
        return db.collection(path)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snapshot ->
                val nowMs = System.currentTimeMillis()
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        UserStatusDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.let { parsed ->
                        val resolvedSongUrl = parsed.songUrl?.trim()?.takeIf { it.isNotBlank() }
                            ?: doc.getString("songUrl")?.trim()?.takeIf { it.isNotBlank() }
                            ?: doc.getString("audioUrl")?.trim()?.takeIf { it.isNotBlank() }
                        val resolvedSongTitle = parsed.songTitle?.trim()?.takeIf { it.isNotBlank() }
                            ?: doc.getString("songTitle")?.trim()?.takeIf { it.isNotBlank() }
                        val explicitDuration = doc.getLong("durationSeconds")?.toInt()?.takeIf { it in 5..120 }
                        val rawFontStyle = parsed.fontStyle?.trim()?.takeIf { it.isNotBlank() }
                            ?: doc.getString("fontStyle")?.trim()?.takeIf { it.isNotBlank() }
                        val resolvedFontStyle = when {
                            rawFontStyle != null && explicitDuration != null && !rawFontStyle.contains("dur=") ->
                                "${rawFontStyle.substringBefore('|')}|dur=$explicitDuration".take(32)
                            rawFontStyle != null -> rawFontStyle
                            explicitDuration != null -> "dur=$explicitDuration"
                            else -> null
                        }
                        val enriched = parsed.copy(
                            songUrl = resolvedSongUrl,
                            songTitle = resolvedSongTitle,
                            fontStyle = resolvedFontStyle
                        )
                        StatusStudioCodec.decode(enriched)
                    }
                }.filter { status ->
                    status.filterName != USER_NOTE_FILTER_TAG &&
                        status.isActive(nowMs) &&
                        status.isVisibleTo(uid, friendUids)
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    Log.w(TAG, "Failed to observe user_statuses", exceptionToLog)
                }
                emit(emptyList())
            }
    }

    override suspend fun createStatus(
        authorName: String,
        authorPhotoUrl: String?,
        statusType: StatusType,
        text: String,
        backgroundColorHex: String?,
        mediaUrl: String?,
        privacyMode: StatusPrivacyMode,
        allowedUids: List<String>,
        excludedUids: List<String>,
        filterName: String?,
        songTitle: String?,
        songUrl: String?,
        overlayText: String?,
        fontStyle: String?,
        durationSeconds: Int?
    ): Result<String> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google to post a 24-hour status."))
        val safeName = authorName.trim().take(80)
            .ifBlank { currentUser.displayName?.trim()?.take(80).orEmpty() }
            .ifBlank { "StudyVerse Learner" }
        val safeText = text.trim().take(600)
        val safeMediaUrl = mediaUrl?.trim()?.take(1000)?.takeIf { it.startsWith("https://") }
        val safePhotoUrl = authorPhotoUrl?.trim()?.take(500)?.takeIf { it.isNotBlank() }
        val safeBgHex = backgroundColorHex?.trim()?.take(16)?.takeIf { it.length >= 4 }
        val safeFilterName = filterName?.trim()?.take(40)?.takeIf { it.isNotBlank() }
        val safeSongTitle = songTitle?.trim()?.take(100)?.takeIf { it.isNotBlank() }
        val safeSongUrl = songUrl?.trim()?.take(1000)?.takeIf {
            it.startsWith("https://") || it.startsWith("builtin:")
        }
        val safeOverlayText = overlayText?.trim()?.take(200)?.takeIf { it.isNotBlank() }
        val validDuration = durationSeconds?.takeIf { it in 5..120 }
        val baseFontStyle = fontStyle?.trim()?.takeIf { it.isNotBlank() }
        val safeFontStyle = when {
            baseFontStyle != null && validDuration != null && !baseFontStyle.contains("dur=") ->
                "${baseFontStyle.substringBefore('|')}|dur=$validDuration".take(32)
            baseFontStyle != null -> baseFontStyle.take(32)
            validDuration != null -> "dur=$validDuration"
            else -> null
        }
        val safeAllowed = if (privacyMode == StatusPrivacyMode.ONLY_WITH) {
            allowedUids.filter { it.isNotBlank() && it != currentUser.uid }.distinct().take(500)
        } else {
            emptyList()
        }
        val safeExcluded = if (privacyMode == StatusPrivacyMode.EXCEPT) {
            excludedUids.filter { it.isNotBlank() && it != currentUser.uid }.distinct().take(500)
        } else {
            emptyList()
        }

        if (statusType == StatusType.TEXT && safeText.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter text or shayari for your status."))
        }
        if ((statusType == StatusType.IMAGE || statusType == StatusType.VIDEO) && safeMediaUrl == null) {
            return Result.failure(IllegalArgumentException("Upload a photo or short video first."))
        }

        val storySafetyCheck = ChildSafetyGuard.inspectText(
            rawText = listOfNotNull(safeText, safeOverlayText, safeSongTitle).joinToString(" "),
            surfaceLabel = "story"
        )
        if (storySafetyCheck is ChildSafetyCheckResult.Flagged) {
            SafetyAlertLogger.logSafetyAlertWithDb(
                db = db,
                evidenceSummary = storySafetyCheck.evidenceSummary,
                chatOrContextId = "story:${currentUser.uid}"
            )
            return Result.failure(IllegalStateException(storySafetyCheck.reason))
        }

        val statusId = "st_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val docRef = db.collection(USER_STATUSES_COLLECTION).document(statusId)
        val expiresAt = Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))

        val payload = buildMap<String, Any> {
            put("authorUid", currentUser.uid)
            put("authorName", safeName)
            if (safePhotoUrl != null) put("authorPhotoUrl", safePhotoUrl)
            put("statusType", statusType.wireValue)
            put("text", safeText)
            if (safeBgHex != null) put("backgroundColorHex", safeBgHex)
            if (safeMediaUrl != null) put("mediaUrl", safeMediaUrl)
            if (safeFilterName != null) put("filterName", safeFilterName)
            if (safeSongTitle != null) put("songTitle", safeSongTitle)
            if (safeSongUrl != null) put("songUrl", safeSongUrl)
            if (safeOverlayText != null) put("overlayText", safeOverlayText)
            if (safeFontStyle != null) put("fontStyle", safeFontStyle)
            put("viewerUids", emptyList<String>())
            put("privacyMode", privacyMode.wireValue)
            put("allowedUids", safeAllowed)
            put("excludedUids", safeExcluded)
            put("expiresAt", expiresAt)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return try {
            docRef.set(payload).await()
            Result.success(statusId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun markStatusViewed(status: UserStatusDoc): Result<Unit> {
        return recordStatusViewerEntry(status = status, tookScreenshot = false)
    }

    override suspend fun markStatusScreenshot(status: UserStatusDoc): Result<Unit> {
        return recordStatusViewerEntry(status = status, tookScreenshot = true)
    }

    private suspend fun recordStatusViewerEntry(
        status: UserStatusDoc,
        tookScreenshot: Boolean
    ): Result<Unit> {
        val currentUser = auth.currentUser ?: return Result.success(Unit)
        val uid = currentUser.uid
        if (status.id.isBlank() || status.authorUid == uid) {
            return Result.success(Unit)
        }
        val docRef = db.collection(USER_STATUSES_COLLECTION).document(status.id)
        val viewRef = docRef.collection("views").document(uid)
        return try {
            if (uid !in status.viewerUids) {
                val updatedViewers = (status.viewerUids + uid).distinct().take(500)
                runCatching {
                    docRef.update(
                        mapOf(
                            "viewerUids" to updatedViewers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val existingViewSnap = runCatching { viewRef.get().await() }.getOrNull()
            val alreadyExists = existingViewSnap?.exists() == true
            val existingScreenshot = existingViewSnap?.getBoolean("tookScreenshot") == true
            val existingViewedAt = existingViewSnap?.getTimestamp(
                "viewedAt",
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            // Skip redundant write if viewer record already exists and screenshot flag doesn't need upgrade
            if (alreadyExists && (!tookScreenshot || existingScreenshot)) {
                return Result.success(Unit)
            }

            val dirSnap = runCatching {
                db.collection("user_directory").document(uid).get().await()
            }.getOrNull()
            val displayName = dirSnap?.getString("displayName")?.trim()?.take(80)
                ?.takeIf { it.isNotBlank() }
                ?: currentUser.displayName?.trim()?.take(80)?.takeIf { it.isNotBlank() }
                ?: "StudyVerse Learner"
            val username = dirSnap?.getString("username")?.trim()?.take(40)
                ?.takeIf { it.isNotBlank() }
            val photoUrl = dirSnap?.getString("photoUrl")?.trim()?.take(500)
                ?.takeIf { it.isNotBlank() }
                ?: currentUser.photoUrl?.toString()?.trim()?.take(500)?.takeIf { it.isNotBlank() }

            val payload = buildMap<String, Any> {
                put("viewerUid", uid)
                put("displayName", displayName)
                if (username != null) put("username", username)
                if (photoUrl != null) put("photoUrl", photoUrl)
                put("tookScreenshot", tookScreenshot || existingScreenshot)
                put("viewedAt", existingViewedAt ?: FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            viewRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, viewRef.path)
            Result.failure(e)
        }
    }

    override fun observeStatusViewers(
        statusId: String,
        fallbackViewerUids: List<String>
    ): Flow<List<StatusViewerRecord>> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || statusId.isBlank()) {
            return flow { emit(emptyList()) }
        }
        val viewsPath = "$USER_STATUSES_COLLECTION/$statusId/views"
        return db.collection(USER_STATUSES_COLLECTION)
            .document(statusId)
            .collection("views")
            .orderBy("viewedAt", Query.Direction.DESCENDING)
            .limit(200)
            .snapshots()
            .map { snapshot ->
                val recordsByUid = LinkedHashMap<String, StatusViewerRecord>()
                snapshot.documents.forEach { doc ->
                    val viewerUid = doc.getString("viewerUid")?.takeIf { it.isNotBlank() } ?: doc.id
                    val displayName = doc.getString("displayName")?.takeIf { it.isNotBlank() } ?: "StudyVerse Learner"
                    val username = doc.getString("username")?.takeIf { it.isNotBlank() }
                    val photoUrl = doc.getString("photoUrl")?.takeIf { it.isNotBlank() }
                    val tookScreenshot = doc.getBoolean("tookScreenshot") == true
                    val viewedAt = doc.getTimestamp(
                        "viewedAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    recordsByUid[viewerUid] = StatusViewerRecord(
                        viewerUid = viewerUid,
                        displayName = displayName,
                        username = username,
                        photoUrl = photoUrl,
                        tookScreenshot = tookScreenshot,
                        viewedAt = viewedAt
                    )
                }

                // Enrich any legacy viewerUids that viewed before the /views subcollection existed
                val missingUids = fallbackViewerUids
                    .filter { it.isNotBlank() && it !in recordsByUid }
                    .distinct()
                    .take(50)
                for (missingUid in missingUids) {
                    val dirSnap = runCatching {
                        db.collection("user_directory").document(missingUid).get().await()
                    }.getOrNull()
                    val displayName = dirSnap?.getString("displayName")?.takeIf { it.isNotBlank() }
                        ?: "StudyVerse User"
                    val username = dirSnap?.getString("username")?.takeIf { it.isNotBlank() }
                    val photoUrl = dirSnap?.getString("photoUrl")?.takeIf { it.isNotBlank() }
                    recordsByUid[missingUid] = StatusViewerRecord(
                        viewerUid = missingUid,
                        displayName = displayName,
                        username = username,
                        photoUrl = photoUrl,
                        tookScreenshot = false,
                        viewedAt = null
                    )
                }

                recordsByUid.values.sortedByDescending { it.viewedAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, viewsPath)
                    Log.w(TAG, "Failed to observe status viewers for $statusId", exceptionToLog)
                }
                emit(emptyList())
            }
    }

    override suspend fun deleteStatus(statusId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in to delete your status."))
        if (statusId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid status ID."))
        }
        val docRef = db.collection(USER_STATUSES_COLLECTION).document(statusId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override fun observeChannels(uid: String?): Flow<List<StudyChannelDoc>> {
        if (uid.isNullOrBlank() || auth.currentUser?.uid != uid) {
            return flow { emit(emptyList()) }
        }
        val path = STUDY_CHANNELS_COLLECTION
        val publicFlow = db.collection(path)
            .whereEqualTo("isPrivate", false)
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        StudyChannelDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    Log.w(TAG, "Failed to observe public channels", exceptionToLog)
                }
                emit(emptyList())
            }

        val joinedFlow = db.collection(path)
            .whereArrayContains("memberUids", uid)
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        StudyChannelDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    Log.w(TAG, "Failed to observe joined channels", exceptionToLog)
                }
                emit(emptyList())
            }

        return combine(publicFlow, joinedFlow) { publicList, joinedList ->
            val byId = LinkedHashMap<String, StudyChannelDoc>()
            joinedList.forEach { byId[it.id] = it }
            publicList.forEach { byId.putIfAbsent(it.id, it) }
            byId.values.sortedByDescending { ch ->
                ch.updatedAt?.toDate()?.time ?: ch.createdAt?.toDate()?.time ?: 0L
            }
        }
    }

    override suspend fun createChannel(
        creatorName: String,
        name: String,
        description: String,
        category: ChannelCategory,
        iconEmoji: String,
        coverColorHex: String,
        coverImageUrl: String?,
        isPrivate: Boolean
    ): Result<String> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google to create a channel or group."))
        val safeName = name.trim().take(80)
        val safeDesc = description.trim().take(300)
        val safeCreator = creatorName.trim().take(80)
            .ifBlank { currentUser.displayName?.trim()?.take(80).orEmpty() }
            .ifBlank { "StudyVerse Member" }
        val safeEmoji = iconEmoji.trim().take(12).ifBlank { "✨" }
        val safeColor = coverColorHex.trim().take(16).ifBlank { "#4F46E5" }
        val safeCoverUrl = coverImageUrl?.trim()?.take(1000)?.takeIf { it.startsWith("https://") }
        val safeCategory = if (category == ChannelCategory.ALL) ChannelCategory.COMMUNITY else category

        if (safeName.length < 2) {
            return Result.failure(IllegalArgumentException("Channel or group name must be at least 2 characters."))
        }

        val channelId = "ch_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val docRef = db.collection(STUDY_CHANNELS_COLLECTION).document(channelId)
        val payload = buildMap<String, Any> {
            put("creatorUid", currentUser.uid)
            put("creatorName", safeCreator)
            put("name", safeName)
            put("description", safeDesc)
            put("category", safeCategory.wireValue)
            put("iconEmoji", safeEmoji)
            put("coverColorHex", safeColor)
            if (safeCoverUrl != null) put("coverImageUrl", safeCoverUrl)
            put("isPrivate", isPrivate)
            put("memberUids", listOf(currentUser.uid))
            put("memberCount", 1L)
            put("postCount", 0L)
            put("lastPostPreview", "")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return try {
            docRef.set(payload).await()
            Result.success(channelId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleJoinChannel(channel: StudyChannelDoc): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to join channels."))
        if (channel.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid channel ID."))
        }
        val isMember = uid in channel.memberUids
        val updatedMembers = if (isMember) {
            channel.memberUids.filterNot { it == uid }
        } else {
            (channel.memberUids + uid).distinct().take(500)
        }
        val docRef = db.collection(STUDY_CHANNELS_COLLECTION).document(channel.id)
        return try {
            docRef.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "memberCount" to updatedMembers.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteChannel(channelId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in to delete a channel."))
        if (channelId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid channel ID."))
        }
        val docRef = db.collection(STUDY_CHANNELS_COLLECTION).document(channelId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override fun observeChannelPosts(channelId: String, uid: String?): Flow<List<ChannelPostDoc>> {
        if (channelId.isBlank() || uid.isNullOrBlank() || auth.currentUser?.uid != uid) {
            return flow { emit(emptyList()) }
        }
        val path = "$STUDY_CHANNELS_COLLECTION/$channelId/posts"
        return db.collection(STUDY_CHANNELS_COLLECTION)
            .document(channelId)
            .collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        ChannelPostDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    Log.w(TAG, "Failed to observe channel posts", exceptionToLog)
                }
                emit(emptyList())
            }
    }

    override suspend fun publishChannelPost(
        channel: StudyChannelDoc,
        authorName: String,
        authorPhotoUrl: String?,
        postType: ChannelPostType,
        text: String,
        mediaUrl: String?,
        accentColorHex: String?
    ): Result<String> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google to share posts."))
        if (channel.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid channel."))
        }
        val safeText = text.trim().take(2000)
        val safeMediaUrl = mediaUrl?.trim()?.take(1000)?.takeIf { it.startsWith("https://") }
        val safeName = authorName.trim().take(80)
            .ifBlank { currentUser.displayName?.trim()?.take(80).orEmpty() }
            .ifBlank { "StudyVerse Member" }
        val safePhoto = authorPhotoUrl?.trim()?.take(500)?.takeIf { it.isNotBlank() }
        val safeAccent = accentColorHex?.trim()?.take(16)?.takeIf { it.length >= 4 }

        if ((postType == ChannelPostType.TEXT || postType == ChannelPostType.SHAYARI) && safeText.isBlank()) {
            return Result.failure(IllegalArgumentException("Write a message or shayari before posting."))
        }
        if ((postType == ChannelPostType.IMAGE || postType == ChannelPostType.VIDEO) && safeMediaUrl == null) {
            return Result.failure(IllegalArgumentException("Upload a photo or video first."))
        }

        val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val channelRef = db.collection(STUDY_CHANNELS_COLLECTION).document(channel.id)
        val postRef = channelRef.collection("posts").document(postId)

        val payload = buildMap<String, Any> {
            put("channelId", channel.id)
            put("authorUid", currentUser.uid)
            put("authorName", safeName)
            if (safePhoto != null) put("authorPhotoUrl", safePhoto)
            put("postType", postType.wireValue)
            put("text", safeText)
            if (safeMediaUrl != null) put("mediaUrl", safeMediaUrl)
            if (safeAccent != null) put("accentColorHex", safeAccent)
            put("likedByUids", emptyList<String>())
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        val preview = when {
            safeText.isNotBlank() -> safeText.take(180)
            postType == ChannelPostType.IMAGE -> "📷 Shared a photo"
            postType == ChannelPostType.VIDEO -> "🎬 Shared a video"
            else -> "New update"
        }

        return try {
            postRef.set(payload).await()
            runCatching {
                channelRef.update(
                    mapOf(
                        "postCount" to (channel.postCount + 1L),
                        "lastPostPreview" to preview,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(postId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, postRef.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleChannelPostLike(channelId: String, post: ChannelPostDoc): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to like posts."))
        if (channelId.isBlank() || post.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid post reference."))
        }
        val postRef = db.collection(STUDY_CHANNELS_COLLECTION)
            .document(channelId)
            .collection("posts")
            .document(post.id)
        val updatedLikes = if (uid in post.likedByUids) {
            post.likedByUids.filterNot { it == uid }
        } else {
            (post.likedByUids + uid).distinct().take(500)
        }
        return try {
            postRef.update(
                mapOf(
                    "likedByUids" to updatedLikes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, postRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteChannelPost(channelId: String, postId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in to delete posts."))
        if (channelId.isBlank() || postId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid post reference."))
        }
        val postRef = db.collection(STUDY_CHANNELS_COLLECTION)
            .document(channelId)
            .collection("posts")
            .document(postId)
        return try {
            postRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, postRef.path)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "FirestoreReelsRepo"
        const val REELS_COLLECTION = "reels"
        const val USER_STATUSES_COLLECTION = "user_statuses"
        const val STUDY_CHANNELS_COLLECTION = "study_channels"
    }
}

private val CURATED_STUDY_REELS = listOf(
    // Exam Shorts (UPSC / GK, Physics, Space Tech, Math Tricks, Coding)
    ReelDoc(
        id = "exam_upsc_articles",
        creatorUid = "studyverse_seed",
        creatorName = "Polity Mentor",
        title = "Articles 14–32 Fundamental Rights Recall",
        description = "Memorize all six Fundamental Rights & writ jurisdictions in 60 seconds for UPSC Prelims, SSC & State PCS.",
        subjectLabel = "UPSC / GK",
        categoryTab = ReelFeedTab.EXAM_SHORTS.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_1.mp4",
        commentCount = 24L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_900L, 0)
    ),
    ReelDoc(
        id = "exam_physics_fields",
        creatorUid = "studyverse_seed",
        creatorName = "Physics Wallah Lab",
        title = "Electromagnetism & Right-Hand Rule",
        description = "High-yield magnetic flux, Lorentz force, and Lenz's Law direction tricks for JEE, NEET & Defence.",
        subjectLabel = "Physics",
        categoryTab = ReelFeedTab.EXAM_SHORTS.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_2.mp4",
        commentCount = 19L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_850L, 0)
    ),
    ReelDoc(
        id = "exam_space_orbits",
        creatorUid = "studyverse_seed",
        creatorName = "ISRO Science Desk",
        title = "Escape Velocity & Geostationary Orbits",
        description = "How PSLV & LVM3 rockets inject satellites into LEO vs GTO trajectories — essential Space Tech GK.",
        subjectLabel = "Space Tech",
        categoryTab = ReelFeedTab.EXAM_SHORTS.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-1/mp4/android-screens-10s.mp4",
        commentCount = 31L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_800L, 0)
    ),
    ReelDoc(
        id = "exam_math_ratios",
        creatorUid = "studyverse_seed",
        creatorName = "Quant Express",
        title = "Ratio, Mixture & Percentage in 15s",
        description = "Eliminate lengthy equations in SSC CGL, Railway & Banking Prelims Quantitative Aptitude.",
        subjectLabel = "Math Tricks",
        categoryTab = ReelFeedTab.EXAM_SHORTS.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_3.mp4",
        commentCount = 16L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_750L, 0)
    ),
    ReelDoc(
        id = "exam_coding_complexity",
        creatorUid = "studyverse_seed",
        creatorName = "CS Fundamentals",
        title = "Binary Search & O(log n) Intuition",
        description = "Why halving sorted search spaces drops a million comparisons down to 20 steps.",
        subjectLabel = "Coding",
        categoryTab = ReelFeedTab.EXAM_SHORTS.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-1/mp4/android-screens-25s.mp4",
        commentCount = 14L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_700L, 0)
    ),

    // Quick Concepts (bite-sized STEM & fast revision)
    ReelDoc(
        id = "qc_physics_newton",
        creatorUid = "studyverse_seed",
        creatorName = "StudyVerse STEM",
        title = "Newton's Laws & Free Body Diagrams",
        description = "Instant visual checklist for tension, normal reaction & pseudo-forces in Class 11–12 Physics.",
        subjectLabel = "Physics",
        categoryTab = ReelFeedTab.QUICK_CONCEPTS.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_4.mp4",
        commentCount = 15L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_650L, 0)
    ),
    ReelDoc(
        id = "qc_coding_recursion",
        creatorUid = "studyverse_seed",
        creatorName = "Dev Mentor",
        title = "Recursion Call Stack Explained Fast",
        description = "Understand base cases, stack frames & tail recursion visually for Computer Science exams.",
        subjectLabel = "Coding",
        categoryTab = ReelFeedTab.QUICK_CONCEPTS.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-1/mp4/android-screens-10s.mp4",
        commentCount = 12L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_600L, 0)
    ),
    ReelDoc(
        id = "qc_upsc_modern_history",
        creatorUid = "studyverse_seed",
        creatorName = "History Booster",
        title = "Modern India Timeline: 1857–1947",
        description = "Chronological memory anchors for Congress sessions, movements & acts for UPSC & State PCS.",
        subjectLabel = "UPSC / GK",
        categoryTab = ReelFeedTab.QUICK_CONCEPTS.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_5.mp4",
        commentCount = 18L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_550L, 0)
    ),
    ReelDoc(
        id = "qc_math_vedic_squares",
        creatorUid = "studyverse_seed",
        creatorName = "Speed Maths",
        title = "Mental Squares Ending in 5 & Vedic Cubes",
        description = "Compute two-digit squares and cube roots mentally under 5 seconds during timed mock tests.",
        subjectLabel = "Math Tricks",
        categoryTab = ReelFeedTab.QUICK_CONCEPTS.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-1/mp4/android-screens-25s.mp4",
        commentCount = 11L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_500L, 0)
    ),
    ReelDoc(
        id = "qc_space_exoplanets",
        creatorUid = "studyverse_seed",
        creatorName = "Astro Club",
        title = "JWST Spectroscopy & Exoplanet Atmospheres",
        description = "How infrared transit spectra detect water vapor and biosignatures across light-years.",
        subjectLabel = "Space Tech",
        categoryTab = ReelFeedTab.QUICK_CONCEPTS.name,
        videoUrl = "https://test-videos.co.uk/vids/jellyfish/mp4/h264/720/Jellyfish_720_10s_1MB.mp4",
        commentCount = 9L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_450L, 0)
    ),

    // For You (entertainment, comedy, animation, music & lifestyle)
    ReelDoc(
        id = "foryou_comedy_highlights",
        creatorUid = "studyverse_seed",
        creatorName = "Campus Comedy",
        title = "Exam Season vs Weekend Study Break",
        description = "Relatable hostel laughter clip when everyone takes a five-minute chai break after mock tests.",
        subjectLabel = "Comedy • For You",
        categoryTab = ReelFeedTab.FOR_YOU.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_6.mp4",
        commentCount = 42L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_980L, 0)
    ),
    ReelDoc(
        id = "foryou_music_vibes",
        creatorUid = "studyverse_seed",
        creatorName = "Lo-Fi Lounge",
        title = "Evening Focus & Sunset Chill Vibes",
        description = "Smooth upbeat lifestyle clip to reset your mood between late-night revision sessions.",
        subjectLabel = "Music & Lifestyle",
        categoryTab = ReelFeedTab.FOR_YOU.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_2.mp4",
        commentCount = 29L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_940L, 0)
    ),
    ReelDoc(
        id = "foryou_action_break",
        creatorUid = "studyverse_seed",
        creatorName = "Story Reels",
        title = "High-Energy Motivation & Adventure Break",
        description = "Take a two-minute cinematic breather before diving back into your study streak.",
        subjectLabel = "Entertainment • For You",
        categoryTab = ReelFeedTab.FOR_YOU.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_3.mp4",
        commentCount = 34L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_910L, 0)
    ),
    ReelDoc(
        id = "foryou_escape_break",
        creatorUid = "studyverse_seed",
        creatorName = "Cinema Club",
        title = "Quick Comedy & Mystery Thriller Teaser",
        description = "Fun bite-sized clip curated for a quick brain refresh after tough revision blocks.",
        subjectLabel = "Comedy • Entertainment",
        categoryTab = ReelFeedTab.FOR_YOU.name,
        videoUrl = "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/720/Big_Buck_Bunny_720_10s_1MB.mp4",
        commentCount = 23L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_870L, 0)
    ),
    ReelDoc(
        id = "foryou_lifestyle_drive",
        creatorUid = "studyverse_seed",
        creatorName = "Weekend Reels",
        title = "Open Road Scenic Motivation Break",
        description = "Take a two-minute visual breather before diving back into your next study sprint.",
        subjectLabel = "Lifestyle • For You",
        categoryTab = ReelFeedTab.FOR_YOU.name,
        videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_4.mp4",
        commentCount = 17L,
        isCuratedSeed = true,
        createdAt = Timestamp(1_731_500_830L, 0)
    )
)

object BackendStatusRegistry {
    fun getAllIntegrations(): List<BackendIntegrationItem> = listOf(
        BackendIntegrationItem(
            id = "auth_google",
            name = "Firebase Auth (Google Sign-In)",
            purpose = "Real user authentication, persistent sessions & verified identity",
            status = ServiceStatus.Connected
        ),
        BackendIntegrationItem(
            id = "cloud_db",
            name = "Cloud Firestore Enterprise",
            purpose = "Profiles, privacy settings, daily goal sync, friendships & messages",
            status = ServiceStatus.Connected
        ),
        BackendIntegrationItem(
            id = "friends_chat",
            name = "Friends & Study Inbox",
            purpose = "Real-time 1-to-1 chats, friend requests, replies, blocks & reports",
            status = ServiceStatus.Connected
        ),
        BackendIntegrationItem(
            id = "auth_email",
            name = "Email/Password Client Auth",
            purpose = "Console enabled by owner; client SDK withheld by Credential-Manager-only policy",
            status = ServiceStatus.PendingConfiguration(
                "Policy Restricted",
                "Google Sign-In is active; client Email/Password SDK calls are excluded per AI Studio security rules"
            )
        ),
        BackendIntegrationItem(
            id = "firebase_storage",
            name = "Media Sharing (Cloudinary Free Tier)",
            purpose = if (CloudinaryConfig.isConfigured()) {
                "Direct photo, video, PDF & voice note uploads via Cloudinary unsigned API (zero Blaze billing)"
            } else {
                "Local MIME/size validation & voice notes ready; add CLOUDINARY_CLOUD_NAME & CLOUDINARY_UPLOAD_PRESET in Secrets panel"
            },
            status = if (CloudinaryConfig.isConfigured()) {
                ServiceStatus.Connected
            } else {
                ServiceStatus.PendingConfiguration(
                    "Cloudinary Unsigned Preset",
                    "Configure CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET in Secrets panel (free tier)"
                )
            }
        ),
        BackendIntegrationItem(
            id = "fcm_notifications",
            name = "Live Alerts & Local Notifications",
            purpose = "Real-time Firestore .snapshots() alerts & Android notification channels active (zero Blaze billing)",
            status = ServiceStatus.Connected
        ),
        BackendIntegrationItem(
            id = "webrtc_calling",
            name = "WebRTC Audio & Video Calling",
            purpose = if (com.example.calling.WebRtcIceConfig.isTurnConfigured()) {
                "Live 1-to-1 calling via org.webrtc, Firestore /calls signaling, Google STUN & Metered TURN"
            } else {
                "Live calling active via org.webrtc, Firestore /calls signaling & Google public STUN (stun.l.google.com:19302)"
            },
            status = if (com.example.calling.WebRtcIceConfig.isTurnConfigured()) {
                ServiceStatus.Connected
            } else {
                ServiceStatus.PendingConfiguration(
                    "Optional TURN Relay",
                    "Public STUN & Firestore /calls signaling active; add optional Metered.ca TURN keys in Secrets for strict cellular NATs"
                )
            }
        ),
        BackendIntegrationItem(
            id = "ai_tutor",
            name = "AI Tutor Engine",
            purpose = "Multimodal text, image, voice, and PDF doubt solving via Firebase AI Logic (gemini-3.5-flash-lite)",
            status = ServiceStatus.Connected
        ),
        BackendIntegrationItem(
            id = "reels_cdn",
            name = "Reels Video Streaming",
            purpose = if (PixabayConfig.isConfigured()) {
                "Live Pixabay HD MP4 category streams + Cloudinary creator uploads & verified fallbacks"
            } else {
                "Direct Media3 ExoPlayer MP4 streaming & Cloud Firestore /reels feed (add PIXABAY_API_KEY in Secrets for live Pixabay streams)"
            },
            status = ServiceStatus.Connected
        )
    )
}

object UserNotesStore {
    private const val TAG = "UserNotesStore"
    private const val USER_STATUSES_COLLECTION = "user_statuses"

    fun observeActiveNotes(
        @Suppress("UNUSED_PARAMETER") context: Context,
        currentUid: String?,
        friendUids: Set<String>
    ): Flow<List<UserNoteDoc>> {
        val auth = FirebaseAuth.getInstance()
        if (currentUid.isNullOrBlank() || auth.currentUser?.uid != currentUid) {
            return flow { emit(emptyList()) }
        }
        val db = FirebaseFirestore.getInstance()
        return db.collection(USER_STATUSES_COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snapshot ->
                val nowMs = System.currentTimeMillis()
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        UserStatusDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.let { parsed ->
                        val resolvedSongUrl = parsed.songUrl?.trim()?.takeIf { it.isNotBlank() }
                            ?: doc.getString("songUrl")?.trim()?.takeIf { it.isNotBlank() }
                            ?: doc.getString("audioUrl")?.trim()?.takeIf { it.isNotBlank() }
                        val resolvedSongTitle = parsed.songTitle?.trim()?.takeIf { it.isNotBlank() }
                            ?: doc.getString("songTitle")?.trim()?.takeIf { it.isNotBlank() }
                        val resolvedFontStyle = parsed.fontStyle?.trim()?.takeIf { it.isNotBlank() }
                            ?: doc.getString("fontStyle")?.trim()?.takeIf { it.isNotBlank() }
                        val enriched = parsed.copy(
                            songUrl = resolvedSongUrl,
                            songTitle = resolvedSongTitle,
                            fontStyle = resolvedFontStyle
                        )
                        UserNoteCodec.fromStatusDoc(enriched)
                    }
                }.filter { note ->
                    note.isActive(nowMs) &&
                        (note.authorUid == currentUid || note.authorUid in friendUids)
                }.distinctBy { it.authorUid }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError != null && auth.currentUser?.uid == currentUid) {
                    handleFirestoreError(firestoreError, OperationType.LIST, USER_STATUSES_COLLECTION)
                }
                Log.w(TAG, "Failed to observe active notes", error)
                emit(emptyList())
            }
    }

    suspend fun saveUserNote(
        @Suppress("UNUSED_PARAMETER") context: Context,
        authorName: String,
        authorPhotoUrl: String?,
        noteText: String,
        songTitle: String?,
        audioUrl: String?,
        clipStartMs: Long,
        durationSeconds: Int
    ): Result<Unit> {
        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google to share a note."))
        val safeAudioUrl = audioUrl?.trim()?.take(1000)?.takeIf {
            it.startsWith("https://") || it.startsWith("builtin:")
        }
        val cleanText = noteText.trim().take(USER_NOTE_MAX_CHARS)
        val rawCaption = when {
            cleanText.isNotBlank() -> cleanText
            safeAudioUrl != null -> "♪"
            else -> return Result.failure(IllegalArgumentException("Type a note or add a song first."))
        }
        val noteSafetyCheck = ChildSafetyGuard.inspectText(
            rawText = listOfNotNull(cleanText, songTitle).joinToString(" "),
            surfaceLabel = "user note"
        )
        if (noteSafetyCheck is ChildSafetyCheckResult.Flagged) {
            SafetyAlertLogger.logSafetyAlert(
                context = context,
                evidenceSummary = noteSafetyCheck.evidenceSummary,
                chatOrContextId = "note:${currentUser.uid}"
            )
            return Result.failure(IllegalStateException(noteSafetyCheck.reason))
        }
        val safeName = authorName.trim().take(80)
            .ifBlank { currentUser.displayName?.trim()?.take(80).orEmpty() }
            .ifBlank { "StudyVerse Learner" }
        val safePhotoUrl = authorPhotoUrl?.trim()?.take(500)?.takeIf { it.isNotBlank() }
        val safeSongTitle = songTitle?.trim()?.take(100)?.takeIf { it.isNotBlank() }
        val encodedFontStyle = UserNoteCodec.encodeFontStyle(clipStartMs, durationSeconds)
        val encodedText = StatusStudioCodec.encodeToTextField(
            caption = rawCaption,
            filterName = USER_NOTE_FILTER_TAG,
            songTitle = safeSongTitle,
            songUrl = safeAudioUrl,
            fontStyle = encodedFontStyle
        )

        val db = FirebaseFirestore.getInstance()
        return try {
            deleteExistingNotesForUser(db, currentUser.uid)

            val noteId = "note_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val docRef = db.collection(USER_STATUSES_COLLECTION).document(noteId)
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + USER_NOTE_EXPIRY_MS))
            val payload = buildMap<String, Any> {
                put("authorUid", currentUser.uid)
                put("authorName", safeName)
                if (safePhotoUrl != null) put("authorPhotoUrl", safePhotoUrl)
                put("statusType", StatusType.TEXT.wireValue)
                put("text", encodedText)
                put("filterName", USER_NOTE_FILTER_TAG)
                if (safeSongTitle != null) put("songTitle", safeSongTitle)
                if (safeAudioUrl != null) put("songUrl", safeAudioUrl)
                put("fontStyle", encodedFontStyle)
                put("viewerUids", emptyList<String>())
                put("privacyMode", StatusPrivacyMode.ALL_FRIENDS.wireValue)
                put("allowedUids", emptyList<String>())
                put("excludedUids", emptyList<String>())
                put("expiresAt", expiresAt)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, USER_STATUSES_COLLECTION)
            Result.failure(e)
        }
    }

    suspend fun deleteUserNote(@Suppress("UNUSED_PARAMETER") context: Context): Result<Unit> {
        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google to manage notes."))
        val db = FirebaseFirestore.getInstance()
        return try {
            deleteExistingNotesForUser(db, currentUser.uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, USER_STATUSES_COLLECTION)
            Result.failure(e)
        }
    }

    private suspend fun deleteExistingNotesForUser(db: FirebaseFirestore, uid: String) {
        val snap = db.collection(USER_STATUSES_COLLECTION)
            .whereEqualTo("authorUid", uid)
            .get()
            .await()
        snap.documents.forEach { doc ->
            val parsed = doc.toObject(UserStatusDoc::class.java) ?: return@forEach
            val decoded = StatusStudioCodec.decode(parsed)
            if (decoded.filterName == USER_NOTE_FILTER_TAG) {
                doc.reference.delete().await()
            }
        }
    }
}
