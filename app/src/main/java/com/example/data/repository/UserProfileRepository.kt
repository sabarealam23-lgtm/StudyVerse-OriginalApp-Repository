package com.example.data.repository

import android.content.Context
import android.os.Build
import com.example.R
import com.example.core.model.PrivateUserProfile
import com.example.core.model.PublicUserDirectory
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.notifications.ensureFirestoreOfflinePersistence
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID

data class DeviceSessionItem(
    val deviceId: String = "",
    val uid: String = "",
    val deviceModel: String = "",
    val osVersion: String = "",
    val isCurrentDevice: Boolean = false,
    val lastActiveAtMs: Long = 0L,
    val createdAtMs: Long = 0L
)

object DeviceSessionIdProvider {
    private const val PREFS_NAME = "studyverse_device_session_prefs"
    private const val KEY_DEVICE_ID = "installation_device_id"
    private val idLock = Any()

    fun getOrCreateDeviceId(context: Context): String {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = sp.getString(KEY_DEVICE_ID, null)
            ?.trim()
            ?.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{8,128}$")) }
        if (existing != null) return existing

        synchronized(idLock) {
            val rechecked = sp.getString(KEY_DEVICE_ID, null)
                ?.trim()
                ?.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{8,128}$")) }
            if (rechecked != null) return rechecked

            val generated = "dev_" + UUID.randomUUID().toString().replace("-", "").lowercase(Locale.ROOT)
            sp.edit().putString(KEY_DEVICE_ID, generated).apply()
            return generated
        }
    }

    fun currentDeviceModel(): String {
        val manufacturer = (Build.MANUFACTURER ?: "").trim()
        val model = (Build.MODEL ?: "").trim()
        val raw = when {
            model.isBlank() && manufacturer.isBlank() -> "Android Device"
            manufacturer.isBlank() -> model
            model.isBlank() -> manufacturer
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model"
        }.trim()
        val formatted = raw.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }
        return formatted.ifBlank { "Android Device" }.take(120)
    }

    fun currentOsVersion(): String {
        val release = (Build.VERSION.RELEASE ?: "").trim()
            .ifEmpty { Build.VERSION.SDK_INT.toString() }
        return "Android $release".take(64)
    }
}

interface UserProfileRepository {
    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit>
    fun observePublicProfile(uid: String): Flow<PublicUserDirectory?>
    fun observePrivateProfile(uid: String): Flow<PrivateUserProfile?>
    suspend fun updateProfileAndPrivacy(
        uid: String,
        displayName: String,
        username: String,
        showOnlineStatus: Boolean,
        showLastSeen: Boolean,
        allowFriendRequests: Boolean,
        bio: String? = null,
        photoUrl: String? = null,
        coverPhotoUrl: String? = null,
        streakDays: Long? = null,
        xpPoints: Long? = null
    ): Result<Unit>
    suspend fun syncStudyPreferences(
        uid: String,
        dailyGoalMinutes: Int,
        activeFocusCategoryId: String?
    ): Result<Unit>
    suspend fun searchUsers(query: String, excludeUid: String): Result<List<PublicUserDirectory>>
    suspend fun getPublicProfilesByIds(uids: List<String>): Result<Map<String, PublicUserDirectory>>
    fun observePublicProfilesByIds(uids: List<String>): Flow<Map<String, PublicUserDirectory>>
    suspend fun updatePresence(uid: String, isOnline: Boolean): Result<Unit>
    suspend fun acknowledgeDeliverySync(uid: String): Result<Unit>
    suspend fun syncFcmToken(uid: String, explicitToken: String? = null): Result<Unit>
    suspend fun updateDateOfBirth(uid: String, dateOfBirth: String): Result<Unit> = Result.success(Unit)
    suspend fun getDateOfBirth(uid: String): Result<String?> = Result.success(null)
    suspend fun updateUserSettingsPreferences(uid: String, preferences: Map<String, Any>): Result<Unit> = Result.success(Unit)
    suspend fun getUserSettingsPreferences(uid: String): Result<Map<String, Any>> = Result.success(emptyMap())
    suspend fun recordCurrentDeviceSession(context: Context, uid: String): Result<Unit> = Result.success(Unit)
    fun observeDeviceSessions(context: Context, uid: String): Flow<List<DeviceSessionItem>> = flowOf(emptyList())
    suspend fun revokeDeviceSession(uid: String, deviceId: String): Result<Unit> = Result.success(Unit)
}

class FirestoreUserProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : UserProfileRepository {

    init {
        ensureFirestoreOfflinePersistence(db)
    }

    constructor(context: Context, auth: FirebaseAuth) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = auth
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    override suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val directoryRef = db.collection("user_directory").document(uid)
        val privateRef = db.collection("users").document(uid).collection("private").document("profile")

        return try {
            val existingDir = directoryRef.get().await()
            val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "Learner")
                .trim()
                .take(60)
                .ifEmpty { "Learner" }

            if (!existingDir.exists()) {
                val baseHandle = (user.email?.substringBefore("@") ?: displayName)
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .take(18)
                    .ifEmpty { "learner" }
                val suffix = uid.take(6).lowercase()
                val username = "${baseHandle}_$suffix".take(30)

                val dirPayload = buildMap<String, Any> {
                    put("uid", uid)
                    put("username", username)
                    put("usernameLower", username.lowercase())
                    put("displayName", displayName)
                    user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let {
                        put("photoUrl", it.take(500))
                    }
                    put("bio", "")
                    put("streakDays", 0L)
                    put("xpPoints", 50L)
                    put("showOnlineStatus", true)
                    put("showLastSeen", true)
                    put("isOnline", true)
                    put("lastSeenAt", FieldValue.serverTimestamp())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                directoryRef.set(dirPayload).await()
            } else {
                val showOnline = existingDir.getBoolean("showOnlineStatus") ?: true
                val updatePayload = buildMap<String, Any> {
                    put("isOnline", showOnline)
                    put("lastSeenAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                directoryRef.update(updatePayload).await()
            }

            val existingPrivate = privateRef.get().await()
            if (!existingPrivate.exists()) {
                val privatePayload = mapOf(
                    "uid" to uid,
                    "email" to (user.email ?: "").take(254),
                    "emailVerified" to user.isEmailVerified,
                    "allowFriendRequests" to true,
                    "showOnlineStatus" to true,
                    "showLastSeen" to true,
                    "dailyGoalMinutes" to 45L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                privateRef.set(privatePayload).await()
            } else if (existingPrivate.getBoolean("emailVerified") != user.isEmailVerified) {
                privateRef.update(
                    mapOf(
                        "emailVerified" to user.isEmailVerified,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            runCatching { syncFcmToken(uid) }
            runCatching { recordCurrentDeviceSession(db.app.applicationContext, uid) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, directoryRef.path)
            Result.failure(e)
        }
    }

    override fun observePublicProfile(uid: String): Flow<PublicUserDirectory?> {
        val docRef = db.collection("user_directory").document(uid)
        return docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        PublicUserDirectory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, docRef.path)
                }
                throw error
            }
    }

    override fun observePrivateProfile(uid: String): Flow<PrivateUserProfile?> {
        val docRef = db.collection("users").document(uid).collection("private").document("profile")
        return docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        PrivateUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, docRef.path)
                }
                throw error
            }
    }

    override suspend fun updateProfileAndPrivacy(
        uid: String,
        displayName: String,
        username: String,
        showOnlineStatus: Boolean,
        showLastSeen: Boolean,
        allowFriendRequests: Boolean,
        bio: String?,
        photoUrl: String?,
        coverPhotoUrl: String?,
        streakDays: Long?,
        xpPoints: Long?
    ): Result<Unit> {
        val cleanName = displayName.trim().take(60)
        val cleanUsername = username.trim().replace(Regex("[^a-zA-Z0-9_]"), "").take(30)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        }
        if (cleanUsername.length < 3) {
            return Result.failure(IllegalArgumentException("Username must be at least 3 alphanumeric/underscore characters."))
        }

        val callerUid = requireUserId()
        if (callerUid != uid) {
            return Result.failure(IllegalStateException("Cannot modify another user's profile."))
        }

        val dirRef = db.collection("user_directory").document(uid)
        val privRef = db.collection("users").document(uid).collection("private").document("profile")

        return try {
            val batch = db.batch()
            val dirUpdates = buildMap<String, Any> {
                put("displayName", cleanName)
                put("username", cleanUsername)
                put("usernameLower", cleanUsername.lowercase())
                put("showOnlineStatus", showOnlineStatus)
                put("showLastSeen", showLastSeen)
                put("isOnline", showOnlineStatus)
                if (bio != null) {
                    put("bio", bio.trim().take(150))
                }
                val cleanPhoto = photoUrl?.trim()?.take(500)
                if (!cleanPhoto.isNullOrBlank()) {
                    put("photoUrl", cleanPhoto)
                }
                val cleanCover = coverPhotoUrl?.trim()?.take(500)
                if (!cleanCover.isNullOrBlank()) {
                    put("coverPhotoUrl", cleanCover)
                }
                if (streakDays != null) {
                    put("streakDays", streakDays.coerceIn(0L, 10_000L))
                }
                if (xpPoints != null) {
                    put("xpPoints", xpPoints.coerceIn(0L, 1_000_000L))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(dirRef, dirUpdates)
            batch.update(
                privRef,
                mapOf(
                    "showOnlineStatus" to showOnlineStatus,
                    "showLastSeen" to showLastSeen,
                    "allowFriendRequests" to allowFriendRequests,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, privRef.path)
            Result.failure(e)
        }
    }

    override suspend fun syncStudyPreferences(
        uid: String,
        dailyGoalMinutes: Int,
        activeFocusCategoryId: String?
    ): Result<Unit> {
        val callerUid = requireUserId()
        if (callerUid != uid) return Result.failure(IllegalStateException("Unauthorized user."))
        val privRef = db.collection("users").document(uid).collection("private").document("profile")
        return try {
            val updates = buildMap<String, Any> {
                put("dailyGoalMinutes", dailyGoalMinutes.coerceIn(15, 360).toLong())
                if (!activeFocusCategoryId.isNullOrBlank()) {
                    put("activeFocusCategoryId", activeFocusCategoryId.take(64))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            privRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, privRef.path)
            Result.failure(e)
        }
    }

    override suspend fun searchUsers(
        query: String,
        excludeUid: String
    ): Result<List<PublicUserDirectory>> {
        requireUserId()
        val path = "user_directory"
        return try {
            val normalized = query.trim().lowercase()
            val snapshot = db.collection(path)
                .limit(50)
                .get()
                .await()
            val users = snapshot.documents.mapNotNull { doc ->
                doc.toObject(
                    PublicUserDirectory::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }.filter { user ->
                user.uid != excludeUid && (
                    normalized.isEmpty() ||
                        user.usernameLower.contains(normalized) ||
                        user.displayName.lowercase().contains(normalized)
                    )
            }
            Result.success(users)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    override suspend fun getPublicProfilesByIds(
        uids: List<String>
    ): Result<Map<String, PublicUserDirectory>> {
        requireUserId()
        if (uids.isEmpty()) return Result.success(emptyMap())
        val distinct = uids.distinct()
        return try {
            val map = mutableMapOf<String, PublicUserDirectory>()
            for (uid in distinct) {
                val docRef = db.collection("user_directory").document(uid)
                val snap = docRef.get().await()
                if (snap.exists()) {
                    snap.toObject(
                        PublicUserDirectory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.let { profile ->
                        map[uid] = profile
                    }
                }
            }
            Result.success(map)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "user_directory")
            Result.failure(e)
        }
    }

    override fun observePublicProfilesByIds(
        uids: List<String>
    ): Flow<Map<String, PublicUserDirectory>> {
        val distinct = uids.filter { it.isNotBlank() }.distinct()
        if (distinct.isEmpty()) return flowOf(emptyMap())
        val chunks = distinct.chunked(10)
        val chunkFlows = chunks.map { chunk ->
            db.collection("user_directory")
                .whereIn(FieldPath.documentId(), chunk)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            PublicUserDirectory::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.let { profile -> doc.id to profile }
                    }.toMap()
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyMap())
                }
        }
        return if (chunkFlows.size == 1) {
            chunkFlows.first()
        } else {
            combine(chunkFlows) { maps ->
                buildMap {
                    maps.forEach { putAll(it) }
                }
            }
        }
    }

    override suspend fun updatePresence(uid: String, isOnline: Boolean): Result<Unit> {
        val callerUid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (callerUid != uid) return Result.success(Unit)
        val docRef = db.collection("user_directory").document(uid)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val showOnline = snap.getBoolean("showOnlineStatus") ?: true
            val showLastSeen = snap.getBoolean("showLastSeen") ?: true
            val updates = buildMap<String, Any> {
                put("isOnline", isOnline && showOnline)
                if (showLastSeen) {
                    put("lastSeenAt", FieldValue.serverTimestamp())
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            if (isOnline) {
                runCatching { recordCurrentDeviceSession(db.app.applicationContext, uid) }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun acknowledgeDeliverySync(uid: String): Result<Unit> {
        val callerUid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (callerUid != uid) return Result.success(Unit)
        val docRef = db.collection("user_directory").document(uid)
        return try {
            docRef.update(mapOf("updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun syncFcmToken(uid: String, explicitToken: String?): Result<Unit> {
        val callerUid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (callerUid != uid || uid.isBlank()) return Result.success(Unit)
        val token = explicitToken?.trim()?.take(512)?.takeIf { it.isNotBlank() }
            ?: withTimeoutOrNull(4_000L) {
                runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()
            }?.trim()?.take(512)?.takeIf { it.isNotBlank() }
            ?: return Result.success(Unit)

        val userDocRef = db.collection("users").document(uid)
        return try {
            userDocRef.set(
                mapOf(
                    "fcmToken" to token,
                    "fcmTokenUpdatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocRef.path)
            Result.failure(e)
        }
    }

    override suspend fun updateDateOfBirth(uid: String, dateOfBirth: String): Result<Unit> {
        val callerUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in to update Date of Birth."))
        if (callerUid != uid) {
            return Result.failure(IllegalStateException("Cannot modify another user's Date of Birth."))
        }
        val cleanDob = dateOfBirth.trim().take(32)
        val privRef = db.collection("users").document(uid).collection("private").document("profile")
        return try {
            privRef.set(
                mapOf(
                    "dateOfBirth" to cleanDob,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, privRef.path)
            Result.failure(e)
        }
    }

    override suspend fun getDateOfBirth(uid: String): Result<String?> {
        val callerUid = auth.currentUser?.uid ?: return Result.success(null)
        if (callerUid != uid) return Result.success(null)
        val privRef = db.collection("users").document(uid).collection("private").document("profile")
        return try {
            val snap = privRef.get().await()
            Result.success(snap.getString("dateOfBirth")?.trim()?.takeIf { it.isNotBlank() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateUserSettingsPreferences(
        uid: String,
        preferences: Map<String, Any>
    ): Result<Unit> {
        val callerUid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (callerUid != uid || preferences.isEmpty()) return Result.success(Unit)
        val privRef = db.collection("users").document(uid).collection("private").document("profile")
        return try {
            val sanitized = preferences.entries.associate { (k, v) ->
                k.take(64) to v
            }
            privRef.set(
                mapOf(
                    "settingsPreferences" to sanitized,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, privRef.path)
            Result.failure(e)
        }
    }

    override suspend fun getUserSettingsPreferences(uid: String): Result<Map<String, Any>> {
        val callerUid = auth.currentUser?.uid ?: return Result.success(emptyMap())
        if (callerUid != uid) return Result.success(emptyMap())
        val privRef = db.collection("users").document(uid).collection("private").document("profile")
        return try {
            val snap = privRef.get().await()
            @Suppress("UNCHECKED_CAST")
            val rawMap = snap.get("settingsPreferences") as? Map<String, Any> ?: emptyMap()
            Result.success(rawMap)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun recordCurrentDeviceSession(context: Context, uid: String): Result<Unit> {
        val callerUid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (callerUid != uid || uid.isBlank()) return Result.success(Unit)
        val deviceId = DeviceSessionIdProvider.getOrCreateDeviceId(context)
        val deviceModel = DeviceSessionIdProvider.currentDeviceModel()
        val osVersion = DeviceSessionIdProvider.currentOsVersion()
        val sessionRef = db.collection("users")
            .document(uid)
            .collection("sessions")
            .document(deviceId)

        return try {
            val existingSnap = runCatching {
                withTimeoutOrNull(3_000L) { sessionRef.get(Source.SERVER).await() }
            }.getOrNull() ?: sessionRef.get().await()

            val updatePayload = mapOf(
                "deviceModel" to deviceModel,
                "osVersion" to osVersion,
                "isCurrentDevice" to true,
                "lastActive" to FieldValue.serverTimestamp()
            )
            if (existingSnap.exists()) {
                sessionRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "deviceId" to deviceId,
                    "uid" to uid,
                    "deviceModel" to deviceModel,
                    "osVersion" to osVersion,
                    "isCurrentDevice" to true,
                    "lastActive" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                try {
                    sessionRef.set(createPayload).await()
                } catch (fsErr: FirebaseFirestoreException) {
                    if (fsErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        sessionRef.update(updatePayload).await()
                    } else {
                        throw fsErr
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, sessionRef.path)
            Result.failure(e)
        }
    }

    override fun observeDeviceSessions(context: Context, uid: String): Flow<List<DeviceSessionItem>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val localDeviceId = DeviceSessionIdProvider.getOrCreateDeviceId(context)
        val sessionsRef = db.collection("users").document(uid).collection("sessions")
        return sessionsRef.snapshots()
            .map { snapshot ->
                snapshot.documents.map { doc ->
                    val lastActiveAtMs = doc.getTimestamp(
                        "lastActive",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()?.time ?: 0L
                    val createdAtMs = doc.getTimestamp(
                        "createdAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()?.time ?: 0L
                    DeviceSessionItem(
                        deviceId = doc.getString("deviceId")?.takeIf { it.isNotBlank() } ?: doc.id,
                        uid = doc.getString("uid")?.takeIf { it.isNotBlank() } ?: uid,
                        deviceModel = doc.getString("deviceModel")?.takeIf { it.isNotBlank() } ?: "Android Device",
                        osVersion = doc.getString("osVersion")?.takeIf { it.isNotBlank() } ?: "Android",
                        isCurrentDevice = doc.id == localDeviceId,
                        lastActiveAtMs = lastActiveAtMs,
                        createdAtMs = createdAtMs
                    )
                }.sortedWith(
                    compareByDescending<DeviceSessionItem> { it.isCurrentDevice }
                        .thenByDescending { it.lastActiveAtMs }
                        .thenBy { it.deviceModel.lowercase(Locale.ROOT) }
                )
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, sessionsRef.path)
                }
                throw error
            }
    }

    override suspend fun revokeDeviceSession(uid: String, deviceId: String): Result<Unit> {
        val callerUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in before managing devices."))
        if (callerUid != uid) {
            return Result.failure(IllegalStateException("Cannot revoke another user's device session."))
        }
        val cleanDeviceId = deviceId.trim()
        if (cleanDeviceId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid device ID."))
        }
        val sessionRef = db.collection("users")
            .document(uid)
            .collection("sessions")
            .document(cleanDeviceId)
        return try {
            sessionRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, sessionRef.path)
            Result.failure(e)
        }
    }
}

fun isUserActuallyOnline(isOnline: Boolean, lastActiveAtMs: Long?, nowMs: Long = System.currentTimeMillis()): Boolean {
    if (!isOnline || lastActiveAtMs == null) return false
    return (nowMs - lastActiveAtMs) < 60_000L
}

fun isUserActuallyOnline(profile: PublicUserDirectory?, nowMs: Long = System.currentTimeMillis()): Boolean {
    if (profile == null || !profile.showOnlineStatus || !profile.isOnline) return false
    val lastActive = profile.lastSeenAt?.toDate()?.time ?: return false
    return (nowMs - lastActive) < 60_000L
}

