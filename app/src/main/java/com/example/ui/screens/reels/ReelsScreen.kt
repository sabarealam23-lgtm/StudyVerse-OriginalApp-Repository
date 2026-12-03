package com.example.ui.screens.reels

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.StudyVerseScreenshotEventBus
import com.example.core.media.ChatMediaKind
import com.example.core.media.ChildSafetyCheckResult
import com.example.core.media.ChildSafetyGuard
import com.example.core.media.CloudinaryMediaUploader
import com.example.core.media.MediaUploadResult
import com.example.core.media.MediaValidationHelper
import com.example.core.media.MediaValidationResult
import com.example.core.media.SafetyAlertLogger
import com.example.core.media.ValidatedMediaAttachment
import com.example.core.model.ChannelCategory
import com.example.core.model.ChannelPostDoc
import com.example.core.model.ChannelPostType
import com.example.core.model.PublicUserDirectory
import com.example.core.model.StatusPrivacyMode
import com.example.core.model.StatusType
import com.example.core.model.StudyChannelDoc
import com.example.core.model.UserStatusDoc
import com.example.data.repository.MAX_STATUS_VIDEO_UPLOAD_BYTES
import com.example.data.repository.PendingReelsRepository
import com.example.data.repository.ReelsRepository
import com.example.data.repository.StatusViewerRecord
import com.example.data.repository.StoryLikesState
import com.example.data.repository.copyPickedUriToAppCacheFile
import com.example.data.repository.observeStoryLikesInFirestore
import com.example.data.repository.prepareCompressedImageTempFile
import com.example.data.repository.prepareStreamedMediaTempFile
import com.example.data.repository.toggleStoryLikeInFirestore
import com.example.notifications.StoryDeepLinkBus
import com.example.ui.components.EmptyModuleStateCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.StudyVerseTheme
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.sin

private data class StatusPalette(
    val hex: String,
    val label: String,
    val colors: List<Color>
)

private val STATUS_PALETTES = listOf(
    StatusPalette("#4C1D95", "Royal Violet", listOf(Color(0xFF311068), Color(0xFF6D28D9), Color(0xFF9333EA))),
    StatusPalette("#0F766E", "Emerald Teal", listOf(Color(0xFF064E3B), Color(0xFF0F766E), Color(0xFF14B8A6))),
    StatusPalette("#BE185D", "Sunset Rose", listOf(Color(0xFF881337), Color(0xFFBE185D), Color(0xFFF43F5E))),
    StatusPalette("#1D4ED8", "Deep Ocean", listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF2563EB))),
    StatusPalette("#B45309", "Golden Dusk", listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFFF59E0B))),
    StatusPalette("#1E293B", "Midnight Ink", listOf(Color(0xFF090D16), Color(0xFF1E293B), Color(0xFF334155)))
)

private val CHANNEL_EMOJIS = listOf("📚", "✍️", "💖", "🎬", "🌙", "🎯", "🔥", "🚀", "💬", "🎓")

private enum class StatusFilterPreset(
    val wireValue: String,
    val label: String,
    val videoGradeColor: Color,
    val swatchColor: Color
) {
    ORIGINAL("Original", "Original", Color.Transparent, Color(0xFF475569)),
    WARM_GLOW("Warm Glow", "Warm Glow", Color(0x28FF8F00), Color(0xFFF59E0B)),
    COOL_BREEZE("Cool Breeze", "Cool Breeze", Color(0x280284C7), Color(0xFF38BDF8)),
    BW_NOIR("B&W Noir", "B&W Noir", Color(0x42111827), Color(0xFF334155)),
    VIVID_POP("Vivid Pop", "Vivid Pop", Color(0x1EE11D48), Color(0xFFEC4899)),
    SUNSET_VINTAGE("Sunset Vintage", "Sunset", Color(0x2AD946EF), Color(0xFFA855F7));

    fun toColorFilter(): ColorFilter? = when (this) {
        ORIGINAL -> null
        WARM_GLOW -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.16f, 0f, 0f, 0f, 14f,
                    0f, 1.05f, 0f, 0f, 6f,
                    0f, 0f, 0.88f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        COOL_BREEZE -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.90f, 0f, 0f, 0f, -6f,
                    0f, 1.04f, 0f, 0f, 6f,
                    0f, 0f, 1.18f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        BW_NOIR -> ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0f)
                timesAssign(
                    ColorMatrix(
                        floatArrayOf(
                            1.18f, 0f, 0f, 0f, -14f,
                            0f, 1.18f, 0f, 0f, -14f,
                            0f, 0f, 1.18f, 0f, -14f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        )
        VIVID_POP -> ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(1.48f)
                timesAssign(
                    ColorMatrix(
                        floatArrayOf(
                            1.08f, 0f, 0f, 0f, -6f,
                            0f, 1.08f, 0f, 0f, -6f,
                            0f, 0f, 1.08f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        )
        SUNSET_VINTAGE -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.12f, 0.14f, 0.04f, 0f, 10f,
                    0.06f, 0.96f, 0.06f, 0f, 4f,
                    0.04f, 0.10f, 0.82f, 0f, 12f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    companion object {
        fun fromName(raw: String?): StatusFilterPreset =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: ORIGINAL
    }
}

private enum class StatusFontStyle(
    val wireValue: String,
    val label: String,
    val fontFamily: FontFamily,
    val fontWeight: FontWeight,
    val fontStyle: FontStyle
) {
    MODERN("modern", "Modern", FontFamily.SansSerif, FontWeight.Bold, FontStyle.Normal),
    SERIF("serif", "Classic", FontFamily.Serif, FontWeight.SemiBold, FontStyle.Italic),
    EXPRESSIVE("expressive", "Bold Italic", FontFamily.SansSerif, FontWeight.ExtraBold, FontStyle.Italic),
    TYPEWRITER("mono", "Mono", FontFamily.Monospace, FontWeight.Medium, FontStyle.Normal);

    fun next(): StatusFontStyle {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }

    companion object {
        fun fromName(raw: String?): StatusFontStyle {
            val clean = raw?.substringBefore('|')?.trim()
            return entries.firstOrNull {
                it.wireValue.equals(clean, ignoreCase = true) || it.name.equals(clean, ignoreCase = true)
            } ?: SERIF
        }
    }
}

private val STATUS_SONG_DURATIONS = listOf(15, 30, 45, 60)

private fun encodeStatusFontAndDuration(
    fontStyle: String?,
    durationSeconds: Int?,
    clipStartMs: Int = 0
): String? {
    val baseFont = fontStyle?.substringBefore('|')?.trim()?.takeIf { it.isNotBlank() }
    val validDuration = durationSeconds?.takeIf { it in 5..120 }
    val validStartMs = clipStartMs.takeIf { it > 0 }
    val parts = buildList {
        if (baseFont != null) add(baseFont)
        if (validDuration != null) add("dur=$validDuration")
        if (validStartMs != null) add("st=$validStartMs")
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString("|")?.take(32)
}

private fun parseStatusDurationSeconds(rawFontStyle: String?): Int? {
    val raw = rawFontStyle?.trim().orEmpty()
    if (raw.isEmpty()) return null
    val match = Regex("(?:^|\\|)dur=(\\d+)").find(raw) ?: return null
    return match.groupValues[1].toIntOrNull()?.takeIf { it in 5..120 }
}

private fun parseStatusClipStartMs(rawFontStyle: String?): Int {
    val raw = rawFontStyle?.trim().orEmpty()
    if (raw.isEmpty()) return 0
    val match = Regex("(?:^|\\|)st=(\\d+)").find(raw) ?: return 0
    return match.groupValues[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
}

private fun formatClipTimeLabel(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

private data class BuiltInStatusTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val chordsHz: List<List<Double>>
) {
    val wireUrl: String get() = "builtin:$id"
}

private val BUILT_IN_STATUS_TRACKS = listOf(
    BuiltInStatusTrack(
        id = "lofi_study_rain",
        title = "Lo-Fi Study Rain",
        subtitle = "StudyVerse Chill • Ambient Loop",
        chordsHz = listOf(
            listOf(220.0, 261.63, 329.63, 392.0),
            listOf(174.61, 220.0, 261.63, 329.63),
            listOf(196.0, 246.94, 293.66, 392.0),
            listOf(164.81, 196.0, 246.94, 329.63)
        )
    ),
    BuiltInStatusTrack(
        id = "calm_piano_focus",
        title = "Calm Piano Focus",
        subtitle = "Soft Keys • Deep Study",
        chordsHz = listOf(
            listOf(261.63, 329.63, 392.0),
            listOf(220.0, 261.63, 329.63),
            listOf(174.61, 220.0, 261.63),
            listOf(196.0, 246.94, 293.66)
        )
    ),
    BuiltInStatusTrack(
        id = "sunset_acoustic",
        title = "Sunset Acoustic",
        subtitle = "Warm Breeze • Relaxing",
        chordsHz = listOf(
            listOf(293.66, 369.99, 440.0),
            listOf(246.94, 293.66, 369.99),
            listOf(196.0, 246.94, 293.66),
            listOf(220.0, 277.18, 329.63)
        )
    ),
    BuiltInStatusTrack(
        id = "midnight_synth",
        title = "Midnight Synth Chill",
        subtitle = "Late Night • Focus Pad",
        chordsHz = listOf(
            listOf(196.0, 233.08, 293.66, 349.23),
            listOf(155.56, 196.0, 233.08, 293.66),
            listOf(174.61, 220.0, 261.63, 349.23),
            listOf(146.83, 174.61, 220.0, 261.63)
        )
    ),
    BuiltInStatusTrack(
        id = "morning_breeze",
        title = "Morning Breeze",
        subtitle = "Fresh Vibes • Acoustic",
        chordsHz = listOf(
            listOf(329.63, 415.30, 493.88),
            listOf(277.18, 329.63, 415.30),
            listOf(220.0, 277.18, 329.63),
            listOf(246.94, 311.13, 369.99)
        )
    ),
    BuiltInStatusTrack(
        id = "peaceful_horizon",
        title = "Peaceful Horizon",
        subtitle = "Dreamy Ambient • Calm",
        chordsHz = listOf(
            listOf(233.08, 293.66, 349.23),
            listOf(196.0, 233.08, 293.66),
            listOf(155.56, 196.0, 233.08),
            listOf(174.61, 220.0, 261.63)
        )
    )
)

private fun builtInTrackForUrl(songUrl: String?): BuiltInStatusTrack? {
    val clean = songUrl?.trim().orEmpty()
    if (!clean.startsWith("builtin:")) return null
    val id = clean.removePrefix("builtin:")
    return BUILT_IN_STATUS_TRACKS.firstOrNull { it.id == id } ?: BUILT_IN_STATUS_TRACKS.first()
}

private class AmbientTrackPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playJob: Job? = null
    @Volatile
    private var muted: Boolean = false
    @Volatile
    private var paused: Boolean = false

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun start(track: BuiltInStatusTrack) {
        stop()
        playJob = scope.launch {
            val sampleRate = 22050
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val audioTrack = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val buffer = ShortArray(1024)
            var sampleCursor = 0L
            val samplesPerChord = (sampleRate * 2.2).toLong()
            val twoPiOverSr = 2.0 * PI / sampleRate.toDouble()

            try {
                audioTrack.play()
                while (isActive) {
                    if (paused || muted) {
                        buffer.fill(0)
                        audioTrack.write(buffer, 0, buffer.size)
                        delay(35L)
                        continue
                    }
                    for (i in buffer.indices) {
                        val chordIdx = ((sampleCursor / samplesPerChord) % track.chordsHz.size).toInt()
                        val posInChord = (sampleCursor % samplesPerChord).toDouble() / samplesPerChord.toDouble()
                        // Smooth fade-in and fade-out envelope per chord for warm pad sound
                        val env = when {
                            posInChord < 0.14 -> posInChord / 0.14
                            posInChord > 0.84 -> (1.0 - posInChord) / 0.16
                            else -> 1.0
                        }.coerceIn(0.0, 1.0)
                        val notes = track.chordsHz[chordIdx]
                        var mix = 0.0
                        for (n in notes.indices) {
                            val freq = notes[n]
                            val phase = twoPiOverSr * freq * sampleCursor.toDouble()
                            mix += sin(phase) * 0.72 + sin(phase * 2.0) * 0.14
                        }
                        val normalized = (mix / notes.size.coerceAtLeast(1)) * env * 0.24
                        buffer[i] = (normalized * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                        sampleCursor++
                    }
                    audioTrack.write(buffer, 0, buffer.size)
                }
            } catch (_: Exception) {
                // Swallow audio focus/device errors gracefully
            } finally {
                runCatching { audioTrack.pause() }
                runCatching { audioTrack.flush() }
                runCatching { audioTrack.release() }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
    }
}

private data class AuthorStatusGroup(
    val authorUid: String,
    val authorName: String,
    val authorPhotoUrl: String?,
    val statuses: List<UserStatusDoc>,
    val hasUnseen: Boolean
)

private fun paletteForHex(hex: String?): List<Color> {
    val match = STATUS_PALETTES.firstOrNull { it.hex.equals(hex?.trim(), ignoreCase = true) }
    if (match != null) return match.colors
    val parsed = runCatching {
        if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex.trim())) else null
    }.getOrNull()
    return if (parsed != null) {
        listOf(parsed.copy(alpha = 0.85f), parsed, Color(0xFF0F172A))
    } else {
        STATUS_PALETTES.first().colors
    }
}

private fun formatRelativeTime(timestampMs: Long?, nowMs: Long): String {
    if (timestampMs == null || timestampMs <= 0L) return "Just now"
    val diffSec = ((nowMs - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86400L}d ago"
    }
}

private fun formatExpiryRemaining(expiresAtMs: Long?, nowMs: Long): String {
    if (expiresAtMs == null) return "24h"
    val remHours = ((expiresAtMs - nowMs) / (60L * 60L * 1000L)).coerceAtLeast(0L)
    return if (remHours >= 1L) "${remHours}h left" else "<1h left"
}

private data class StatusPrivacyPreference(
    val mode: StatusPrivacyMode = StatusPrivacyMode.ALL_FRIENDS,
    val allowedUids: Set<String> = emptySet(),
    val excludedUids: Set<String> = emptySet()
) {
    fun summaryLabel(): String = when (mode) {
        StatusPrivacyMode.ALL_FRIENDS -> "My Friends (All)"
        StatusPrivacyMode.EXCEPT -> if (excludedUids.isEmpty()) {
            "My Friends Except..."
        } else {
            "Friends except ${excludedUids.size}"
        }
        StatusPrivacyMode.ONLY_WITH -> if (allowedUids.isEmpty()) {
            "Only Share With..."
        } else {
            "Only ${allowedUids.size} friend${if (allowedUids.size == 1) "" else "s"}"
        }
    }
}

private const val STATUS_PRIVACY_PREFS_NAME = "studyverse_status_privacy"

private fun loadStatusPrivacyPreference(context: Context, uid: String?): StatusPrivacyPreference {
    if (uid.isNullOrBlank()) return StatusPrivacyPreference()
    val prefs = context.getSharedPreferences(STATUS_PRIVACY_PREFS_NAME, Context.MODE_PRIVATE)
    val mode = StatusPrivacyMode.fromWire(prefs.getString("mode_$uid", StatusPrivacyMode.ALL_FRIENDS.wireValue))
    val allowed = prefs.getStringSet("allowed_$uid", emptySet())?.toSet().orEmpty()
    val excluded = prefs.getStringSet("excluded_$uid", emptySet())?.toSet().orEmpty()
    return StatusPrivacyPreference(mode = mode, allowedUids = allowed, excludedUids = excluded)
}

private fun saveStatusPrivacyPreference(
    context: Context,
    uid: String?,
    pref: StatusPrivacyPreference
) {
    if (uid.isNullOrBlank()) return
    val prefs = context.getSharedPreferences(STATUS_PRIVACY_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
        .putString("mode_$uid", pref.mode.wireValue)
        .putStringSet("allowed_$uid", pref.allowedUids)
        .putStringSet("excluded_$uid", pref.excludedUids)
        .apply()
}

private suspend fun dispatchFriendStoryNotifications(
    context: Context,
    recipientUids: List<String>,
    senderId: String,
    senderName: String,
    senderPhoto: String?,
    previewText: String
) {
    if (senderId.isBlank() || recipientUids.isEmpty()) return
    runCatching {
        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        val safeName = senderName.trim().take(80).ifBlank { "StudyVerse Friend" }
        val safePhoto = senderPhoto?.trim()?.take(500)?.takeIf { it.isNotBlank() }
        val safePreview = previewText.trim().take(300)
        val targets = recipientUids.distinct().filter { it.isNotBlank() && it != senderId }
        targets.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { recipientId ->
                val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
                val docRef = db.collection("notifications").document(notifId)
                val payload = buildMap<String, Any> {
                    put("recipientId", recipientId)
                    put("senderId", senderId)
                    put("senderName", safeName)
                    if (safePhoto != null) put("senderPhoto", safePhoto)
                    put("type", "story")
                    put("previewText", safePreview)
                    put("isRead", false)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                batch.set(docRef, payload)
            }
            batch.commit().await()
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelsScreen(
    reelsRepository: ReelsRepository = PendingReelsRepository(),
    currentUserId: String? = null,
    currentUserName: String = "StudyVerse Learner",
    currentUserPhotoUrl: String? = null,
    friends: List<PublicUserDirectory> = emptyList(),
    onOpenAuth: () -> Unit = {},
    onReplyToStatus: suspend (UserStatusDoc, String) -> Result<Unit> = { _, _ -> Result.success(Unit) },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var statusPrivacyPref by remember(currentUserId) {
        mutableStateOf(loadStatusPrivacyPreference(context, currentUserId))
    }

    val friendUids = remember(friends) { friends.map { it.uid }.toSet() }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val statusesFlow = remember(reelsRepository, currentUserId, friendUids) {
        reelsRepository.observeActiveStatuses(currentUserId, friendUids)
    }
    val allStatuses by statusesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeStatuses = remember(allStatuses, nowMs, currentUserId, friendUids) {
        allStatuses.filter { it.isActive(nowMs) && it.isVisibleTo(currentUserId, friendUids) }
    }

    val statusGroups = remember(activeStatuses, currentUserId) {
        activeStatuses
            .groupBy { it.authorUid }
            .map { (authorUid, list) ->
                val chronological = list.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                val latest = chronological.last()
                val hasUnseen = currentUserId != null &&
                    authorUid != currentUserId &&
                    chronological.any { currentUserId !in it.viewerUids }
                AuthorStatusGroup(
                    authorUid = authorUid,
                    authorName = if (authorUid == currentUserId) "My Status" else latest.authorName.ifBlank { "Member" },
                    authorPhotoUrl = latest.authorPhotoUrl,
                    statuses = chronological,
                    hasUnseen = hasUnseen
                )
            }
            .sortedWith(
                compareByDescending<AuthorStatusGroup> { it.authorUid == currentUserId }
                    .thenByDescending { it.hasUnseen }
                    .thenByDescending { it.statuses.lastOrNull()?.createdAt?.toDate()?.time ?: 0L }
            )
    }

    val channelsFlow = remember(reelsRepository, currentUserId) {
        reelsRepository.observeChannels(currentUserId)
    }
    val allChannels by channelsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedCategory by remember { mutableStateOf(ChannelCategory.ALL) }
    val filteredChannels = remember(allChannels, selectedCategory) {
        if (selectedCategory == ChannelCategory.ALL) {
            allChannels
        } else {
            allChannels.filter { it.resolvedCategory() == selectedCategory }
        }
    }

    var showAddStatusSheet by remember { mutableStateOf(false) }
    var isUploadingStatus by remember { mutableStateOf(false) }
    var showCreateChannelSheet by remember { mutableStateOf(false) }
    var showPrivacySheetFromTray by remember { mutableStateOf(false) }
    var activeStoryAuthorUid by remember { mutableStateOf<String?>(null) }
    var deepLinkStoryStatusId by remember { mutableStateOf<String?>(null) }
    var deepLinkOpenViewersSheet by remember { mutableStateOf(false) }
    var activeChannelId by remember { mutableStateOf<String?>(null) }

    val pendingStoryTarget by StoryDeepLinkBus.pendingTarget.collectAsStateWithLifecycle()
    LaunchedEffect(pendingStoryTarget?.eventId, statusGroups, currentUserId) {
        val target = pendingStoryTarget ?: return@LaunchedEffect
        val matchingGroup = when {
            target.statusId.isNotBlank() -> statusGroups.firstOrNull { grp ->
                grp.statuses.any { it.id == target.statusId }
            }
            else -> null
        } ?: statusGroups.firstOrNull { grp ->
            target.authorUid.isNotBlank() && grp.authorUid == target.authorUid
        } ?: statusGroups.firstOrNull { grp ->
            !currentUserId.isNullOrBlank() && grp.authorUid == currentUserId
        }
        if (matchingGroup != null) {
            activeStoryAuthorUid = matchingGroup.authorUid
            deepLinkStoryStatusId = target.statusId.takeIf { it.isNotBlank() }
            deepLinkOpenViewersSheet = target.openViewersSheet
            StoryDeepLinkBus.consumeTarget(target.eventId)
        }
    }

    val activeStoryGroup = remember(statusGroups, activeStoryAuthorUid) {
        statusGroups.firstOrNull { it.authorUid == activeStoryAuthorUid }
    }
    val activeChannel = remember(allChannels, activeChannelId) {
        allChannels.firstOrNull { it.id == activeChannelId }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .testTag("updates_main_feed"),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header (Clean decluttered Updates title)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Updates",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                // Sign-in prompt if not authenticated
                if (currentUserId.isNullOrBlank()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            EmptyModuleStateCard(
                                icon = Icons.Rounded.Groups,
                                title = "Sign in for Live Status & Channels",
                                message = "Post 24-hour photo, video & shayari statuses and join Study, Shayari, and Community channels.",
                                actionLabel = "Sign In with Google",
                                onActionClick = onOpenAuth
                            )
                        }
                    }
                }

                // 24-Hour Status Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Status",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (!currentUserId.isNullOrBlank()) {
                                Surface(
                                    onClick = { showPrivacySheetFromTray = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("stories_tray_privacy_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Security,
                                            contentDescription = "Story Privacy",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Story Privacy",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.testTag("status_horizontal_row")
                        ) {
                            // Add Status Card
                            item(key = "add_status_card") {
                                AddStatusCard(
                                    userPhotoUrl = currentUserPhotoUrl,
                                    userName = currentUserName,
                                    isUploading = isUploadingStatus,
                                    onClick = {
                                        if (currentUserId.isNullOrBlank()) onOpenAuth()
                                        else if (!isUploadingStatus) showAddStatusSheet = true
                                    }
                                )
                            }

                            // Active Author Status Cards
                            items(statusGroups, key = { it.authorUid }) { group ->
                                StatusPreviewCard(
                                    group = group,
                                    isOwn = group.authorUid == currentUserId,
                                    nowMs = nowMs,
                                    onClick = { activeStoryAuthorUid = group.authorUid }
                                )
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                }

                // Channels & Communities Section Header
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Channels & Communities",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        // Category Filter Chips
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("channel_category_filters")
                        ) {
                            items(ChannelCategory.entries, key = { it.wireValue }) { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category.label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("channel_filter_${category.wireValue.lowercase()}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }

                // Channels List or Empty State
                if (filteredChannels.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            EmptyModuleStateCard(
                                icon = Icons.Rounded.Groups,
                                title = if (selectedCategory == ChannelCategory.ALL) {
                                    "Start a Channel or Study Group"
                                } else {
                                    "No ${selectedCategory.label} channels yet"
                                },
                                message = "Create a public or private space for Study notes, Shayari, Love videos, or Exam committees.",
                                actionLabel = "+ Create Group / Channel",
                                onActionClick = {
                                    if (currentUserId.isNullOrBlank()) onOpenAuth()
                                    else showCreateChannelSheet = true
                                }
                            )
                        }
                    }
                } else {
                    items(filteredChannels, key = { it.id }) { channel ->
                        val isMember = currentUserId != null && currentUserId in channel.memberUids
                        val isCreator = currentUserId != null && currentUserId == channel.creatorUid
                        ChannelSummaryCard(
                            channel = channel,
                            isMember = isMember,
                            isCreator = isCreator,
                            nowMs = nowMs,
                            onCardClick = { activeChannelId = channel.id },
                            onToggleJoin = {
                                if (currentUserId.isNullOrBlank()) {
                                    onOpenAuth()
                                } else {
                                    scope.launch {
                                        reelsRepository.toggleJoinChannel(channel).onSuccess {
                                            snackbarHostState.showSnackbar(
                                                if (isMember) "Left ${channel.name}" else "Joined ${channel.name}"
                                            )
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar(
                                                err.localizedMessage ?: "Unable to update membership."
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                    item(key = "create_channel_footer_cta") {
                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                            GradientPrimaryButton(
                                text = "+ Create Group / Channel",
                                onClick = {
                                    if (currentUserId.isNullOrBlank()) onOpenAuth()
                                    else showCreateChannelSheet = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_channel_button")
                            )
                        }
                    }
                }
            }
        }
    }

    // Sync Status Privacy preference from SharedPreferences whenever composer or viewer opens
    LaunchedEffect(showAddStatusSheet, activeStoryAuthorUid, currentUserId) {
        if (showAddStatusSheet || activeStoryAuthorUid != null) {
            statusPrivacyPref = loadStatusPrivacyPreference(context, currentUserId)
        }
    }

    // Full-Screen WhatsApp-Style Status Studio Editor
    if (showAddStatusSheet) {
        AddStatusBottomSheet(
            onDismiss = { showAddStatusSheet = false },
            onPublishStatuses = { drafts ->
                showAddStatusSheet = false
                if (drafts.isEmpty()) return@AddStatusBottomSheet
                isUploadingStatus = true
                scope.launch {
                    val tempFilesToDelete = mutableListOf<File>()
                    try {
                        var publishedCount = 0
                        for (draft in drafts) {
                            val combinedStoryText = listOfNotNull(draft.text, draft.overlayText, draft.songTitle)
                                .joinToString(" ")
                            val storyUriForCheck = draft.localCachePath?.let { Uri.fromFile(File(it)) }
                            val storySafetyCheck = ChildSafetyGuard.inspectUriAndMetadata(
                                context = context,
                                uri = storyUriForCheck,
                                displayName = draft.displayName,
                                caption = combinedStoryText,
                                surfaceLabel = "story"
                            )
                            if (storySafetyCheck is ChildSafetyCheckResult.Flagged) {
                                draft.localCachePath?.let { path -> runCatching { File(path).delete() } }
                                SafetyAlertLogger.logSafetyAlert(
                                    context = context,
                                    evidenceSummary = storySafetyCheck.evidenceSummary,
                                    chatOrContextId = "story:${currentUserId.orEmpty().ifBlank { "upload" }}"
                                )
                                throw IllegalStateException(storySafetyCheck.reason)
                            }
                            val resolvedMediaUrl: String? = if (draft.statusType == StatusType.TEXT) {
                                null
                            } else if (!draft.uploadedMediaUrl.isNullOrBlank()) {
                                draft.uploadedMediaUrl
                            } else {
                                val cachePath = draft.localCachePath
                                val kind = draft.mediaKind
                                if (cachePath.isNullOrBlank() || kind == null) {
                                    throw IllegalStateException("Selected media could not be read.")
                                }
                                val cacheFile = File(cachePath)
                                val cacheUri = Uri.fromFile(cacheFile)
                                val safeName = draft.displayName ?: cacheFile.name
                                val safeMime = draft.mimeType ?: if (kind == ChatMediaKind.VIDEO) "video/mp4" else "image/jpeg"
                                val prepared = if (kind == ChatMediaKind.IMAGE) {
                                    prepareCompressedImageTempFile(
                                        context = context,
                                        uri = cacheUri,
                                        displayName = safeName,
                                        localCachePath = cachePath
                                    ).getOrThrow()
                                } else {
                                    prepareStreamedMediaTempFile(
                                        context = context,
                                        uri = cacheUri,
                                        displayName = safeName,
                                        mimeType = safeMime,
                                        maxBytes = MAX_STATUS_VIDEO_UPLOAD_BYTES,
                                        mediaLabel = "video",
                                        localCachePath = cachePath
                                    ).getOrThrow()
                                }
                                tempFilesToDelete.add(prepared.tempFile)
                                val uploadAttachment = ValidatedMediaAttachment(
                                    uri = Uri.fromFile(prepared.tempFile),
                                    displayName = prepared.displayName,
                                    mimeType = prepared.mimeType,
                                    sizeBytes = prepared.sizeBytes,
                                    kind = kind
                                )
                                when (val upload = CloudinaryMediaUploader.uploadAttachment(context, uploadAttachment, "studyverse_statuses")) {
                                    is MediaUploadResult.Success -> upload.secureUrl
                                    is MediaUploadResult.NotConfigured -> throw IllegalStateException(upload.message)
                                    is MediaUploadResult.Failure -> throw IllegalStateException(upload.message)
                                }
                            }

                            reelsRepository.createStatus(
                                authorName = currentUserName,
                                authorPhotoUrl = currentUserPhotoUrl,
                                statusType = draft.statusType,
                                text = draft.text,
                                backgroundColorHex = draft.bgHex,
                                mediaUrl = resolvedMediaUrl,
                                privacyMode = statusPrivacyPref.mode,
                                allowedUids = statusPrivacyPref.allowedUids.toList(),
                                excludedUids = statusPrivacyPref.excludedUids.toList(),
                                filterName = draft.filterName,
                                songTitle = draft.songTitle,
                                songUrl = draft.songUrl,
                                overlayText = draft.overlayText,
                                fontStyle = draft.fontStyle,
                                durationSeconds = draft.durationSeconds
                            ).getOrThrow()
                            publishedCount += 1
                        }
                        if (publishedCount > 0 && !currentUserId.isNullOrBlank()) {
                            val recipientUids = friends
                                .map { it.uid }
                                .distinct()
                                .filter { uid ->
                                    uid.isNotBlank() &&
                                        uid != currentUserId &&
                                        when (statusPrivacyPref.mode) {
                                            StatusPrivacyMode.ALL_FRIENDS -> true
                                            StatusPrivacyMode.EXCEPT -> uid !in statusPrivacyPref.excludedUids
                                            StatusPrivacyMode.ONLY_WITH -> uid in statusPrivacyPref.allowedUids
                                        }
                                }
                            if (recipientUids.isNotEmpty()) {
                                val leadDraft = drafts.firstOrNull()
                                val previewText = when {
                                    !leadDraft?.text.isNullOrBlank() -> leadDraft!!.text.trim()
                                    !leadDraft?.overlayText.isNullOrBlank() -> leadDraft!!.overlayText!!.trim()
                                    !leadDraft?.songTitle.isNullOrBlank() -> "♪ ${leadDraft!!.songTitle}"
                                    leadDraft?.statusType == StatusType.VIDEO -> "Posted a new video story"
                                    leadDraft?.statusType == StatusType.IMAGE -> "Posted a new photo story"
                                    else -> "Posted a new story"
                                }.take(300)
                                dispatchFriendStoryNotifications(
                                    context = context,
                                    recipientUids = recipientUids,
                                    senderId = currentUserId,
                                    senderName = currentUserName,
                                    senderPhoto = currentUserPhotoUrl,
                                    previewText = previewText
                                )
                            }
                        }
                        val statusWord = if (publishedCount > 1) "$publishedCount statuses posted" else "Status posted"
                        snackbarHostState.showSnackbar("$statusWord • ${statusPrivacyPref.summaryLabel()}")
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (err: Throwable) {
                        snackbarHostState.showSnackbar(
                            err.localizedMessage ?: "Unable to post status."
                        )
                    } finally {
                        tempFilesToDelete.forEach { file -> runCatching { file.delete() } }
                        drafts.forEach { draft ->
                            draft.localCachePath?.let { path -> runCatching { File(path).delete() } }
                        }
                        isUploadingStatus = false
                    }
                }
            }
        )
    }

    // Create Group / Channel Sheet
    if (showCreateChannelSheet) {
        CreateChannelBottomSheet(
            initialCategory = if (selectedCategory == ChannelCategory.ALL) {
                ChannelCategory.STUDY_EXAM
            } else {
                selectedCategory
            },
            onDismiss = { showCreateChannelSheet = false },
            onCreateChannel = { name, description, category, emoji, coverColor, coverUrl, isPrivate ->
                scope.launch {
                    reelsRepository.createChannel(
                        creatorName = currentUserName,
                        name = name,
                        description = description,
                        category = category,
                        iconEmoji = emoji,
                        coverColorHex = coverColor,
                        coverImageUrl = coverUrl,
                        isPrivate = isPrivate
                    ).onSuccess { newId ->
                        showCreateChannelSheet = false
                        activeChannelId = newId
                        snackbarHostState.showSnackbar("Created \"$name\"")
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(
                            err.localizedMessage ?: "Unable to create channel."
                        )
                    }
                }
            }
        )
    }

    // Standalone Story Privacy Sheet opened from Stories tray header
    if (showPrivacySheetFromTray) {
        StatusPrivacyBottomSheet(
            initialPreference = statusPrivacyPref,
            friends = friends,
            onDismiss = { showPrivacySheetFromTray = false },
            onSave = { updatedPref ->
                statusPrivacyPref = updatedPref
                saveStatusPrivacyPreference(context, currentUserId, updatedPref)
                showPrivacySheetFromTray = false
                scope.launch {
                    snackbarHostState.showSnackbar("Story privacy saved: ${updatedPref.summaryLabel()}")
                }
            }
        )
    }

    // Full-Screen 24-Hour Story Viewer
    if (activeStoryGroup != null) {
        StoryViewerOverlay(
            group = activeStoryGroup,
            currentUserId = currentUserId,
            nowMs = nowMs,
            reelsRepository = reelsRepository,
            friends = friends,
            initialStatusId = deepLinkStoryStatusId,
            initialShowViewersSheet = deepLinkOpenViewersSheet,
            onConsumedDeepLinkArgs = {
                deepLinkStoryStatusId = null
                deepLinkOpenViewersSheet = false
            },
            onDismiss = {
                activeStoryAuthorUid = null
                deepLinkStoryStatusId = null
                deepLinkOpenViewersSheet = false
            },
            onMarkViewed = { status ->
                scope.launch { reelsRepository.markStatusViewed(status) }
            },
            onRecordStatusScreenshot = { status ->
                scope.launch { reelsRepository.markStatusScreenshot(status) }
            },
            onDeleteStatus = { status ->
                scope.launch {
                    reelsRepository.deleteStatus(status.id).onSuccess {
                        if (activeStoryGroup.statuses.size <= 1) {
                            activeStoryAuthorUid = null
                        }
                        snackbarHostState.showSnackbar("Status deleted.")
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(
                            err.localizedMessage ?: "Unable to delete status."
                        )
                    }
                }
            },
            onReplyToStatus = { status, replyText ->
                scope.launch {
                    onReplyToStatus(status, replyText).onSuccess {
                        snackbarHostState.showSnackbar("Reply sent to ${status.authorName}'s chat.")
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(
                            err.localizedMessage ?: "Unable to send reply."
                        )
                    }
                }
            },
            onNextAuthor = {
                val idx = statusGroups.indexOfFirst { it.authorUid == activeStoryGroup.authorUid }
                val next = statusGroups.getOrNull(idx + 1)
                activeStoryAuthorUid = next?.authorUid
            },
            onPrevAuthor = {
                val idx = statusGroups.indexOfFirst { it.authorUid == activeStoryGroup.authorUid }
                val prev = statusGroups.getOrNull(idx - 1)
                if (prev != null) activeStoryAuthorUid = prev.authorUid
            }
        )
    }

    // Channel / Group Detail Feed Overlay
    if (activeChannel != null) {
        ChannelDetailOverlay(
            channel = activeChannel,
            reelsRepository = reelsRepository,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            currentUserPhotoUrl = currentUserPhotoUrl,
            nowMs = nowMs,
            onOpenAuth = onOpenAuth,
            onDismiss = { activeChannelId = null },
            onChannelDeleted = {
                activeChannelId = null
                scope.launch { snackbarHostState.showSnackbar("Channel deleted.") }
            }
        )
    }
    }
}

@Composable
private fun AddStatusCard(
    userPhotoUrl: String?,
    userName: String,
    isUploading: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = !isUploading,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (isUploading) 1.5.dp else 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isUploading) 0.65f else 0.35f)
        ),
        modifier = Modifier
            .width(112.dp)
            .height(158.dp)
            .testTag("add_status_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(StudyVerseTheme.extended.brandGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!userPhotoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = userPhotoUrl,
                                contentDescription = "Your profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = userName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        if (isUploading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.48f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    color = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                    if (!isUploading) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add Status",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (isUploading) {
                    Text(
                        text = "Uploading status...",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                } else {
                    Text(
                        text = "Add Status",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Photo • Video • Text",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPreviewCard(
    group: AuthorStatusGroup,
    isOwn: Boolean,
    nowMs: Long,
    onClick: () -> Unit
) {
    val latest = group.statuses.last()
    val ringColor = when {
        group.hasUnseen -> Color(0xFF10B981)
        isOwn -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }
    val gradientColors = remember(latest.backgroundColorHex) {
        paletteForHex(latest.backgroundColorHex)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (group.hasUnseen || isOwn) 2.dp else 1.dp,
            color = ringColor
        ),
        modifier = Modifier
            .width(112.dp)
            .height(158.dp)
            .testTag("status_card_${group.authorUid}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(gradientColors))
        ) {
            when (latest.resolvedType()) {
                StatusType.IMAGE -> {
                    if (!latest.mediaUrl.isNullOrBlank()) {
                        val previewFilter = remember(latest.filterName) {
                            StatusFilterPreset.fromName(latest.filterName)
                        }
                        AsyncImage(
                            model = latest.mediaUrl,
                            contentDescription = "${group.authorName} photo status",
                            contentScale = ContentScale.Crop,
                            colorFilter = previewFilter.toColorFilter(),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                StatusType.VIDEO -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Video status",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
                StatusType.TEXT -> {
                    val previewFontStyle = remember(latest.fontStyle) {
                        StatusFontStyle.fromName(latest.fontStyle)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = latest.text,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = previewFontStyle.fontFamily,
                                fontWeight = previewFontStyle.fontWeight,
                                fontStyle = previewFontStyle.fontStyle
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom legibility gradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.3f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )

            // Top-left avatar with ring + count
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .border(2.dp, ringColor, CircleShape)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    if (!group.authorPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = group.authorPhotoUrl,
                            contentDescription = group.authorName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = group.authorName.take(1).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                if (group.statuses.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "${group.statuses.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Author name + time at bottom
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = group.authorName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatRelativeTime(latest.createdAt?.toDate()?.time, nowMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ChannelSummaryCard(
    channel: StudyChannelDoc,
    isMember: Boolean,
    isCreator: Boolean,
    nowMs: Long,
    onCardClick: () -> Unit,
    onToggleJoin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coverColors = remember(channel.coverColorHex) { paletteForHex(channel.coverColorHex) }
    val memberLabel = if (channel.memberCount == 1L) "1 member" else "${channel.memberCount} members"

    Surface(
        onClick = onCardClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("channel_card_${channel.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Channel Avatar / Cover
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(coverColors)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!channel.coverImageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = channel.coverImageUrl,
                            contentDescription = channel.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = channel.iconEmoji.ifBlank { "📚" },
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = if (channel.isPrivate) Icons.Rounded.Lock else Icons.Rounded.Public,
                            contentDescription = if (channel.isPrivate) "Private group" else "Public channel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = channel.resolvedCategory().label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "• $memberLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isCreator) {
                    StatusPill(
                        text = "Admin",
                        color = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    if (isMember) {
                        OutlinedButton(
                            onClick = onToggleJoin,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("channel_join_${channel.id}"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Joined", style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onToggleJoin,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("channel_join_${channel.id}"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text("Follow", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (channel.description.isNotBlank()) {
                Text(
                    text = channel.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (channel.lastPostPreview.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = channel.lastPostPreview,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatRelativeTime(channel.updatedAt?.toDate()?.time, nowMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private data class StatusMediaDraftItem(
    val id: String,
    val statusType: StatusType,
    val localUri: Uri,
    val localCachePath: String,
    val mediaKind: ChatMediaKind,
    val displayName: String,
    val mimeType: String,
    val uploadedUrl: String? = null,
    val isUploading: Boolean = true
)

private data class StatusPublishDraft(
    val statusType: StatusType,
    val text: String,
    val bgHex: String?,
    val uploadedMediaUrl: String?,
    val localCachePath: String?,
    val mediaKind: ChatMediaKind?,
    val displayName: String?,
    val mimeType: String?,
    val filterName: String?,
    val songTitle: String?,
    val songUrl: String?,
    val overlayText: String?,
    val fontStyle: String?,
    val durationSeconds: Int?
)

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddStatusBottomSheet(
    onDismiss: () -> Unit,
    onPublishStatuses: (List<StatusPublishDraft>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedType by remember { mutableStateOf(StatusType.IMAGE) }
    var text by remember { mutableStateOf("") }
    var overlayText by remember { mutableStateOf("") }
    var isEditingOverlayText by remember { mutableStateOf(false) }
    var selectedPaletteIndex by remember { mutableIntStateOf(0) }
    val selectedPalette = STATUS_PALETTES[selectedPaletteIndex % STATUS_PALETTES.size]
    var selectedFontStyle by remember { mutableStateOf(StatusFontStyle.SERIF) }
    var selectedFilter by remember { mutableStateOf(StatusFilterPreset.ORIGINAL) }
    var showFilterStrip by remember { mutableStateOf(true) }
    var showPaletteStrip by remember { mutableStateOf(false) }

    var mediaItems by remember { mutableStateOf<List<StatusMediaDraftItem>>(emptyList()) }
    var selectedMediaIndex by remember { mutableIntStateOf(0) }
    var submittedToParent by remember { mutableStateOf(false) }

    var selectedSongTitle by remember { mutableStateOf<String?>(null) }
    var selectedSongUrl by remember { mutableStateOf<String?>(null) }
    var selectedDurationSeconds by remember { mutableIntStateOf(30) }
    var selectedClipStartMs by remember { mutableIntStateOf(0) }
    var selectedTrackDurationMs by remember { mutableIntStateOf(30_000) }
    var isUploadingAudio by remember { mutableStateOf(false) }

    var showSongPickerSheet by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val latestMediaItems by rememberUpdatedState(mediaItems)
    DisposableEffect(Unit) {
        onDispose {
            if (!submittedToParent) {
                latestMediaItems.forEach { item ->
                    runCatching { File(item.localCachePath).delete() }
                }
            }
        }
    }

    val safeSelectedMediaIndex = selectedMediaIndex.coerceIn(0, (mediaItems.size - 1).coerceAtLeast(0))
    val activeMediaItem = mediaItems.getOrNull(safeSelectedMediaIndex)

    // Video preview player for full-screen video editor
    val videoPreviewPlayer = remember(context) {
        val appContext = context.applicationContext
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(10_000)
        ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(appContext, httpFactory)))
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
            }
    }

    DisposableEffect(videoPreviewPlayer) {
        onDispose { videoPreviewPlayer.release() }
    }

    val previewVideoSource = if (selectedType == StatusType.VIDEO && activeMediaItem?.statusType == StatusType.VIDEO) {
        activeMediaItem.localUri
    } else {
        null
    }

    LaunchedEffect(previewVideoSource, showSongPickerSheet) {
        if (previewVideoSource != null && !showSongPickerSheet) {
            videoPreviewPlayer.setMediaItem(MediaItem.fromUri(previewVideoSource))
            videoPreviewPlayer.prepare()
            videoPreviewPlayer.playWhenReady = true
            videoPreviewPlayer.play()
        } else {
            videoPreviewPlayer.pause()
            if (previewVideoSource == null) {
                videoPreviewPlayer.clearMediaItems()
            }
        }
    }

    // Automatic looping background song preview in Status Editor whenever a song is selected
    val editorAmbientPlayer = remember { AmbientTrackPlayer() }
    var editorSongPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isEditorSongPrepared by remember { mutableStateOf(false) }
    val latestEditorSongPaused by rememberUpdatedState(showSongPickerSheet)
    val latestClipStartMs by rememberUpdatedState(selectedClipStartMs)

    DisposableEffect(selectedSongUrl) {
        val url = selectedSongUrl?.trim().orEmpty()
        editorAmbientPlayer.stop()
        isEditorSongPrepared = false
        var mp: MediaPlayer? = null
        if (url.startsWith("builtin:")) {
            builtInTrackForUrl(url)?.let { track ->
                editorAmbientPlayer.start(track)
                editorAmbientPlayer.setPaused(latestEditorSongPaused)
            }
            editorSongPlayer = null
        } else if (url.startsWith("https://")) {
            try {
                val created = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    isLooping = true
                    setDataSource(url)
                    setOnPreparedListener { prepared ->
                        if (editorSongPlayer === prepared) {
                            isEditorSongPrepared = true
                            val dur = prepared.duration
                            if (dur > 0) {
                                selectedTrackDurationMs = dur
                            }
                            if (latestClipStartMs > 0 && dur > 500) {
                                val target = latestClipStartMs.coerceIn(0, (dur - 500).coerceAtLeast(0))
                                runCatching { prepared.seekTo(target) }
                            }
                            prepared.setVolume(0.85f, 0.85f)
                            if (!latestEditorSongPaused) {
                                runCatching { prepared.start() }
                            }
                        } else {
                            runCatching { prepared.release() }
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        isEditorSongPrepared = false
                        true
                    }
                    prepareAsync()
                }
                mp = created
                editorSongPlayer = created
            } catch (_: Throwable) {
                runCatching { mp?.release() }
                mp = null
                editorSongPlayer = null
            }
        } else {
            editorSongPlayer = null
        }
        onDispose {
            editorAmbientPlayer.stop()
            isEditorSongPrepared = false
            if (editorSongPlayer === mp) {
                editorSongPlayer = null
            }
            mp?.let { player ->
                runCatching { if (player.isPlaying) player.stop() }
                runCatching { player.reset() }
                runCatching { player.release() }
            }
        }
    }

    LaunchedEffect(showSongPickerSheet, isEditorSongPrepared) {
        editorAmbientPlayer.setPaused(showSongPickerSheet)
        val mp = editorSongPlayer
        if (mp != null && isEditorSongPrepared) {
            runCatching {
                if (showSongPickerSheet) {
                    if (mp.isPlaying) mp.pause()
                } else if (!mp.isPlaying) {
                    val dur = mp.duration
                    if (selectedClipStartMs > 0 && dur > 500) {
                        val target = selectedClipStartMs.coerceIn(0, (dur - 500).coerceAtLeast(0))
                        mp.seekTo(target)
                    }
                    mp.start()
                }
            }
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val newItems = mutableListOf<StatusMediaDraftItem>()
            var lastError: String? = null
            uris.take(10).forEachIndexed { idx, uri ->
                try {
                    val detectedMime = runCatching {
                        context.contentResolver.getType(uri)?.lowercase(Locale.ROOT)
                    }.getOrNull().orEmpty()
                    val pathHint = uri.toString().lowercase(Locale.ROOT)
                    val guessedVideo = detectedMime.startsWith("video/") ||
                        pathHint.endsWith(".mp4") ||
                        pathHint.endsWith(".mov") ||
                        pathHint.endsWith(".webm") ||
                        pathHint.endsWith(".3gp") ||
                        pathHint.endsWith(".mkv")

                    val primaryKind = if (guessedVideo) ChatMediaKind.VIDEO else ChatMediaKind.IMAGE
                    val validation = when (val firstCheck = MediaValidationHelper.validateUri(context, uri, primaryKind)) {
                        is MediaValidationResult.Valid -> firstCheck
                        is MediaValidationResult.Invalid -> {
                            if (detectedMime.isBlank()) {
                                val fallbackKind = if (primaryKind == ChatMediaKind.VIDEO) ChatMediaKind.IMAGE else ChatMediaKind.VIDEO
                                MediaValidationHelper.validateUri(context, uri, fallbackKind)
                            } else {
                                firstCheck
                            }
                        }
                    }

                    when (validation) {
                        is MediaValidationResult.Invalid -> {
                            lastError = validation.reason
                        }
                        is MediaValidationResult.Valid -> {
                            val pickedKind = validation.attachment.kind
                            val ext = if (pickedKind == ChatMediaKind.VIDEO) "mp4" else "jpg"
                            val maxCopyBytes = if (pickedKind == ChatMediaKind.VIDEO) MAX_STATUS_VIDEO_UPLOAD_BYTES else null
                            val cachedSourceFile = copyPickedUriToAppCacheFile(
                                context = context,
                                uri = uri,
                                extension = ext,
                                maxBytes = maxCopyBytes
                            ).getOrNull()
                            if (cachedSourceFile == null) {
                                lastError = "Could not open one of the selected media files."
                            } else {
                                val cachedUri = Uri.fromFile(cachedSourceFile)
                                newItems.add(
                                    StatusMediaDraftItem(
                                        id = "${System.currentTimeMillis()}_${idx}_${cachedSourceFile.name}",
                                        statusType = if (pickedKind == ChatMediaKind.VIDEO) StatusType.VIDEO else StatusType.IMAGE,
                                        localUri = cachedUri,
                                        localCachePath = cachedSourceFile.absolutePath,
                                        mediaKind = pickedKind,
                                        displayName = validation.attachment.displayName,
                                        mimeType = validation.attachment.mimeType,
                                        uploadedUrl = null,
                                        isUploading = true
                                    )
                                )
                            }
                        }
                    }
                } catch (_: Throwable) {
                    lastError = "Could not read selected photo or video."
                }
            }

            if (newItems.isEmpty()) {
                errorMessage = lastError ?: "Could not read selected photo or video."
                return@rememberLauncherForActivityResult
            }

            val newPaths = newItems.map { it.localCachePath }.toSet()
            mediaItems.forEach { oldItem ->
                if (oldItem.localCachePath !in newPaths) {
                    runCatching { File(oldItem.localCachePath).delete() }
                }
            }

            mediaItems = newItems
            selectedMediaIndex = 0
            selectedType = newItems.first().statusType
            showFilterStrip = true
            showPaletteStrip = false
            errorMessage = lastError

            newItems.forEach { item ->
                scope.launch {
                    var preparedTempFile: File? = null
                    try {
                        val preparedRes = if (item.mediaKind == ChatMediaKind.IMAGE) {
                            prepareCompressedImageTempFile(
                                context = context,
                                uri = item.localUri,
                                displayName = item.displayName,
                                localCachePath = item.localCachePath
                            )
                        } else {
                            prepareStreamedMediaTempFile(
                                context = context,
                                uri = item.localUri,
                                displayName = item.displayName,
                                mimeType = item.mimeType,
                                maxBytes = MAX_STATUS_VIDEO_UPLOAD_BYTES,
                                mediaLabel = "video",
                                localCachePath = item.localCachePath
                            )
                        }
                        val prepared = preparedRes.getOrElse { err ->
                            errorMessage = err.localizedMessage ?: "Could not prepare selected media."
                            mediaItems = mediaItems.map { existing ->
                                if (existing.id == item.id) existing.copy(isUploading = false) else existing
                            }
                            return@launch
                        }
                        preparedTempFile = prepared.tempFile
                        val uploadAttachment = ValidatedMediaAttachment(
                            uri = Uri.fromFile(prepared.tempFile),
                            displayName = prepared.displayName,
                            mimeType = prepared.mimeType,
                            sizeBytes = prepared.sizeBytes,
                            kind = item.mediaKind
                        )
                        when (val upload = CloudinaryMediaUploader.uploadAttachment(context, uploadAttachment, "studyverse_statuses")) {
                            is MediaUploadResult.Success -> {
                                mediaItems = mediaItems.map { existing ->
                                    if (existing.id == item.id) {
                                        existing.copy(uploadedUrl = upload.secureUrl, isUploading = false)
                                    } else {
                                        existing
                                    }
                                }
                            }
                            is MediaUploadResult.NotConfigured -> {
                                errorMessage = upload.message
                                mediaItems = mediaItems.map { existing ->
                                    if (existing.id == item.id) existing.copy(isUploading = false) else existing
                                }
                            }
                            is MediaUploadResult.Failure -> {
                                errorMessage = upload.message
                                mediaItems = mediaItems.map { existing ->
                                    if (existing.id == item.id) existing.copy(isUploading = false) else existing
                                }
                            }
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        errorMessage = "Could not upload media, try a smaller file."
                        mediaItems = mediaItems.map { existing ->
                            if (existing.id == item.id) existing.copy(isUploading = false) else existing
                        }
                    } finally {
                        runCatching { preparedTempFile?.delete() }
                    }
                }
            }
        }
    }

    val phoneAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                when (val validation = MediaValidationHelper.validateUri(context, uri, ChatMediaKind.VOICE_NOTE)) {
                    is MediaValidationResult.Invalid -> errorMessage = validation.reason
                    is MediaValidationResult.Valid -> {
                        val cleanTitle = validation.attachment.displayName
                            .substringBeforeLast('.')
                            .replace('_', ' ')
                            .replace('-', ' ')
                            .trim()
                            .take(80)
                            .ifBlank { "My Phone Audio" }
                        scope.launch {
                            isUploadingAudio = true
                            errorMessage = null
                            var boundedAudioFile: File? = null
                            try {
                                withTimeout(15_000L) {
                                    boundedAudioFile = withContext(Dispatchers.IO) {
                                        copyPickedUriToAppCacheFile(
                                            context = context,
                                            uri = uri,
                                            extension = "m4a",
                                            maxBytes = 5L * 1024L * 1024L
                                        ).getOrThrow()
                                    }
                                    val cachedAudio = boundedAudioFile!!
                                    val boundedAttachment = validation.attachment.copy(
                                        uri = Uri.fromFile(cachedAudio),
                                        sizeBytes = cachedAudio.length()
                                    )
                                    when (val upload = CloudinaryMediaUploader.uploadAttachment(context, boundedAttachment, "studyverse_status_audio")) {
                                        is MediaUploadResult.Success -> {
                                            selectedSongTitle = cleanTitle
                                            selectedSongUrl = upload.secureUrl
                                            selectedClipStartMs = 0
                                            selectedTrackDurationMs = 30_000
                                            showSongPickerSheet = false
                                        }
                                        is MediaUploadResult.NotConfigured -> errorMessage = upload.message
                                        is MediaUploadResult.Failure -> errorMessage = upload.message
                                    }
                                }
                            } catch (ce: CancellationException) {
                                if (ce is TimeoutCancellationException) {
                                    errorMessage = "Audio upload timed out, try a shorter clip (max 5 MB)."
                                } else {
                                    throw ce
                                }
                            } catch (t: Throwable) {
                                errorMessage = t.localizedMessage?.take(90)
                                    ?: "Could not upload audio clip, try a smaller file."
                            } finally {
                                runCatching { boundedAudioFile?.delete() }
                                isUploadingAudio = false
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                errorMessage = "Could not read selected audio file."
            }
        }
    }

    val hasMediaSelected = selectedType != StatusType.TEXT && mediaItems.isNotEmpty()
    val canPublish = !isUploadingAudio && when (selectedType) {
        StatusType.TEXT -> text.trim().isNotEmpty()
        StatusType.IMAGE, StatusType.VIDEO -> hasMediaSelected
    }

    BackHandler(onBack = onDismiss)
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f),
        color = Color(0xFF0B0E14)
    ) {
        Scaffold(
            containerColor = Color(0xFF0B0E14),
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .testTag("full_screen_status_editor"),
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))
                            )
                        )
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Multi-media thumbnail switcher when 2+ items are selected
                    if (hasMediaSelected && mediaItems.size >= 2) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("status_multi_media_strip")
                        ) {
                            itemsIndexed(mediaItems, key = { _, item -> item.id }) { idx, item ->
                                val isActive = idx == safeSelectedMediaIndex
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isActive) 2.5.dp else 1.dp,
                                            color = if (isActive) Color(0xFF22C55E) else Color.White.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            selectedMediaIndex = idx
                                            selectedType = item.statusType
                                        }
                                        .testTag("status_multi_media_thumb_$idx")
                                ) {
                                    AsyncImage(
                                        model = item.localUri,
                                        contentDescription = "Selected media ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (item.statusType == StatusType.VIDEO) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(3.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Videocam,
                                                contentDescription = "Video",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .clickable {
                                                val removed = item
                                                val updated = mediaItems.filterNot { it.id == removed.id }
                                                runCatching { File(removed.localCachePath).delete() }
                                                mediaItems = updated
                                                if (updated.isEmpty()) {
                                                    selectedMediaIndex = 0
                                                    selectedType = StatusType.IMAGE
                                                } else {
                                                    val nextIdx = safeSelectedMediaIndex.coerceIn(0, updated.size - 1)
                                                    selectedMediaIndex = nextIdx
                                                    selectedType = updated[nextIdx].statusType
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove selected item",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Live Filter Strip for Photo / Video
                    if (hasMediaSelected && showFilterStrip) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("status_filter_strip")
                        ) {
                            items(StatusFilterPreset.entries, key = { it.name }) { preset ->
                                val isSelected = selectedFilter == preset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedFilter = preset }
                                        .padding(2.dp)
                                        .testTag("status_filter_${preset.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(preset.swatchColor.copy(alpha = 0.65f))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.35f),
                                                shape = RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (activeMediaItem?.statusType == StatusType.IMAGE) {
                                            AsyncImage(
                                                model = activeMediaItem.localUri,
                                                contentDescription = preset.label,
                                                contentScale = ContentScale.Crop,
                                                colorFilter = preset.toColorFilter(),
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = preset.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.78f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Compact Gradient Swatches when in Text mode
                    if (selectedType == StatusType.TEXT && showPaletteStrip) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(STATUS_PALETTES.indices.toList()) { idx ->
                                val palette = STATUS_PALETTES[idx]
                                val isSelected = idx == (selectedPaletteIndex % STATUS_PALETTES.size)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(palette.colors))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedPaletteIndex = idx },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = palette.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // In Text mode, show circular Send FAB aligned cleanly on the right
                    if (selectedType == StatusType.TEXT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val effectiveDuration = if (!selectedSongUrl.isNullOrBlank()) selectedDurationSeconds else null
                            val effectiveClipStartMs = if (!selectedSongUrl.isNullOrBlank()) selectedClipStartMs else 0
                            Surface(
                                onClick = {
                                    if (text.trim().isEmpty()) {
                                        errorMessage = "Write some text or shayari first."
                                    } else {
                                        submittedToParent = true
                                        onPublishStatuses(
                                            listOf(
                                                StatusPublishDraft(
                                                    statusType = StatusType.TEXT,
                                                    text = text.trim(),
                                                    bgHex = selectedPalette.hex,
                                                    uploadedMediaUrl = null,
                                                    localCachePath = null,
                                                    mediaKind = null,
                                                    displayName = null,
                                                    mimeType = null,
                                                    filterName = null,
                                                    songTitle = selectedSongTitle,
                                                    songUrl = selectedSongUrl,
                                                    overlayText = null,
                                                    fontStyle = encodeStatusFontAndDuration(
                                                        fontStyle = selectedFontStyle.wireValue,
                                                        durationSeconds = effectiveDuration,
                                                        clipStartMs = effectiveClipStartMs
                                                    ),
                                                    durationSeconds = effectiveDuration
                                                )
                                            )
                                        )
                                    }
                                },
                                enabled = !isUploadingAudio,
                                shape = CircleShape,
                                color = if (canPublish) Color(0xFF22C55E) else Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .size(54.dp)
                                    .testTag("publish_status_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isUploadingAudio) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.5.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Post status",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // WhatsApp-style Bottom Caption + Circular Send bar for Photo / Video
                    if (selectedType != StatusType.TEXT && hasMediaSelected) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = text,
                                onValueChange = { if (it.length <= 600) text = it },
                                placeholder = {
                                    Text(
                                        text = "Add a caption...",
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                },
                                maxLines = 3,
                                shape = RoundedCornerShape(999.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.White.copy(alpha = 0.65f),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.30f),
                                    focusedContainerColor = Color.Black.copy(alpha = 0.52f),
                                    unfocusedContainerColor = Color.Black.copy(alpha = 0.44f),
                                    cursorColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("status_caption_input")
                            )

                            val effectiveDuration = if (!selectedSongUrl.isNullOrBlank()) selectedDurationSeconds else null
                            val effectiveClipStartMs = if (!selectedSongUrl.isNullOrBlank()) selectedClipStartMs else 0
                            Surface(
                                onClick = {
                                    if (!hasMediaSelected) {
                                        errorMessage = "Select a photo or video first."
                                    } else {
                                        submittedToParent = true
                                        val drafts = mediaItems.map { item ->
                                            StatusPublishDraft(
                                                statusType = item.statusType,
                                                text = text.trim(),
                                                bgHex = null,
                                                uploadedMediaUrl = item.uploadedUrl,
                                                localCachePath = item.localCachePath,
                                                mediaKind = item.mediaKind,
                                                displayName = item.displayName,
                                                mimeType = item.mimeType,
                                                filterName = selectedFilter.wireValue.takeIf { selectedFilter != StatusFilterPreset.ORIGINAL },
                                                songTitle = selectedSongTitle,
                                                songUrl = selectedSongUrl,
                                                overlayText = overlayText.trim().takeIf { it.isNotBlank() },
                                                fontStyle = encodeStatusFontAndDuration(
                                                    fontStyle = null,
                                                    durationSeconds = effectiveDuration,
                                                    clipStartMs = effectiveClipStartMs
                                                ),
                                                durationSeconds = effectiveDuration
                                            )
                                        }
                                        onPublishStatuses(drafts)
                                    }
                                },
                                enabled = !isUploadingAudio,
                                shape = CircleShape,
                                color = if (canPublish) Color(0xFF22C55E) else Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .size(54.dp)
                                    .testTag("publish_status_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isUploadingAudio) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.5.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Post status",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (selectedType == StatusType.TEXT) {
                            Brush.verticalGradient(selectedPalette.colors)
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF060913), Color(0xFF0B1120), Color(0xFF060913)))
                        }
                    )
                    .padding(innerPadding)
            ) {
                // 1. TOP STUDIO TOOLBAR (Close, Add Song, Text Overlay / Font Style, Filters / Gradient Color)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Close button
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("status_editor_close_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close status editor",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Right action buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Add Song pill button
                            Surface(
                                onClick = { showSongPickerSheet = true },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selectedSongTitle != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Black.copy(alpha = 0.48f)
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("status_add_song_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = "Add song",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (selectedSongTitle != null) "Song" else "Add Song",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                            }

                            if (selectedType == StatusType.TEXT) {
                                // Font style cycle button (Aa)
                                Surface(
                                    onClick = { selectedFontStyle = selectedFontStyle.next() },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.48f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("status_font_style_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Aa",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = selectedFontStyle.fontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontStyle = selectedFontStyle.fontStyle
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }

                                // Gradient color cycle / swatch toggle button
                                Surface(
                                    onClick = {
                                        selectedPaletteIndex = (selectedPaletteIndex + 1) % STATUS_PALETTES.size
                                        showPaletteStrip = true
                                    },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.48f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("status_palette_cycle_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Palette,
                                            contentDescription = "Change gradient color",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            } else if (hasMediaSelected) {
                                // Text overlay toggle (Aa)
                                Surface(
                                    onClick = { isEditingOverlayText = !isEditingOverlayText },
                                    shape = CircleShape,
                                    color = if (isEditingOverlayText || overlayText.isNotBlank()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Black.copy(alpha = 0.48f)
                                    },
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("status_text_overlay_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Aa",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }

                                // Filter strip toggle (Sparkles)
                                Surface(
                                    onClick = { showFilterStrip = !showFilterStrip },
                                    shape = CircleShape,
                                    color = if (showFilterStrip || selectedFilter != StatusFilterPreset.ORIGINAL) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Black.copy(alpha = 0.48f)
                                    },
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("status_filter_toggle_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Toggle filters",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            } else {
                                // Switch to Text Canvas mode (Aa) when no media is selected
                                Surface(
                                    onClick = {
                                        selectedType = StatusType.TEXT
                                        showPaletteStrip = true
                                        errorMessage = null
                                    },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.48f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("status_enter_text_mode_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Aa",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Combined Gallery button (picks up to 10 Photos & Videos in any mode)
                            Surface(
                                onClick = {
                                    mediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.48f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("status_replace_media_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = "Pick photos or videos",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Floating Song Pill (duration is selected inside the Add Music sheet)
                    if (!selectedSongTitle.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                onClick = { showSongPickerSheet = true },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier.testTag("status_attached_song_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${selectedSongTitle.orEmpty()} • ${selectedDurationSeconds}s",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 220.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                selectedSongTitle = null
                                                selectedSongUrl = null
                                                selectedClipStartMs = 0
                                                selectedTrackDurationMs = 30_000
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove song",
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isUploadingAudio) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Uploading audio...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // 2. CENTRAL MEDIA PREVIEW / CANVAS LAYER
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when (selectedType) {
                        StatusType.TEXT -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 28.dp, vertical = 16.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                BasicTextField(
                                    value = text,
                                    onValueChange = { if (it.length <= 600) text = it },
                                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = selectedFontStyle.fontFamily,
                                        fontWeight = selectedFontStyle.fontWeight,
                                        fontStyle = selectedFontStyle.fontStyle,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 36.sp
                                    ),
                                    cursorBrush = SolidColor(Color.White),
                                    decorationBox = { innerTextField ->
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (text.isEmpty()) {
                                                Text(
                                                    text = "Type a status, quote, or shayari...",
                                                    style = MaterialTheme.typography.headlineMedium.copy(
                                                        fontFamily = selectedFontStyle.fontFamily,
                                                        fontWeight = selectedFontStyle.fontWeight,
                                                        fontStyle = selectedFontStyle.fontStyle,
                                                        lineHeight = 36.sp
                                                    ),
                                                    color = Color.White.copy(alpha = 0.55f),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                            innerTextField()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("status_text_input")
                                )
                            }
                        }

                        StatusType.IMAGE, StatusType.VIDEO -> {
                            if (!hasMediaSelected || activeMediaItem == null) {
                                // Clean studio media picker prompt
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                        modifier = Modifier.size(88.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Create a Status",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Choose up to 10 photos or videos from your gallery, or tap Aa above to write a text status with music.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.72f),
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            mediaPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                            )
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("pick_status_media_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Choose Photos or Videos",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            } else {
                                // Central Photo or Video preview with live filter
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (activeMediaItem.statusType == StatusType.IMAGE) {
                                        AsyncImage(
                                            model = activeMediaItem.localUri,
                                            contentDescription = "Photo status preview",
                                            contentScale = ContentScale.Fit,
                                            colorFilter = selectedFilter.toColorFilter(),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        AndroidView(
                                            factory = { ctx ->
                                                (LayoutInflater.from(ctx).inflate(R.layout.reel_texture_player_view, null, false) as PlayerView).apply {
                                                    keepScreenOn = true
                                                    layoutParams = ViewGroup.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT
                                                    )
                                                }
                                            },
                                            update = { pv -> if (pv.player !== videoPreviewPlayer) pv.player = videoPreviewPlayer },
                                            onRelease = { pv -> pv.player = null },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (selectedFilter.videoGradeColor != Color.Transparent) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(selectedFilter.videoGradeColor)
                                            )
                                        }
                                    }

                                    // Optional centered text overlay on Photo/Video
                                    if (isEditingOverlayText || overlayText.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = Color.Black.copy(alpha = 0.56f),
                                            border = if (isEditingOverlayText) {
                                                BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f))
                                            } else {
                                                null
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = 28.dp)
                                                .clickable { isEditingOverlayText = true }
                                        ) {
                                            if (isEditingOverlayText) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    BasicTextField(
                                                        value = overlayText,
                                                        onValueChange = { if (it.length <= 200) overlayText = it },
                                                        textStyle = MaterialTheme.typography.titleLarge.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            textAlign = TextAlign.Center
                                                        ),
                                                        cursorBrush = SolidColor(Color.White),
                                                        decorationBox = { inner ->
                                                            Box(
                                                                modifier = Modifier.weight(1f),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                if (overlayText.isEmpty()) {
                                                                    Text(
                                                                        text = "Add text on media...",
                                                                        style = MaterialTheme.typography.titleMedium,
                                                                        color = Color.White.copy(alpha = 0.6f)
                                                                    )
                                                                }
                                                                inner()
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("status_overlay_text_input")
                                                    )
                                                    IconButton(
                                                        onClick = { isEditingOverlayText = false },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Done editing text overlay",
                                                            tint = Color.White
                                                        )
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = overlayText,
                                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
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
        }
    }

    // Song Picker Bottom Sheet (composed outside Dialog so it renders cleanly ABOVE the full-screen Dialog)
    if (showSongPickerSheet) {
        StatusSongPickerBottomSheet(
            selectedSongUrl = selectedSongUrl,
            selectedDurationSeconds = selectedDurationSeconds,
            selectedClipStartMs = selectedClipStartMs,
            trackDurationMs = selectedTrackDurationMs,
            isUploadingAudio = isUploadingAudio,
            onSelectDuration = { selectedDurationSeconds = it },
            onClipStartMsChange = { selectedClipStartMs = it },
            onTrackDurationDetected = { detected ->
                selectedTrackDurationMs = detected
                if (selectedClipStartMs > detected - 500) {
                    selectedClipStartMs = 0
                }
            },
            onDismiss = { showSongPickerSheet = false },
            onSelectOnlineTrack = { track, previewedTrackId ->
                if (selectedSongUrl != track.previewUrl && previewedTrackId != track.id) {
                    selectedClipStartMs = 0
                }
                selectedSongTitle = track.displayTitle.take(100)
                selectedSongUrl = track.previewUrl
                showSongPickerSheet = false
            },
            onSelectBuiltInTrack = { track ->
                selectedSongTitle = track.title
                selectedSongUrl = track.wireUrl
                selectedClipStartMs = 0
                selectedTrackDurationMs = 30_000
                showSongPickerSheet = false
            },
            onPickAudioFromPhone = {
                phoneAudioPicker.launch("audio/*")
            },
            onClearSong = {
                selectedSongTitle = null
                selectedSongUrl = null
                selectedClipStartMs = 0
                selectedTrackDurationMs = 30_000
                showSongPickerSheet = false
            }
        )
    }
}

private data class OnlineStatusTrack(
    val id: String,
    val trackName: String,
    val artistName: String,
    val artworkUrl100: String,
    val previewUrl: String
) {
    val displayTitle: String
        get() = if (artistName.isNotBlank()) "$trackName - $artistName" else trackName
}

private suspend fun fetchTrendingIndianSongs(query: String): Result<List<OnlineStatusTrack>> = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    val termParam = if (trimmed.isEmpty()) {
        "bollywood+hits"
    } else {
        URLEncoder.encode(trimmed, "UTF-8")
    }
    val urlStr = "https://itunes.apple.com/search?term=$termParam&country=IN&media=music&entity=song&limit=25"
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
        }
        val code = connection.responseCode
        if (code !in 200..299) {
            return@withContext Result.failure(IllegalStateException("Music service returned HTTP $code"))
        }
        val rawJson = connection.inputStream.bufferedReader().use { it.readText() }
        val resultsArray = JSONObject(rawJson).optJSONArray("results")
            ?: return@withContext Result.success(emptyList())
        val tracks = ArrayList<OnlineStatusTrack>(resultsArray.length())
        val seenPreviewUrls = HashSet<String>()
        for (i in 0 until resultsArray.length()) {
            val item = resultsArray.optJSONObject(i) ?: continue
            val trackName = item.optString("trackName").trim()
            val artistName = item.optString("artistName").trim()
            val artwork = item.optString("artworkUrl100").trim().replaceFirst("http://", "https://")
            val preview = item.optString("previewUrl").trim().replaceFirst("http://", "https://")
            if (trackName.isBlank() || !preview.startsWith("https://")) continue
            if (!seenPreviewUrls.add(preview)) continue
            val trackId = item.optLong("trackId", i.toLong()).toString()
            tracks.add(
                OnlineStatusTrack(
                    id = "${trackId}_$i",
                    trackName = trackName,
                    artistName = artistName,
                    artworkUrl100 = artwork,
                    previewUrl = preview
                )
            )
        }
        Result.success(tracks)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    } finally {
        runCatching { connection?.disconnect() }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusSongPickerBottomSheet(
    selectedSongUrl: String?,
    selectedDurationSeconds: Int,
    selectedClipStartMs: Int,
    trackDurationMs: Int,
    isUploadingAudio: Boolean,
    onSelectDuration: (Int) -> Unit,
    onClipStartMsChange: (Int) -> Unit,
    onTrackDurationDetected: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSelectOnlineTrack: (OnlineStatusTrack, String?) -> Unit,
    onSelectBuiltInTrack: (BuiltInStatusTrack) -> Unit,
    onPickAudioFromPhone: () -> Unit,
    onClearSong: () -> Unit
) {
    val ambientPlayer = remember { AmbientTrackPlayer() }
    var previewMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPreviewPrepared by remember { mutableStateOf(false) }
    var previewDurationMs by remember(trackDurationMs) {
        mutableIntStateOf(trackDurationMs.coerceAtLeast(15_000))
    }
    var previewingBuiltInId by remember { mutableStateOf<String?>(null) }
    var previewingOnlineId by remember { mutableStateOf<String?>(null) }
    var loadingOnlinePreviewId by remember { mutableStateOf<String?>(null) }
    val latestClipStartMs by rememberUpdatedState(selectedClipStartMs)

    var searchQuery by remember { mutableStateOf("") }
    var onlineTracks by remember { mutableStateOf<List<OnlineStatusTrack>>(emptyList()) }
    var isLoadingOnline by remember { mutableStateOf(true) }
    var onlineError by remember { mutableStateOf<String?>(null) }
    var reloadTrigger by remember { mutableIntStateOf(0) }

    fun stopAllPreviews() {
        ambientPlayer.stop()
        previewingBuiltInId = null
        loadingOnlinePreviewId = null
        previewingOnlineId = null
        isPreviewPrepared = false
        previewMediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        previewMediaPlayer = null
    }

    fun startOnlineUrlPreview(previewId: String, audioUrl: String, resetStartIfDifferent: Boolean) {
        if (resetStartIfDifferent) {
            onClipStartMsChange(0)
        }
        stopAllPreviews()
        loadingOnlinePreviewId = previewId
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(audioUrl)
                setOnPreparedListener { preparedMp ->
                    if (loadingOnlinePreviewId == previewId) {
                        loadingOnlinePreviewId = null
                        previewingOnlineId = previewId
                        isPreviewPrepared = true
                        val detectedDur = preparedMp.duration.takeIf { it > 0 } ?: 30_000
                        previewDurationMs = detectedDur
                        onTrackDurationDetected(detectedDur)
                        val targetStart = latestClipStartMs.coerceIn(0, (detectedDur - 500).coerceAtLeast(0))
                        if (targetStart > 0) {
                            runCatching { preparedMp.seekTo(targetStart) }
                        }
                        runCatching { preparedMp.start() }
                    } else {
                        runCatching { preparedMp.release() }
                    }
                }
                setOnCompletionListener {
                    if (previewingOnlineId == previewId) {
                        previewingOnlineId = null
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (loadingOnlinePreviewId == previewId || previewingOnlineId == previewId) {
                        loadingOnlinePreviewId = null
                        previewingOnlineId = null
                        isPreviewPrepared = false
                    }
                    true
                }
                prepareAsync()
            }
            previewMediaPlayer = mp
        } catch (_: Throwable) {
            stopAllPreviews()
        }
    }

    fun toggleOnlineTrackPreview(track: OnlineStatusTrack) {
        if (previewingOnlineId == track.id || loadingOnlinePreviewId == track.id) {
            stopAllPreviews()
            return
        }
        startOnlineUrlPreview(
            previewId = track.id,
            audioUrl = track.previewUrl,
            resetStartIfDifferent = selectedSongUrl != track.previewUrl
        )
    }

    DisposableEffect(Unit) {
        onDispose { stopAllPreviews() }
    }

    LaunchedEffect(searchQuery, reloadTrigger) {
        val trimmed = searchQuery.trim()
        if (trimmed.isNotEmpty()) {
            delay(320L)
        }
        isLoadingOnline = true
        onlineError = null
        val res = fetchTrendingIndianSongs(trimmed)
        res.onSuccess { list ->
            onlineTracks = list
            isLoadingOnline = false
        }.onFailure { err ->
            onlineError = err.localizedMessage ?: "Unable to reach music catalog"
            isLoadingOnline = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            stopAllPreviews()
            onDismiss()
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Add Music to Status",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!selectedSongUrl.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            stopAllPreviews()
                            onClearSong()
                        },
                        modifier = Modifier.testTag("clear_status_song_button")
                    ) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Pick Audio from Phone (always pinned at the top)
            Surface(
                onClick = {
                    stopAllPreviews()
                    onPickAudioFromPhone()
                },
                enabled = !isUploadingAudio,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("pick_phone_audio_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isUploadingAudio) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isUploadingAudio) "Uploading audio..." else "Pick Audio from Phone",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Select an MP3, M4A, or audio clip from your device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Duration Selector Pills (15s, 30s, 45s, 60s) inside Add Music sheet
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Status Duration",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    STATUS_SONG_DURATIONS.forEach { sec ->
                        val isDurSelected = selectedDurationSeconds == sec
                        Surface(
                            onClick = { onSelectDuration(sec) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isDurSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isDurSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.testTag("status_duration_${sec}s")
                        ) {
                            Text(
                                text = "${sec}s",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isDurSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isDurSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Clip Start-Time Slider (0s to track length; seeks MediaPlayer live)
            val sliderMaxMs = previewDurationMs.coerceAtLeast(15_000)
            val sliderMaxSeekMs = (sliderMaxMs - 500).coerceAtLeast(1_000)
            val clampedClipStartMs = selectedClipStartMs.coerceIn(0, sliderMaxSeekMs)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Clip Start Time",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatClipTimeLabel(clampedClipStartMs)} / ${formatClipTimeLabel(sliderMaxMs)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = clampedClipStartMs.toFloat(),
                    onValueChange = { rawValue ->
                        val targetMs = rawValue.toInt().coerceIn(0, sliderMaxSeekMs)
                        onClipStartMsChange(targetMs)
                        val mp = previewMediaPlayer
                        if (mp != null && isPreviewPrepared) {
                            runCatching { mp.seekTo(targetMs) }
                        }
                    },
                    onValueChangeFinished = {
                        val mp = previewMediaPlayer
                        val currentUrl = selectedSongUrl?.trim().orEmpty()
                        if (mp == null && currentUrl.startsWith("https://") && loadingOnlinePreviewId == null) {
                            startOnlineUrlPreview(
                                previewId = "selected_clip_preview",
                                audioUrl = currentUrl,
                                resetStartIfDifferent = false
                            )
                        }
                    },
                    valueRange = 0f..sliderMaxSeekMs.toFloat(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_song_clip_start_slider")
                )
            }

            // Search Bar for Bollywood, Hindi & Punjabi songs
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search Bollywood, Hindi, Punjabi songs...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search songs",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_song_search_input")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "trending_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (searchQuery.trim().isEmpty()) {
                                "Trending Bollywood & Indian Hits"
                            } else {
                                "Search Results"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isLoadingOnline) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (isLoadingOnline && onlineTracks.isEmpty()) {
                    item(key = "online_loading_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Loading Bollywood & Indian hits...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (onlineTracks.isEmpty()) {
                    item(key = "online_empty_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (onlineError != null) {
                                        "Offline mode — use Built-in Study & Chill tracks below."
                                    } else {
                                        "No matching songs found. Try another title or artist."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (onlineError != null) {
                                    TextButton(onClick = { reloadTrigger++ }) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(onlineTracks, key = { "online_${it.id}" }) { track ->
                        val isSelected = selectedSongUrl == track.previewUrl
                        val isPreviewing = previewingOnlineId == track.id
                        val isPreparing = loadingOnlinePreviewId == track.id
                        Surface(
                            onClick = {
                                val currentPreviewId = previewingOnlineId ?: loadingOnlinePreviewId
                                stopAllPreviews()
                                onSelectOnlineTrack(track, currentPreviewId)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("online_status_track_${track.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (track.artworkUrl100.isNotBlank()) {
                                        AsyncImage(
                                            model = track.artworkUrl100,
                                            contentDescription = track.trackName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.trackName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artistName.ifBlank { "Bollywood / Indian Hit" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected song",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { toggleOnlineTrackPreview(track) },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isPreviewing || isPreparing) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                ) {
                                    if (isPreparing) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isPreviewing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPreviewing) "Pause preview" else "Play preview",
                                            tint = if (isPreviewing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "builtin_fallback_header") {
                    Text(
                        text = "Built-in Study & Chill Tracks (Offline)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(BUILT_IN_STATUS_TRACKS, key = { "builtin_${it.id}" }) { track ->
                    val isSelected = selectedSongUrl == track.wireUrl
                    val isPreviewing = previewingBuiltInId == track.id
                    Surface(
                        onClick = {
                            stopAllPreviews()
                            onSelectBuiltInTrack(track)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("status_track_${track.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isPreviewing) {
                                        stopAllPreviews()
                                    } else {
                                        stopAllPreviews()
                                        ambientPlayer.start(track)
                                        previewingBuiltInId = track.id
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isPreviewing) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                            ) {
                                Icon(
                                    imageVector = if (isPreviewing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPreviewing) "Stop preview" else "Preview track",
                                    tint = if (isPreviewing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected track",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoryViewerOverlay(
    group: AuthorStatusGroup,
    currentUserId: String?,
    nowMs: Long,
    reelsRepository: ReelsRepository,
    friends: List<PublicUserDirectory>,
    onDismiss: () -> Unit,
    onMarkViewed: (UserStatusDoc) -> Unit,
    onRecordStatusScreenshot: (UserStatusDoc) -> Unit,
    onDeleteStatus: (UserStatusDoc) -> Unit,
    onReplyToStatus: (UserStatusDoc, String) -> Unit,
    onNextAuthor: () -> Unit,
    onPrevAuthor: () -> Unit,
    initialStatusId: String? = null,
    initialShowViewersSheet: Boolean = false,
    onConsumedDeepLinkArgs: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val viewerScope = rememberCoroutineScope()
    var currentIndex by remember(group.authorUid) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, (group.statuses.size - 1).coerceAtLeast(0))
    val activeStatus = group.statuses.getOrNull(safeIndex) ?: return
    val isOwnStatus = currentUserId != null && activeStatus.authorUid == currentUserId

    var isPaused by remember { mutableStateOf(false) }
    var isHoldingStory by remember { mutableStateOf(false) }
    var isDraggingDown by remember { mutableStateOf(false) }
    var isDismissingDown by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var progress by remember(activeStatus.id) { mutableFloatStateOf(0f) }
    var replyText by remember(activeStatus.id) { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showViewersSheet by remember(activeStatus.id) { mutableStateOf(false) }
    var showMoreMenu by remember(activeStatus.id) { mutableStateOf(false) }
    var statusPrivacyPref by remember(currentUserId) {
        mutableStateOf(loadStatusPrivacyPreference(context, currentUserId))
    }
    var showPrivacySheetFromTray by remember { mutableStateOf(false) }

    LaunchedEffect(initialStatusId, initialShowViewersSheet, group.statuses) {
        if (initialStatusId != null || initialShowViewersSheet) {
            if (!initialStatusId.isNullOrBlank()) {
                val targetIdx = group.statuses.indexOfFirst { it.id == initialStatusId }
                if (targetIdx >= 0) {
                    currentIndex = targetIdx
                }
            }
            val targetStatus = group.statuses.firstOrNull { it.id == initialStatusId } ?: activeStatus
            if (initialShowViewersSheet && currentUserId != null && targetStatus.authorUid == currentUserId) {
                showViewersSheet = true
            }
            onConsumedDeepLinkArgs()
        }
    }

    val statusViewersFlow = remember(activeStatus.id, activeStatus.viewerUids, isOwnStatus) {
        if (isOwnStatus) {
            reelsRepository.observeStatusViewers(
                statusId = activeStatus.id,
                fallbackViewerUids = activeStatus.viewerUids
            )
        } else {
            flowOf(emptyList())
        }
    }
    val statusViewers by statusViewersFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val likesFlow = remember(activeStatus.id) {
        observeStoryLikesInFirestore(context, activeStatus.id)
    }
    val likesState by likesFlow.collectAsStateWithLifecycle(initialValue = StoryLikesState())
    var optimisticLiked by remember(activeStatus.id) { mutableStateOf<Boolean?>(null) }
    val serverIsLiked = currentUserId != null && currentUserId in likesState.likedByUids
    val isStoryLiked = optimisticLiked ?: serverIsLiked
    LaunchedEffect(serverIsLiked) {
        if (optimisticLiked == serverIsLiked) {
            optimisticLiked = null
        }
    }

    var heartBurstNonce by remember(activeStatus.id) { mutableIntStateOf(0) }
    val burstScale = remember { Animatable(0f) }
    val burstAlpha = remember { Animatable(0f) }
    LaunchedEffect(heartBurstNonce) {
        if (heartBurstNonce > 0) {
            burstScale.snapTo(0.45f)
            burstAlpha.snapTo(1f)
            launch {
                burstScale.animateTo(
                    targetValue = 1.24f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                delay(260L)
                burstAlpha.animateTo(0f, tween(260))
            }
        }
    }

    val performStoryLike: (Boolean, Boolean) -> Unit = { forceLikeOnly, showBurst ->
        if (!isOwnStatus) {
            if (currentUserId.isNullOrBlank()) {
                android.widget.Toast.makeText(
                    context,
                    "Sign in to like stories.",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            } else {
                val nextLiked = if (forceLikeOnly) true else !isStoryLiked
                optimisticLiked = nextLiked
                if (showBurst || nextLiked) {
                    heartBurstNonce += 1
                }
                val previewSnippet = when {
                    activeStatus.text.isNotBlank() -> activeStatus.text.trim().take(120)
                    !activeStatus.overlayText.isNullOrBlank() -> activeStatus.overlayText.trim().take(120)
                    activeStatus.resolvedType() == StatusType.VIDEO -> "Liked your video story"
                    activeStatus.resolvedType() == StatusType.IMAGE -> "Liked your photo story"
                    else -> "Liked your story"
                }
                viewerScope.launch {
                    val res = toggleStoryLikeInFirestore(
                        context = context,
                        statusId = activeStatus.id,
                        storyPreviewText = previewSnippet,
                        forceLikeOnly = forceLikeOnly
                    )
                    res.onSuccess {
                        optimisticLiked = null
                    }.onFailure { err ->
                        optimisticLiked = null
                        android.widget.Toast.makeText(
                            context,
                            err.localizedMessage ?: "Unable to update story like.",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    val mergedViewers = remember(statusViewers, likesState.likesByUid) {
        val viewerUids = statusViewers.mapTo(HashSet()) { it.viewerUid }
        val likerOnlyRecords = likesState.likesByUid.values
            .filter { it.uid.isNotBlank() && it.uid !in viewerUids }
            .map { like ->
                StatusViewerRecord(
                    viewerUid = like.uid,
                    displayName = like.name,
                    photoUrl = like.avatar,
                    viewedAt = like.likedAt
                )
            }
        (statusViewers + likerOnlyRecords).sortedByDescending {
            it.viewedAt?.toDate()?.time ?: 0L
        }
    }
    val resolvedViewerCount = maxOf(activeStatus.viewerUids.size, mergedViewers.size)

    val exoPlayer = remember(context) {
        val appContext = context.applicationContext
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(10_000)
        ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(appContext, httpFactory)))
            .build()
    }

    val ambientSongPlayer = remember { AmbientTrackPlayer() }
    var storyMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isStorySongPrepared by remember { mutableStateOf(false) }

    val activeAudioUrl = remember(activeStatus.id, activeStatus.songUrl) {
        activeStatus.effectiveAudioUrl().orEmpty()
    }
    val activeSongTitle = remember(activeStatus.id, activeStatus.songTitle) {
        activeStatus.effectiveSongTitle()
    }
    val customDurationSec = remember(activeStatus.id, activeStatus.fontStyle) {
        activeStatus.effectiveDurationSeconds() ?: parseStatusDurationSeconds(activeStatus.fontStyle)
    }
    val customClipStartMs = remember(activeStatus.id, activeStatus.fontStyle) {
        parseStatusClipStartMs(activeStatus.fontStyle)
    }

    val effectivelyPaused = isPaused || isHoldingStory || isDraggingDown || isDismissingDown || showDeleteConfirm || showViewersSheet || showMoreMenu
    val latestViewerPaused by rememberUpdatedState(effectivelyPaused)
    val latestViewerMuted by rememberUpdatedState(isMuted)

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    LaunchedEffect(activeStatus.id) {
        if (!isOwnStatus) {
            onMarkViewed(activeStatus)
        }
    }

    // Track viewer screenshot in Firestore if a non-owner screenshots this status
    LaunchedEffect(activeStatus.id, isOwnStatus) {
        if (isOwnStatus) return@LaunchedEffect
        StudyVerseScreenshotEventBus.events.collect {
            if (StudyVerseScreenshotEventBus.isScreenshotAlertsEnabled(context)) {
                onRecordStatusScreenshot(activeStatus)
            }
        }
    }

    LaunchedEffect(activeStatus.id, activeStatus.mediaUrl, customDurationSec) {
        if (activeStatus.resolvedType() == StatusType.VIDEO && !activeStatus.mediaUrl.isNullOrBlank()) {
            exoPlayer.repeatMode = if (customDurationSec != null) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            exoPlayer.setMediaItem(MediaItem.fromUri(activeStatus.mediaUrl))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            exoPlayer.play()
        } else {
            exoPlayer.pause()
            exoPlayer.clearMediaItems()
        }
    }

    // Prepare & play attached background song via MediaPlayer with USAGE_MEDIA + prepareAsync()
    DisposableEffect(activeStatus.id, activeAudioUrl) {
        ambientSongPlayer.stop()
        isStorySongPrepared = false
        var mp: MediaPlayer? = null
        if (activeAudioUrl.startsWith("builtin:")) {
            builtInTrackForUrl(activeAudioUrl)?.let { track ->
                ambientSongPlayer.start(track)
                ambientSongPlayer.setPaused(latestViewerPaused)
                ambientSongPlayer.setMuted(latestViewerMuted)
            }
            storyMediaPlayer = null
        } else if (activeAudioUrl.isNotBlank()) {
            try {
                val created = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    isLooping = true
                    setDataSource(activeAudioUrl)
                    setOnPreparedListener { prepared ->
                        if (storyMediaPlayer === prepared) {
                            isStorySongPrepared = true
                            val vol = if (latestViewerMuted) 0f else 0.9f
                            prepared.setVolume(vol, vol)
                            val dur = prepared.duration
                            if (customClipStartMs > 0 && dur > 500) {
                                val target = customClipStartMs.coerceIn(0, (dur - 500).coerceAtLeast(0))
                                runCatching { prepared.seekTo(target) }
                            }
                            if (!latestViewerPaused) {
                                runCatching { prepared.start() }
                            }
                        } else {
                            runCatching { prepared.release() }
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        isStorySongPrepared = false
                        true
                    }
                    prepareAsync()
                }
                mp = created
                storyMediaPlayer = created
            } catch (_: Throwable) {
                runCatching { mp?.release() }
                mp = null
                storyMediaPlayer = null
            }
        } else {
            storyMediaPlayer = null
        }
        onDispose {
            ambientSongPlayer.stop()
            isStorySongPrepared = false
            if (storyMediaPlayer === mp) {
                storyMediaPlayer = null
            }
            mp?.let { player ->
                runCatching { if (player.isPlaying) player.stop() }
                runCatching { player.reset() }
                runCatching { player.release() }
            }
        }
    }

    LaunchedEffect(effectivelyPaused, activeStatus.id, isStorySongPrepared) {
        if (activeStatus.resolvedType() == StatusType.VIDEO) {
            if (effectivelyPaused) exoPlayer.pause() else exoPlayer.play()
        }
        ambientSongPlayer.setPaused(effectivelyPaused)
        val mp = storyMediaPlayer
        if (mp != null && isStorySongPrepared) {
            runCatching {
                if (effectivelyPaused) {
                    if (mp.isPlaying) mp.pause()
                } else if (!mp.isPlaying) {
                    mp.start()
                }
            }
        }
    }

    LaunchedEffect(isMuted, isStorySongPrepared) {
        exoPlayer.volume = if (isMuted) 0f else 1f
        ambientSongPlayer.setMuted(isMuted)
        val mp = storyMediaPlayer
        if (mp != null && isStorySongPrepared) {
            val vol = if (isMuted) 0f else 0.9f
            runCatching { mp.setVolume(vol, vol) }
        }
    }

    val activeFilter = remember(activeStatus.filterName) {
        StatusFilterPreset.fromName(activeStatus.filterName)
    }
    val activeFontStyle = remember(activeStatus.fontStyle) {
        StatusFontStyle.fromName(activeStatus.fontStyle)
    }

    // Animated progress auto-advance (honors selected song duration 15s/30s/45s/60s)
    LaunchedEffect(activeStatus.id, effectivelyPaused, customDurationSec, activeAudioUrl) {
        if (effectivelyPaused) return@LaunchedEffect
        val durationMs = when {
            customDurationSec != null -> customDurationSec.toLong() * 1000L
            activeStatus.resolvedType() == StatusType.VIDEO -> 15_000L
            activeAudioUrl.isNotBlank() -> 30_000L
            else -> 6_000L
        }
        val stepMs = 50L
        while (progress < 1f) {
            delay(stepMs)
            if (activeStatus.resolvedType() == StatusType.VIDEO && customDurationSec == null && exoPlayer.duration > 0L) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(1_000L)
                progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                    progress = 1f
                }
            } else {
                progress = (progress + stepMs.toFloat() / durationMs.toFloat()).coerceAtMost(1f)
            }
        }
        if (safeIndex + 1 < group.statuses.size) {
            currentIndex = safeIndex + 1
        } else {
            onNextAuthor()
        }
    }

    BackHandler(onBack = onDismiss)
    val swipeUpThresholdPx = with(density) { 36.dp.toPx() }
    val dismissDragThresholdPx = with(density) { 120.dp.toPx() }
    val verticalDragOffsetAnim = remember { Animatable(0f) }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
    ) {
        val dismissMaxTravelPx = with(density) { maxHeight.toPx().coerceAtLeast(1_200f) }
        val dragFraction = (verticalDragOffsetAnim.value / (dismissDragThresholdPx * 2.2f)).coerceIn(0f, 1f)
        val backdropAlpha = (1f - dragFraction * 0.65f).coerceIn(0.18f, 1f)
        val cardScale = (1f - dragFraction * 0.10f).coerceIn(0.88f, 1f)

        val finishVerticalDrag: (Float) -> Unit = { cumulativeY ->
            val currentY = verticalDragOffsetAnim.value
            if (currentY >= dismissDragThresholdPx) {
                isDraggingDown = false
                isDismissingDown = true
                viewerScope.launch {
                    verticalDragOffsetAnim.animateTo(
                        targetValue = dismissMaxTravelPx,
                        animationSpec = tween(200)
                    )
                    onDismiss()
                }
            } else {
                isDraggingDown = false
                if (currentY > 0f) {
                    viewerScope.launch {
                        verticalDragOffsetAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                } else if (isOwnStatus && cumulativeY < -swipeUpThresholdPx) {
                    showViewersSheet = true
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0E14).copy(alpha = backdropAlpha))
        )

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = verticalDragOffsetAnim.value
                    scaleX = cardScale
                    scaleY = cardScale
                    if (verticalDragOffsetAnim.value > 2f) {
                        shape = RoundedCornerShape(24.dp)
                        clip = true
                    }
                },
            color = Color(0xFF0B0E14)
        ) {
        Scaffold(
            containerColor = Color(0xFF0B0E14),
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            bottomBar = {
                AnimatedVisibility(
                    visible = !isHoldingStory && !isDraggingDown,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(150))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                )
                            )
                            .pointerInput(activeStatus.id, isOwnStatus) {
                                var cumulativeDragY = 0f
                                detectVerticalDragGestures(
                                    onDragStart = { cumulativeDragY = 0f },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        cumulativeDragY += dragAmount
                                        if (cumulativeDragY > 0f || verticalDragOffsetAnim.value > 0f) {
                                            isDraggingDown = true
                                            val nextY = (verticalDragOffsetAnim.value + dragAmount).coerceAtLeast(0f)
                                            viewerScope.launch { verticalDragOffsetAnim.snapTo(nextY) }
                                        }
                                    },
                                    onDragEnd = {
                                        finishVerticalDrag(cumulativeDragY)
                                        cumulativeDragY = 0f
                                    },
                                    onDragCancel = {
                                        isDraggingDown = false
                                        cumulativeDragY = 0f
                                        if (verticalDragOffsetAnim.value > 0f) {
                                            viewerScope.launch {
                                                verticalDragOffsetAnim.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeStatus.resolvedType() != StatusType.TEXT && activeStatus.text.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = activeStatus.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }

                        if (isOwnStatus) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { showViewersSheet = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("story_views_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = "See story viewers",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "$resolvedViewerCount ${if (resolvedViewerCount == 1) "view" else "views"}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White
                                        )
                                        if (likesState.likedByUids.isNotEmpty()) {
                                            Icon(
                                                imageVector = Icons.Rounded.Favorite,
                                                contentDescription = "Likes count",
                                                tint = Color(0xFFFF3B6B),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "${likesState.likedByUids.size}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFFFF8FAB)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = "Swipe up for viewers",
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it },
                                    placeholder = { Text("Reply to ${group.authorName}...", color = Color.White.copy(alpha = 0.7f)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = Color.White.copy(alpha = 0.7f),
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                                        focusedContainerColor = Color.Black.copy(alpha = 0.4f),
                                        unfocusedContainerColor = Color.Black.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("status_reply_input")
                                )
                                val likeButtonScale by animateFloatAsState(
                                    targetValue = if (isStoryLiked) 1.12f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "story_like_button_scale"
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (isStoryLiked) Color(0xFFFF2D55).copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.42f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isStoryLiked) Color(0xFFFF3B6B) else Color.White.copy(alpha = 0.32f)
                                    )
                                ) {
                                    IconButton(
                                        onClick = {
                                            performStoryLike(false, !isStoryLiked)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("story_like_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isStoryLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = if (isStoryLiked) "Unlike story" else "Like story",
                                            tint = if (isStoryLiked) Color(0xFFFF3B6B) else Color.White,
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = likeButtonScale
                                                scaleY = likeButtonScale
                                            }
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    IconButton(
                                        onClick = {
                                            val trimmed = replyText.trim()
                                            if (trimmed.isNotEmpty()) {
                                                onReplyToStatus(activeStatus, trimmed)
                                                replyText = ""
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("status_reply_send_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send status reply",
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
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
                    .background(Color(0xFF070B16))
                    .padding(innerPadding)
            ) {
                // Content Canvas
                when (activeStatus.resolvedType()) {
                    StatusType.TEXT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(paletteForHex(activeStatus.backgroundColorHex)))
                                .padding(horizontal = 28.dp, vertical = 72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeStatus.text,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = activeFontStyle.fontFamily,
                                    fontWeight = activeFontStyle.fontWeight,
                                    fontStyle = activeFontStyle.fontStyle
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    StatusType.IMAGE -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = activeStatus.mediaUrl,
                                contentDescription = activeStatus.text.ifBlank { "Photo status" },
                                contentScale = ContentScale.Fit,
                                colorFilter = activeFilter.toColorFilter(),
                                modifier = Modifier.fillMaxSize()
                            )
                            if (!activeStatus.overlayText.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.Black.copy(alpha = 0.56f),
                                    modifier = Modifier.padding(horizontal = 28.dp)
                                ) {
                                    Text(
                                        text = activeStatus.overlayText,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                    StatusType.VIDEO -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    (LayoutInflater.from(ctx).inflate(R.layout.reel_texture_player_view, null, false) as PlayerView).apply {
                                        keepScreenOn = true
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    }
                                },
                                update = { pv -> if (pv.player !== exoPlayer) pv.player = exoPlayer },
                                onRelease = { pv -> pv.player = null },
                                modifier = Modifier.fillMaxSize()
                            )
                            if (activeFilter.videoGradeColor != Color.Transparent) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(activeFilter.videoGradeColor)
                                )
                            }
                            if (!activeStatus.overlayText.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.Black.copy(alpha = 0.56f),
                                    modifier = Modifier.padding(horizontal = 28.dp)
                                ) {
                                    Text(
                                        text = activeStatus.overlayText,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Left/Right tap navigation, double-tap to like, swipe-up viewers (owner), + smooth swipe-down dismiss
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2f)
                        .padding(top = 96.dp, bottom = 16.dp)
                        .pointerInput(activeStatus.id, isOwnStatus) {
                            var cumulativeDragY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { cumulativeDragY = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    cumulativeDragY += dragAmount
                                    if (cumulativeDragY > 0f || verticalDragOffsetAnim.value > 0f) {
                                        isDraggingDown = true
                                        val nextY = (verticalDragOffsetAnim.value + dragAmount).coerceAtLeast(0f)
                                        viewerScope.launch { verticalDragOffsetAnim.snapTo(nextY) }
                                    }
                                },
                                onDragEnd = {
                                    finishVerticalDrag(cumulativeDragY)
                                    cumulativeDragY = 0f
                                },
                                onDragCancel = {
                                    isDraggingDown = false
                                    cumulativeDragY = 0f
                                    if (verticalDragOffsetAnim.value > 0f) {
                                        viewerScope.launch {
                                            verticalDragOffsetAnim.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                            )
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.32f)
                            .fillMaxHeight()
                            .pointerInput(activeStatus.id, isOwnStatus) {
                                detectTapGestures(
                                    onTap = {
                                        if (safeIndex > 0) {
                                            currentIndex = safeIndex - 1
                                        } else {
                                            onPrevAuthor()
                                        }
                                    },
                                    onDoubleTap = if (!isOwnStatus) {
                                        { performStoryLike(true, true) }
                                    } else null,
                                    onPress = {
                                        isHoldingStory = true
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            isHoldingStory = false
                                        }
                                    }
                                )
                            }
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.68f)
                            .fillMaxHeight()
                            .pointerInput(activeStatus.id, isOwnStatus) {
                                detectTapGestures(
                                    onTap = {
                                        if (safeIndex + 1 < group.statuses.size) {
                                            currentIndex = safeIndex + 1
                                        } else {
                                            onNextAuthor()
                                        }
                                    },
                                    onDoubleTap = if (!isOwnStatus) {
                                        { performStoryLike(true, true) }
                                    } else null,
                                    onPress = {
                                        isHoldingStory = true
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            isHoldingStory = false
                                        }
                                    }
                                )
                            }
                    )
                }

                // Double-tap / Like heart burst animation overlay
                if (burstAlpha.value > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(8f),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF3B6B),
                            modifier = Modifier
                                .size(104.dp)
                                .graphicsLayer {
                                    scaleX = burstScale.value
                                    scaleY = burstScale.value
                                    alpha = burstAlpha.value
                                }
                        )
                    }
                }

                // Top Segmented Progress Bar + Author Header
                AnimatedVisibility(
                    visible = !isHoldingStory && !isDraggingDown,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(10f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        group.statuses.forEachIndexed { idx, _ ->
                            val segProgress = when {
                                idx < safeIndex -> 1f
                                idx == safeIndex -> progress
                                else -> 0f
                            }
                            LinearProgressIndicator(
                                progress = { segProgress },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.3f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!group.authorPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = group.authorPhotoUrl,
                                    contentDescription = group.authorName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = group.authorName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(2.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isOwnStatus) "My Status" else group.authorName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatRelativeTime(activeStatus.createdAt?.toDate()?.time, nowMs)} • ${formatExpiryRemaining(activeStatus.expiresAt?.toDate()?.time, nowMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        if (activeStatus.resolvedType() == StatusType.VIDEO || activeAudioUrl.isNotBlank()) {
                            IconButton(onClick = { isMuted = !isMuted }) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute" else "Mute",
                                    tint = Color.White
                                )
                            }
                        }

                        IconButton(onClick = { isPaused = !isPaused }) {
                            Icon(
                                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (isPaused) "Resume" else "Pause",
                                tint = Color.White
                            )
                        }

                        if (isOwnStatus) {
                            Box {
                                IconButton(
                                    onClick = { showMoreMenu = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("story_viewer_more_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Status options",
                                        tint = Color.White
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Friend Privacy",
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            showPrivacySheetFromTray = true
                                        },
                                        modifier = Modifier.testTag("story_viewer_menu_friend_privacy")
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Delete Status",
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            showDeleteConfirm = true
                                        },
                                        modifier = Modifier.testTag("story_viewer_menu_delete_status")
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("story_viewer_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close story viewer",
                                tint = Color.White
                            )
                        }
                    }

                    // Floating Song Pill if a song is attached to this status
                    if (!activeSongTitle.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.52f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier.testTag("story_viewer_song_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = "Playing song",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = activeSongTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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

    if (showViewersSheet && isOwnStatus) {
        ModalBottomSheet(
            onDismissRequest = { showViewersSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Viewed by $resolvedViewerCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (likesState.likedByUids.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFFFF2D55).copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "Likes",
                                        tint = Color(0xFFFF2D55),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${likesState.likedByUids.size}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFFF2D55)
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                showViewersSheet = false
                                showDeleteConfirm = true
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Status",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        IconButton(
                            onClick = { showViewersSheet = false },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("story_viewers_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close viewers list"
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                if (mergedViewers.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No viewers yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Friends who open your 24h status will appear here in real time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((mergedViewers.size * 68).coerceIn(80, 340).dp)
                            .testTag("story_viewers_list"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(mergedViewers, key = { it.viewerUid }) { viewer ->
                            val viewerLiked = viewer.viewerUid in likesState.likedByUids ||
                                likesState.likesByUid.containsKey(viewer.viewerUid)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!viewer.photoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = viewer.photoUrl,
                                            contentDescription = viewer.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = viewer.displayName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = viewer.displayName,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subtitleParts = buildList {
                                        if (!viewer.username.isNullOrBlank()) add("@${viewer.username}")
                                        val timeLabel = viewer.viewedAt?.toDate()?.time?.let {
                                            formatRelativeTime(it, nowMs)
                                        }
                                        if (!timeLabel.isNullOrBlank()) add("Viewed $timeLabel")
                                    }
                                    if (subtitleParts.isNotEmpty()) {
                                        Text(
                                            text = subtitleParts.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (viewer.tookScreenshot) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.testTag("story_viewer_screenshot_badge_${viewer.viewerUid}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoCamera,
                                                contentDescription = "Took screenshot",
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Screenshot",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }

                                if (viewerLiked) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFFF2D55).copy(alpha = 0.14f),
                                        modifier = Modifier.testTag("story_viewer_liked_badge_${viewer.viewerUid}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = "Liked your story",
                                            tint = Color(0xFFFF2D55),
                                            modifier = Modifier
                                                .padding(7.dp)
                                                .size(17.dp)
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

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this status?") },
            text = { Text("This status update will be permanently removed for everyone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteStatus(activeStatus)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPrivacySheetFromTray) {
        StatusPrivacyBottomSheet(
            initialPreference = statusPrivacyPref,
            friends = friends,
            onDismiss = { showPrivacySheetFromTray = false },
            onSave = { updatedPref ->
                statusPrivacyPref = updatedPref
                saveStatusPrivacyPreference(context, currentUserId, updatedPref)
                showPrivacySheetFromTray = false
            }
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateChannelBottomSheet(
    initialCategory: ChannelCategory,
    onDismiss: () -> Unit,
    onCreateChannel: (
        name: String,
        description: String,
        category: ChannelCategory,
        iconEmoji: String,
        coverColorHex: String,
        coverImageUrl: String?,
        isPrivate: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedEmoji by remember { mutableStateOf(CHANNEL_EMOJIS.first()) }
    var selectedPalette by remember { mutableStateOf(STATUS_PALETTES.first()) }
    var coverImageUrl by remember { mutableStateOf<String?>(null) }
    var isPrivate by remember { mutableStateOf(false) }
    var isUploadingCover by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            when (val validation = MediaValidationHelper.validateUri(context, uri, ChatMediaKind.IMAGE)) {
                is MediaValidationResult.Invalid -> errorMessage = validation.reason
                is MediaValidationResult.Valid -> {
                    scope.launch {
                        isUploadingCover = true
                        errorMessage = null
                        when (val upload = CloudinaryMediaUploader.uploadAttachment(context, validation.attachment, "studyverse_channels")) {
                            is MediaUploadResult.Success -> coverImageUrl = upload.secureUrl
                            is MediaUploadResult.NotConfigured -> errorMessage = upload.message
                            is MediaUploadResult.Failure -> errorMessage = upload.message
                        }
                        isUploadingCover = false
                    }
                }
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Create Group / Channel",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Icon + Name Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(selectedPalette.colors))
                        .clickable {
                            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (!coverImageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = coverImageUrl,
                            contentDescription = "Channel cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(selectedEmoji, style = MaterialTheme.typography.headlineSmall)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Channel or Group Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_channel_name_input")
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 300) description = it },
                label = { Text("Description (topics, rules, vibe)") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_channel_desc_input")
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ChannelCategory.creatableEntries, key = { it.wireValue }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            Text(
                text = "Icon & Cover Style",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CHANNEL_EMOJIS) { emoji ->
                    val isSelected = emoji == selectedEmoji && coverImageUrl == null
                    Surface(
                        onClick = {
                            selectedEmoji = emoji
                            coverImageUrl = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Text(
                            text = emoji,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    STATUS_PALETTES.forEach { palette ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(palette.colors))
                                .border(
                                    width = if (palette == selectedPalette) 2.5.dp else 1.dp,
                                    color = if (palette == selectedPalette) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedPalette = palette }
                        )
                    }
                }
                TextButton(
                    onClick = {
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isUploadingCover
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isUploadingCover) "Uploading..." else "Cover Photo")
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPrivate) "Private Group" else "Public Channel",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isPrivate) {
                                "Only members can view and share posts"
                            } else {
                                "Anyone on StudyVerse can discover & follow"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isPrivate,
                        onCheckedChange = { isPrivate = it }
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            GradientPrimaryButton(
                text = "Create Channel",
                isLoading = isUploadingCover,
                onClick = {
                    if (name.trim().length < 2) {
                        errorMessage = "Enter a channel or group name (at least 2 characters)."
                    } else {
                        onCreateChannel(
                            name.trim(),
                            description.trim(),
                            selectedCategory,
                            selectedEmoji,
                            selectedPalette.hex,
                            coverImageUrl,
                            isPrivate
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_create_channel_button")
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ChannelDetailOverlay(
    channel: StudyChannelDoc,
    reelsRepository: ReelsRepository,
    currentUserId: String?,
    currentUserName: String,
    currentUserPhotoUrl: String?,
    nowMs: Long,
    onOpenAuth: () -> Unit,
    onDismiss: () -> Unit,
    onChannelDeleted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val postsFlow = remember(reelsRepository, channel.id, currentUserId) {
        reelsRepository.observeChannelPosts(channel.id, currentUserId)
    }
    val posts by postsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val isMember = currentUserId != null && currentUserId in channel.memberUids
    val isCreator = currentUserId != null && currentUserId == channel.creatorUid

    var composerType by remember { mutableStateOf(ChannelPostType.TEXT) }
    var composerText by remember { mutableStateOf("") }
    var attachedMediaUrl by remember { mutableStateOf<String?>(null) }
    var isUploading by remember { mutableStateOf(false) }
    var isPosting by remember { mutableStateOf(false) }
    var showDeleteChannelConfirm by remember { mutableStateOf(false) }
    var playingVideoUrl by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            when (val validation = MediaValidationHelper.validateUri(context, uri, ChatMediaKind.IMAGE)) {
                is MediaValidationResult.Invalid -> scope.launch { snackbarHostState.showSnackbar(validation.reason) }
                is MediaValidationResult.Valid -> {
                    scope.launch {
                        isUploading = true
                        when (val upload = CloudinaryMediaUploader.uploadAttachment(context, validation.attachment, "studyverse_channel_posts")) {
                            is MediaUploadResult.Success -> {
                                composerType = ChannelPostType.IMAGE
                                attachedMediaUrl = upload.secureUrl
                            }
                            is MediaUploadResult.NotConfigured -> snackbarHostState.showSnackbar(upload.message)
                            is MediaUploadResult.Failure -> snackbarHostState.showSnackbar(upload.message)
                        }
                        isUploading = false
                    }
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            when (val validation = MediaValidationHelper.validateUri(context, uri, ChatMediaKind.VIDEO)) {
                is MediaValidationResult.Invalid -> scope.launch { snackbarHostState.showSnackbar(validation.reason) }
                is MediaValidationResult.Valid -> {
                    scope.launch {
                        isUploading = true
                        when (val upload = CloudinaryMediaUploader.uploadAttachment(context, validation.attachment, "studyverse_channel_posts")) {
                            is MediaUploadResult.Success -> {
                                composerType = ChannelPostType.VIDEO
                                attachedMediaUrl = upload.secureUrl
                            }
                            is MediaUploadResult.NotConfigured -> snackbarHostState.showSnackbar(upload.message)
                            is MediaUploadResult.Failure -> snackbarHostState.showSnackbar(upload.message)
                        }
                        isUploading = false
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(onBack = onDismiss)
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("channel_detail_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Updates"
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(paletteForHex(channel.coverColorHex))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!channel.coverImageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = channel.coverImageUrl,
                                    contentDescription = channel.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(channel.iconEmoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${channel.memberCount} members • ${channel.resolvedCategory().label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }

                        if (isCreator) {
                            IconButton(
                                onClick = { showDeleteChannelConfirm = true },
                                modifier = Modifier.testTag("delete_channel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete channel",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            TextButton(
                                onClick = {
                                    if (currentUserId.isNullOrBlank()) onOpenAuth()
                                    else scope.launch {
                                        reelsRepository.toggleJoinChannel(channel).onFailure { err ->
                                            snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to update membership.")
                                        }
                                    }
                                }
                            ) {
                                Text(if (isMember) "Leave" else "Follow")
                            }
                        }
                    }
                }
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isMember) {
                            GradientPrimaryButton(
                                text = "Follow & Join Channel to Post",
                                onClick = {
                                    if (currentUserId.isNullOrBlank()) onOpenAuth()
                                    else scope.launch {
                                        reelsRepository.toggleJoinChannel(channel).onFailure { err ->
                                            snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to join.")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            // Composer mode pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = composerType == ChannelPostType.TEXT,
                                    onClick = {
                                        composerType = ChannelPostType.TEXT
                                        attachedMediaUrl = null
                                    },
                                    label = { Text("Text", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = composerType == ChannelPostType.SHAYARI,
                                    onClick = {
                                        composerType = ChannelPostType.SHAYARI
                                        attachedMediaUrl = null
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    label = { Text("Shayari", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = composerType == ChannelPostType.IMAGE,
                                    onClick = {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    label = { Text("Photo", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = composerType == ChannelPostType.VIDEO,
                                    onClick = {
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    label = { Text("Video", style = MaterialTheme.typography.labelSmall) }
                                )
                            }

                            if (isUploading) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            } else if (!attachedMediaUrl.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (composerType == ChannelPostType.VIDEO) "🎬 Video ready to share" else "📷 Photo ready to share",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        IconButton(
                                            onClick = {
                                                attachedMediaUrl = null
                                                composerType = ChannelPostType.TEXT
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = composerText,
                                    onValueChange = { if (it.length <= 2000) composerText = it },
                                    placeholder = {
                                        Text(
                                            when (composerType) {
                                                ChannelPostType.SHAYARI -> "Write a shayari or quote..."
                                                ChannelPostType.IMAGE, ChannelPostType.VIDEO -> "Add a caption (optional)..."
                                                ChannelPostType.TEXT -> "Share an update, note, or message..."
                                            }
                                        )
                                    },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("channel_post_input")
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    IconButton(
                                        enabled = !isUploading && !isPosting &&
                                            (composerText.trim().isNotEmpty() || !attachedMediaUrl.isNullOrBlank()),
                                        onClick = {
                                            scope.launch {
                                                isPosting = true
                                                reelsRepository.publishChannelPost(
                                                    channel = channel,
                                                    authorName = currentUserName,
                                                    authorPhotoUrl = currentUserPhotoUrl,
                                                    postType = composerType,
                                                    text = composerText.trim(),
                                                    mediaUrl = attachedMediaUrl,
                                                    accentColorHex = if (composerType == ChannelPostType.SHAYARI) channel.coverColorHex else null
                                                ).onSuccess {
                                                    composerText = ""
                                                    attachedMediaUrl = null
                                                    if (composerType == ChannelPostType.IMAGE || composerType == ChannelPostType.VIDEO) {
                                                        composerType = ChannelPostType.TEXT
                                                    }
                                                }.onFailure { err ->
                                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to publish post.")
                                                }
                                                isPosting = false
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("channel_post_send_button")
                                    ) {
                                        if (isPosting) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Publish post",
                                                tint = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (channel.description.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = channel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }
                }

                if (posts.isEmpty()) {
                    item {
                        EmptyModuleStateCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "No posts yet in ${channel.name}",
                            message = "Be the first to share a study tip, shayari, photo, or short video in this community.",
                            actionLabel = if (isMember) "Start Posting Below" else "Follow Channel",
                            onActionClick = {
                                if (!isMember) {
                                    if (currentUserId.isNullOrBlank()) onOpenAuth()
                                    else scope.launch { reelsRepository.toggleJoinChannel(channel) }
                                }
                            }
                        )
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        val isLiked = currentUserId != null && currentUserId in post.likedByUids
                        val canDelete = currentUserId != null &&
                            (post.authorUid == currentUserId || isCreator)
                        ChannelPostCard(
                            post = post,
                            fallbackColorHex = channel.coverColorHex,
                            isLiked = isLiked,
                            canDelete = canDelete,
                            nowMs = nowMs,
                            onLikeClick = {
                                if (currentUserId.isNullOrBlank()) onOpenAuth()
                                else scope.launch {
                                    reelsRepository.toggleChannelPostLike(channel.id, post)
                                }
                            },
                            onShareClick = {
                                val shareBody = buildString {
                                    append("${channel.name} • ${post.authorName}\n")
                                    if (post.text.isNotBlank()) append(post.text)
                                    if (!post.mediaUrl.isNullOrBlank()) {
                                        if (post.text.isNotBlank()) append("\n")
                                        append(post.mediaUrl)
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Post"))
                            },
                            onDeleteClick = {
                                scope.launch {
                                    reelsRepository.deleteChannelPost(channel.id, post.id)
                                }
                            },
                            onPlayVideo = { url -> playingVideoUrl = url }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteChannelConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteChannelConfirm = false },
            title = { Text("Delete \"${channel.name}\"?") },
            text = { Text("This will delete the channel for all members.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteChannelConfirm = false
                        scope.launch {
                            reelsRepository.deleteChannel(channel.id).onSuccess {
                                onChannelDeleted()
                            }.onFailure { err ->
                                snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to delete channel.")
                            }
                        }
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteChannelConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val videoUrlToPlay = playingVideoUrl
    if (!videoUrlToPlay.isNullOrBlank()) {
        ChannelVideoPlayerDialog(
            videoUrl = videoUrlToPlay,
            onDismiss = { playingVideoUrl = null }
        )
    }
}

@Composable
private fun ChannelPostCard(
    post: ChannelPostDoc,
    fallbackColorHex: String,
    isLiked: Boolean,
    canDelete: Boolean,
    nowMs: Long,
    onLikeClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onPlayVideo: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Post author header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (!post.authorPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = post.authorPhotoUrl,
                            contentDescription = post.authorName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = post.authorName.take(1).uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${post.resolvedType().label} • ${formatRelativeTime(post.createdAt?.toDate()?.time, nowMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canDelete) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Body by post type
            when (post.resolvedType()) {
                ChannelPostType.SHAYARI -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(paletteForHex(post.accentColorHex ?: fallbackColorHex)))
                            .padding(horizontal = 20.dp, vertical = 22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FormatQuote,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = post.text,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                ChannelPostType.IMAGE -> {
                    if (!post.mediaUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = post.mediaUrl,
                            contentDescription = post.text.ifBlank { "Channel photo" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    if (post.text.isNotBlank()) {
                        Text(
                            text = post.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                ChannelPostType.VIDEO -> {
                    if (!post.mediaUrl.isNullOrBlank()) {
                        Surface(
                            onClick = { onPlayVideo(post.mediaUrl) },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0F172A),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Play video",
                                                tint = Color.White,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Tap to watch video",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }
                    if (post.text.isNotBlank()) {
                        Text(
                            text = post.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                ChannelPostType.TEXT -> {
                    Text(
                        text = post.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onLikeClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like post",
                        tint = if (isLiked) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${post.likedByUids.size}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onShareClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ChannelVideoPlayerDialog(
    videoUrl: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val exoPlayer = remember(context, videoUrl) {
        val appContext = context.applicationContext
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(10_000)
        ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(appContext, httpFactory)))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(videoUrl))
                prepare()
                playWhenReady = true
            }
    }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    (LayoutInflater.from(ctx).inflate(R.layout.reel_texture_player_view, null, false) as PlayerView).apply {
                        useController = true
                        keepScreenOn = true
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { pv -> if (pv.player !== exoPlayer) pv.player = exoPlayer },
                onRelease = { pv -> pv.player = null },
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close video player",
                    tint = Color.White
                )
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusPrivacyBottomSheet(
    initialPreference: StatusPrivacyPreference,
    friends: List<PublicUserDirectory>,
    onDismiss: () -> Unit,
    onSave: (StatusPrivacyPreference) -> Unit
) {
    var selectedMode by remember(initialPreference) { mutableStateOf(initialPreference.mode) }
    var allowedUids by remember(initialPreference) { mutableStateOf(initialPreference.allowedUids) }
    var excludedUids by remember(initialPreference) { mutableStateOf(initialPreference.excludedUids) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Story Privacy",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Choose who can see your future 24-hour stories.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }

            // 3 WhatsApp-Style Radio Options
            StatusPrivacyOptionRow(
                title = "My Friends (All)",
                subtitle = "Share with all your StudyVerse friends",
                icon = Icons.Rounded.Groups,
                selected = selectedMode == StatusPrivacyMode.ALL_FRIENDS,
                onClick = {
                    selectedMode = StatusPrivacyMode.ALL_FRIENDS
                    validationMessage = null
                },
                testTag = "status_privacy_mode_all"
            )
            StatusPrivacyOptionRow(
                title = "My Friends Except...",
                subtitle = if (excludedUids.isEmpty()) {
                    "Hide status from selected friends"
                } else {
                    "Hidden from ${excludedUids.size} friend${if (excludedUids.size == 1) "" else "s"}"
                },
                icon = Icons.Rounded.PersonOff,
                selected = selectedMode == StatusPrivacyMode.EXCEPT,
                onClick = {
                    selectedMode = StatusPrivacyMode.EXCEPT
                    validationMessage = null
                },
                testTag = "status_privacy_mode_except"
            )
            StatusPrivacyOptionRow(
                title = "Only Share With...",
                subtitle = if (allowedUids.isEmpty()) {
                    "Share only with specific friends"
                } else {
                    "Visible only to ${allowedUids.size} friend${if (allowedUids.size == 1) "" else "s"}"
                },
                icon = Icons.Rounded.Lock,
                selected = selectedMode == StatusPrivacyMode.ONLY_WITH,
                onClick = {
                    selectedMode = StatusPrivacyMode.ONLY_WITH
                    validationMessage = null
                },
                testTag = "status_privacy_mode_only_with"
            )

            // Multi-select Friend Checklist when EXCEPT or ONLY_WITH is active
            if (selectedMode != StatusPrivacyMode.ALL_FRIENDS) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                val isExceptMode = selectedMode == StatusPrivacyMode.EXCEPT
                val activeSelection = if (isExceptMode) excludedUids else allowedUids
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isExceptMode) "Hide status from:" else "Share status only with:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${activeSelection.size} selected",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (friends.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Add friends in the Friends tab first to choose specific people here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        friends.forEach { friend ->
                            val isChecked = friend.uid in activeSelection
                            val friendName = friend.displayName.ifBlank { friend.username.ifBlank { "Friend" } }
                            Surface(
                                onClick = {
                                    validationMessage = null
                                    if (isExceptMode) {
                                        excludedUids = if (isChecked) {
                                            excludedUids - friend.uid
                                        } else {
                                            excludedUids + friend.uid
                                        }
                                    } else {
                                        allowedUids = if (isChecked) {
                                            allowedUids - friend.uid
                                        } else {
                                            allowedUids + friend.uid
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isChecked) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("status_privacy_friend_${friend.uid}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!friend.photoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = friend.photoUrl,
                                                contentDescription = friendName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = friendName.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = friendName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (friend.username.isNotBlank()) {
                                            Text(
                                                text = "@${friend.username}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = null
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!validationMessage.isNullOrBlank()) {
                Text(
                    text = validationMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            GradientPrimaryButton(
                text = "Save Privacy",
                onClick = {
                    if (selectedMode == StatusPrivacyMode.ONLY_WITH && friends.isNotEmpty() && allowedUids.isEmpty()) {
                        validationMessage = "Select at least one friend to share with."
                    } else {
                        onSave(
                            StatusPrivacyPreference(
                                mode = selectedMode,
                                allowedUids = allowedUids,
                                excludedUids = excludedUids
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_status_privacy_button")
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StatusPrivacyOptionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(
                selected = selected,
                onClick = null
            )
        }
    }
}
