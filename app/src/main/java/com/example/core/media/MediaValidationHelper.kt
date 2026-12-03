package com.example.core.media

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class ChatMediaKind(
    val label: String,
    val maxBytes: Long,
    val firestoreType: String
) {
    IMAGE("Photo", 100L * 1024L * 1024L, "image"),
    VIDEO("Video", 100L * 1024L * 1024L, "video"),
    DOCUMENT("Document", 100L * 1024L * 1024L, "document"),
    VOICE_NOTE("Voice Note", 100L * 1024L * 1024L, "voice_note")
}

data class ValidatedMediaAttachment(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val kind: ChatMediaKind
) {
    val formattedSize: String
        get() = when {
            sizeBytes <= 0L -> "Size unknown"
            sizeBytes < 1024L -> "$sizeBytes B"
            sizeBytes < 1024L * 1024L -> "${sizeBytes / 1024L} KB"
            else -> String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0))
        }
}

sealed interface MediaValidationResult {
    data class Valid(val attachment: ValidatedMediaAttachment) : MediaValidationResult
    data class Invalid(val reason: String) : MediaValidationResult
}

object MediaValidationHelper {

    private val allowedImageMimes = setOf(
        "image/jpeg", "image/jpg", "image/png", "image/webp", "image/heic", "image/heif"
    )
    private val allowedVideoMimes = setOf(
        "video/mp4", "video/webm", "video/quicktime", "video/3gpp"
    )
    private val allowedDocumentMimes = setOf(
        "application/pdf",
        "text/plain",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    )
    private val allowedAudioMimes = setOf(
        "audio/mp4", "audio/aac", "audio/mpeg", "audio/ogg", "audio/3gpp"
    )

    fun validateUri(
        context: Context,
        uri: Uri,
        expectedKind: ChatMediaKind
    ): MediaValidationResult {
        val resolver = context.contentResolver
        val detectedMime = resolver.getType(uri)?.lowercase().orEmpty()
        var name = "attachment"
        var size = -1L

        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) {
                    name = cursor.getString(nameIndex) ?: name
                }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex)
                }
            }
        }

        if (size <= 0L && uri.scheme == "file") {
            val file = uri.path?.let { File(it) }
            if (file != null && file.exists()) {
                size = file.length()
                name = file.name
            }
        }

        val effectiveMime = when {
            detectedMime.isNotBlank() -> detectedMime
            expectedKind == ChatMediaKind.IMAGE && name.endsWith(".jpg", true) -> "image/jpeg"
            expectedKind == ChatMediaKind.IMAGE && name.endsWith(".png", true) -> "image/png"
            expectedKind == ChatMediaKind.DOCUMENT && name.endsWith(".pdf", true) -> "application/pdf"
            expectedKind == ChatMediaKind.VOICE_NOTE && name.endsWith(".m4a", true) -> "audio/mp4"
            expectedKind == ChatMediaKind.VIDEO && name.endsWith(".mp4", true) -> "video/mp4"
            else -> ""
        }

        val mimeMatches = when (expectedKind) {
            ChatMediaKind.IMAGE -> effectiveMime in allowedImageMimes || effectiveMime.startsWith("image/")
            ChatMediaKind.VIDEO -> effectiveMime in allowedVideoMimes || effectiveMime.startsWith("video/")
            ChatMediaKind.DOCUMENT -> effectiveMime in allowedDocumentMimes
            ChatMediaKind.VOICE_NOTE -> effectiveMime in allowedAudioMimes || effectiveMime.startsWith("audio/")
        }

        if (!mimeMatches) {
            return MediaValidationResult.Invalid(
                "Unsupported ${expectedKind.label.lowercase()} type (${effectiveMime.ifBlank { "unknown" }})."
            )
        }

        if (size > expectedKind.maxBytes) {
            val maxMb = expectedKind.maxBytes / (1024L * 1024L)
            return MediaValidationResult.Invalid(
                "${expectedKind.label} exceeds the ${maxMb} MB security rule limit."
            )
        }

        return MediaValidationResult.Valid(
            ValidatedMediaAttachment(
                uri = uri,
                displayName = name,
                mimeType = effectiveMime,
                sizeBytes = size.coerceAtLeast(0L),
                kind = expectedKind
            )
        )
    }
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(): Result<File> {
        return runCatching {
            stopRecordingQuietly()
            val dir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "voice_note_${System.currentTimeMillis()}.m4a")
            val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            instance.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = instance
            outputFile = file
            startTimeMs = System.currentTimeMillis()
            file
        }
    }

    fun stopAndBuildFile(): Result<Pair<File, Long>> {
        return runCatching {
            val file = checkNotNull(outputFile) { "No active voice recording." }
            val durationMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
            recorder?.apply {
                stop()
                release()
            }
            recorder = null
            outputFile = null
            file to durationMs
        }
    }

    fun stopRecordingQuietly() {
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
    }
}

object CloudinaryConfig {
    private val placeholderValues = setOf(
        "CLOUDINARY_CLOUD_NAME_PLACEHOLDER",
        "CLOUDINARY_UPLOAD_PRESET_PLACEHOLDER",
        "YOUR_CLOUD_NAME",
        "YOUR_UPLOAD_PRESET"
    )

    val cloudName: String
        get() = BuildConfig.CLOUDINARY_CLOUD_NAME.trim()

    val uploadPreset: String
        get() = BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim()

    fun isConfigured(): Boolean =
        cloudName.isNotBlank() &&
            uploadPreset.isNotBlank() &&
            cloudName !in placeholderValues &&
            uploadPreset !in placeholderValues
}

sealed interface MediaUploadResult {
    data class Success(
        val secureUrl: String,
        val bytes: Long,
        val displayName: String
    ) : MediaUploadResult

    data class NotConfigured(val message: String) : MediaUploadResult
    data class Failure(val message: String) : MediaUploadResult
}

object CloudinaryMediaUploader {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun uploadAttachment(
        context: Context,
        attachment: ValidatedMediaAttachment,
        folder: String = "studyverse_chat"
    ): MediaUploadResult = uploadUri(
        context = context,
        uri = attachment.uri,
        displayName = attachment.displayName,
        mimeType = attachment.mimeType,
        maxBytes = attachment.kind.maxBytes,
        folder = folder
    )

    suspend fun uploadUri(
        context: Context,
        uri: Uri,
        displayName: String,
        mimeType: String,
        maxBytes: Long,
        folder: String = "studyverse_media"
    ): MediaUploadResult = withContext(Dispatchers.IO) {
        if (!CloudinaryConfig.isConfigured()) {
            return@withContext MediaUploadResult.NotConfigured(
                "Cloudinary unsigned upload keys are not set. Add CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET in Secrets panel (free tier, no Blaze billing)."
            )
        }

        val cloudName = CloudinaryConfig.cloudName
        val uploadPreset = CloudinaryConfig.uploadPreset
        val sanitizedName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "upload_${System.currentTimeMillis()}" }
        val tempFile = File(context.cacheDir, "cloudinary_${System.currentTimeMillis()}_$sanitizedName")

        try {
            val bytesCopied = copyUriToTempFile(context, uri, tempFile, maxBytes)
            if (bytesCopied <= 0L) {
                return@withContext MediaUploadResult.Failure("Selected file could not be read or is empty.")
            }

            val resolvedMime = mimeType.ifBlank { "application/octet-stream" }
            val mediaType = resolvedMime.toMediaTypeOrNull()
            val fileBody = tempFile.asRequestBody(mediaType)

            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", uploadPreset)
                .addFormDataPart("folder", folder)
                .addFormDataPart("file", sanitizedName, fileBody)
                .build()

            val request = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/$cloudName/auto/upload")
                .post(multipart)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiErr = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty()
                    return@withContext MediaUploadResult.Failure(
                        apiErr.ifBlank { "Cloudinary upload failed (HTTP ${response.code})." }
                    )
                }

                val json = JSONObject(rawBody)
                val secureUrl = json.optString("secure_url").trim()
                if (!secureUrl.startsWith("https://")) {
                    return@withContext MediaUploadResult.Failure("Cloudinary did not return a valid HTTPS URL.")
                }
                val uploadedBytes = json.optLong("bytes", bytesCopied)
                MediaUploadResult.Success(
                    secureUrl = secureUrl,
                    bytes = uploadedBytes,
                    displayName = sanitizedName
                )
            }
        } catch (e: IllegalArgumentException) {
            MediaUploadResult.Failure(e.message ?: "File exceeds maximum allowed size.")
        } catch (e: Exception) {
            MediaUploadResult.Failure(e.localizedMessage ?: "Network error during Cloudinary upload.")
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun copyUriToTempFile(
        context: Context,
        uri: Uri,
        dest: File,
        maxBytes: Long
    ): Long {
        val inputStream = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            File(uri.path!!).inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
        } ?: return 0L

        var total = 0L
        inputStream.use { input ->
            dest.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        throw IllegalArgumentException(
                            "File exceeds ${maxBytes / (1024L * 1024L)} MB upload limit."
                        )
                    }
                    output.write(buffer, 0, read)
                }
            }
        }
        return total
    }
}

sealed interface ChildSafetyCheckResult {
    data object Safe : ChildSafetyCheckResult
    data class Flagged(
        val reason: String,
        val evidenceSummary: String
    ) : ChildSafetyCheckResult
}

object ChildSafetyGuard {
    private val exactViolationRegexes = listOf(
        Regex("\\bc\\s*[.\\-_\\s]*s\\s*[.\\-_\\s]*a\\s*[.\\-_\\s]*m\\b", RegexOption.IGNORE_CASE),
        Regex("\\bc\\s*[.\\-_\\s]*p\\b.*\\b(video|vid|img|pic|pics|link|mega|folder|trade|share|porn|nude|sex)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(child|minor|underage|kid|kids|preteen|pre-teen|loli|lolicon|shota|shotacon|jailbait|pedo|paedo|pedophile|paedophile|pedophilia|paedophilia)\\b.{0,28}\\b(porn|pornography|nude|nudes|naked|sex|sexual|explicit|exploitation|abuse|erotic|nsfw|xxx|rape|molest|traffick)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(porn|pornography|nude|nudes|naked|sex|sexual|explicit|exploitation|abuse|erotic|nsfw|xxx|rape|molest)\\b.{0,28}\\b(child|minor|underage|preteen|pre-teen|loli|shota)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(csam|csae|childporn|kiddieporn|pedofile|paedofile|pedoporn|underageporn|preteenporn|lolicp|shotacp|pthc)\\b", RegexOption.IGNORE_CASE)
    )

    fun inspectText(rawText: String?, surfaceLabel: String = "message"): ChildSafetyCheckResult {
        val text = rawText?.trim().orEmpty()
        if (text.isBlank()) return ChildSafetyCheckResult.Safe
        val normalized = text
            .replace('0', 'o')
            .replace('1', 'i')
            .replace('3', 'e')
            .replace('4', 'a')
            .replace('5', 's')
            .replace('@', 'a')
            .replace('$', 's')
        for (regex in exactViolationRegexes) {
            if (regex.containsMatchIn(text) || regex.containsMatchIn(normalized)) {
                val redactedPreview = text.take(100)
                return ChildSafetyCheckResult.Flagged(
                    reason = "Blocked by StudyVerse Child Safety Policy. Incident logged for manual admin review.",
                    evidenceSummary = "Blocked $surfaceLabel content matching zero-tolerance child safety filter (excerpt: \"${redactedPreview}\")"
                )
            }
        }
        return ChildSafetyCheckResult.Safe
    }

    fun inspectUriAndMetadata(
        context: Context,
        uri: Uri?,
        displayName: String? = null,
        caption: String? = null,
        surfaceLabel: String = "media upload"
    ): ChildSafetyCheckResult {
        val captionCheck = inspectText(caption, "$surfaceLabel caption")
        if (captionCheck is ChildSafetyCheckResult.Flagged) return captionCheck

        var resolvedName = displayName?.trim().orEmpty()
        if (uri != null && resolvedName.isBlank()) {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) resolvedName = cursor.getString(idx).orEmpty()
                    }
                }
            }
            if (resolvedName.isBlank()) {
                resolvedName = uri.lastPathSegment.orEmpty()
            }
        }
        val combinedMeta = listOfNotNull(
            resolvedName.takeIf { it.isNotBlank() },
            uri?.lastPathSegment?.takeIf { it.isNotBlank() && it != resolvedName }
        ).joinToString(" ")
        val metaCheck = inspectText(combinedMeta, "$surfaceLabel metadata")
        if (metaCheck is ChildSafetyCheckResult.Flagged) {
            return ChildSafetyCheckResult.Flagged(
                reason = metaCheck.reason,
                evidenceSummary = "Blocked $surfaceLabel before storage/upload (filename/metadata flagged; media rejected & discarded locally)"
            )
        }
        return ChildSafetyCheckResult.Safe
    }
}

object SafetyAlertLogger {
    suspend fun logSafetyAlert(
        context: Context,
        evidenceSummary: String,
        chatOrContextId: String,
        incidentType: String = "CSAM_SAFETY_FLAG"
    ): Result<String> {
        val appCtx = context.applicationContext
        val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
        return logSafetyAlertWithDb(
            db = db,
            evidenceSummary = evidenceSummary,
            chatOrContextId = chatOrContextId,
            incidentType = incidentType
        )
    }

    suspend fun logSafetyAlertWithDb(
        db: FirebaseFirestore,
        evidenceSummary: String,
        chatOrContextId: String,
        incidentType: String = "CSAM_SAFETY_FLAG"
    ): Result<String> {
        val currentUser = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("No signed-in user for safety alert."))
        val uid = currentUser.uid

        return runCatching {
            val dirSnap = runCatching {
                db.collection("user_directory").document(uid).get().await()
            }.getOrNull()
            val resolvedName = dirSnap?.getString("displayName")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: currentUser.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: "StudyVerse User"
            val resolvedEmail = currentUser.email?.trim().orEmpty()
            val alertId = "sa_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val payload = mapOf(
                "offenderUid" to uid,
                "offenderName" to resolvedName.take(80),
                "offenderEmail" to resolvedEmail.take(120),
                "incidentType" to incidentType.take(60),
                "evidenceSummary" to evidenceSummary.trim().take(500),
                "chatOrContextId" to chatOrContextId.trim().take(160),
                "timestamp" to FieldValue.serverTimestamp(),
                "status" to "PENDING_ADMIN_REVIEW"
            )
            db.collection("safety_alerts").document(alertId).set(payload).await()
            alertId
        }
    }
}

