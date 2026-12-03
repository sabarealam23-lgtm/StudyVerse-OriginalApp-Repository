package com.example

import com.example.calling.StudyVerseCallingArchitecture
import com.example.calling.WebRtcIceConfig
import com.example.core.media.ChatMediaKind
import com.example.core.media.CloudinaryConfig
import com.example.core.model.ConversationDoc
import com.example.core.model.FriendRequestDoc
import com.example.core.model.PRESENCE_ACTIVE_WINDOW_MS
import com.example.core.model.PublicUserDirectory
import com.example.core.model.ReelDoc
import com.example.core.model.ReelFeedTab
import com.example.core.model.ServiceStatus
import com.example.core.model.deterministicPairId
import com.example.core.security.ChatLockManager
import com.example.data.repository.AiStreamEvent
import com.example.data.repository.BackendStatusRegistry
import com.example.data.repository.DefaultStudyCatalogRepository
import com.example.data.repository.PendingAiTutorRepository
import com.example.data.repository.PendingReelsRepository
import com.example.data.repository.PixabayReelsParser
import com.example.notifications.InAppAlertKind
import com.example.notifications.LiveNotificationTracker
import com.example.notifications.NotificationAvatarHelper
import com.example.notifications.StudyVerseNotificationContract
import com.google.firebase.Timestamp
import androidx.core.app.NotificationCompat
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import org.junit.Assert.assertNotNull
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudyVerseCoreTest {

    @Test
    fun `study catalog provides all 13 required categories`() {
        val repository = DefaultStudyCatalogRepository()
        val titles = repository.getCategories().map { it.title }
        val expected = listOf(
            "Class 6–12",
            "UP Board",
            "CBSE",
            "SSC",
            "Railway",
            "Banking",
            "UPSC",
            "State PCS",
            "Police",
            "Defence",
            "General Knowledge",
            "Computer",
            "English"
        )
        assertEquals(expected, titles)
    }

    @Test
    fun `ai tutor repository reports integration pending without fake answers`() = runTest {
        val repository = PendingAiTutorRepository()
        val events = repository.askTutor("What is Newton's second law?", "Science", emptyList()).toList()
        assertTrue(events.first() is AiStreamEvent.Loading)
        assertTrue(events.last() is AiStreamEvent.IntegrationPending)
    }

    @Test
    fun `backend registry accurately separates connected and pending services`() {
        val integrations = BackendStatusRegistry.getAllIntegrations().associateBy { it.id }
        assertTrue(integrations["auth_google"]?.status == ServiceStatus.Connected)
        assertTrue(integrations["cloud_db"]?.status == ServiceStatus.Connected)
        assertTrue(integrations["friends_chat"]?.status == ServiceStatus.Connected)
        assertTrue(integrations["auth_email"]?.status is ServiceStatus.PendingConfiguration)
        if (CloudinaryConfig.isConfigured()) {
            assertTrue(integrations["firebase_storage"]?.status == ServiceStatus.Connected)
        } else {
            assertTrue(integrations["firebase_storage"]?.status is ServiceStatus.PendingConfiguration)
        }
        assertTrue(integrations["fcm_notifications"]?.status == ServiceStatus.Connected)
        assertTrue(integrations["reels_cdn"]?.status == ServiceStatus.Connected)
        if (WebRtcIceConfig.isTurnConfigured()) {
            assertTrue(integrations["webrtc_calling"]?.status == ServiceStatus.Connected)
        } else {
            assertTrue(integrations["webrtc_calling"]?.status is ServiceStatus.PendingConfiguration)
        }
    }

    @Test
    fun `curated and pending reels feeds return verified https mp4 streams for every tab`() {
        val pendingRepo = PendingReelsRepository()
        ReelFeedTab.entries.forEach { tab ->
            val directReels = pendingRepo.getFallbackReels(tab)
            assertTrue("Expected fallback MP4 reels for $tab", directReels.isNotEmpty())
            directReels.forEach { reel ->
                assertEquals(tab.name, reel.categoryTab)
                assertTrue(
                    "Reel ${reel.id} should use direct HTTPS MP4 stream",
                    reel.videoUrl.startsWith("https://") && reel.videoUrl.endsWith(".mp4")
                )
            }
        }
    }

    @Test
    fun `pixabay videos parser extracts medium or small mp4 urls thumbnails and category tags`() {
        val sampleJson = """
            {
              "total": 2,
              "hits": [
                {
                  "id": 9001,
                  "tags": "galaxy, cosmos, planets",
                  "duration": 18,
                  "user": "AstroLens",
                  "comments": 12,
                  "videos": {
                    "medium": {
                      "url": "https://cdn.pixabay.com/video/2024/01/01/9001_medium.mp4",
                      "thumbnail": "https://i.vimeocdn.com/video/9001_640x360.jpg"
                    },
                    "small": {
                      "url": "https://cdn.pixabay.com/video/2024/01/01/9001_small.mp4",
                      "thumbnail": "https://i.vimeocdn.com/video/9001_320x180.jpg"
                    }
                  }
                },
                {
                  "id": 9002,
                  "tags": "music, nature, travel",
                  "duration": 22,
                  "user": "ChillStudio",
                  "comments": 5,
                  "videos": {
                    "medium": {
                      "url": "",
                      "thumbnail": ""
                    },
                    "small": {
                      "url": "https://cdn.pixabay.com/video/2024/01/02/9002_small.mp4",
                      "thumbnail": "https://i.vimeocdn.com/video/9002_320x180.jpg"
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val examReels = PixabayReelsParser.parseVideosResponse(sampleJson, ReelFeedTab.EXAM_SHORTS)
        assertEquals(2, examReels.size)
        assertEquals("https://cdn.pixabay.com/video/2024/01/01/9001_medium.mp4", examReels[0].videoUrl)
        assertEquals("https://i.vimeocdn.com/video/9001_640x360.jpg", examReels[0].thumbnailUrl)
        assertEquals("Space Tech", examReels[0].subjectLabel)
        assertEquals("https://cdn.pixabay.com/video/2024/01/02/9002_small.mp4", examReels[1].videoUrl)
        assertEquals(ReelFeedTab.EXAM_SHORTS.name, examReels[1].categoryTab)

        val forYouReels = PixabayReelsParser.parseVideosResponse(sampleJson, ReelFeedTab.FOR_YOU)
        assertEquals(2, forYouReels.size)
        assertEquals(ReelFeedTab.FOR_YOU.name, forYouReels[0].categoryTab)
        assertEquals("Music • For You", forYouReels[1].subjectLabel)
    }

    @Test
    fun `deterministic pair ids are symmetric regardless of argument order`() {
        assertEquals(
            deterministicPairId("uid_alpha", "uid_beta"),
            deterministicPairId("uid_beta", "uid_alpha")
        )
    }

    @Test
    fun `media limits and architecture specs match security contracts`() {
        assertEquals(10L * 1024L * 1024L, ChatMediaKind.IMAGE.maxBytes)
        assertEquals(50L * 1024L * 1024L, ChatMediaKind.VIDEO.maxBytes)
        assertEquals(15L * 1024L * 1024L, ChatMediaKind.DOCUMENT.maxBytes)
        assertEquals(10L * 1024L * 1024L, ChatMediaKind.VOICE_NOTE.maxBytes)
        assertEquals(2, StudyVerseNotificationContract.requiredChannels.size)
        val channelsById = StudyVerseNotificationContract.requiredChannels.associateBy { it.id }
        assertEquals(
            android.app.NotificationManager.IMPORTANCE_HIGH,
            channelsById[StudyVerseNotificationContract.CHANNEL_INCOMING_CALLS]?.importance
        )
        assertEquals(
            android.app.NotificationManager.IMPORTANCE_HIGH,
            channelsById[StudyVerseNotificationContract.CHANNEL_MESSAGES]?.importance
        )
        val reactedMsg = com.example.core.model.ChatMessageDoc(
            id = "m_1",
            reactions = mapOf("u1" to "❤️", "u2" to "🔥"),
            savedBy = listOf("u1")
        )
        assertEquals("❤️", reactedMsg.reactions["u1"])
        assertEquals(listOf("u1"), reactedMsg.savedBy)
        assertTrue(StudyVerseCallingArchitecture.requiredInfrastructure.size >= 4)
    }

    @Test
    fun `live notification tracker suppresses initial snapshot and fires for new peer messages and requests`() {
        val tracker = LiveNotificationTracker()
        val myUid = "alice_123"
        val peerUid = "bob_456"
        val convoId = "alice_123_bob_456"

        val initialConvo = ConversationDoc(
            id = convoId,
            participantUids = listOf(myUid, peerUid),
            userAUid = myUid,
            userAName = "Alice",
            userBUid = peerUid,
            userBName = "Bob",
            lastMessageText = "Old history message",
            lastMessageSenderUid = peerUid,
            lastMessageAt = Timestamp(1000L, 0)
        )
        val initialRequest = FriendRequestDoc(
            id = "req_old",
            senderUid = "charlie_789",
            senderName = "Charlie",
            senderUsername = "charlie",
            receiverUid = myUid,
            status = "pending"
        )

        // Initial snapshot baseline emits zero alerts
        assertTrue(tracker.onConversationsSnapshot(myUid, listOf(initialConvo), null).isEmpty())
        assertTrue(tracker.onFriendRequestsSnapshot(myUid, listOf(initialRequest)).isEmpty())

        // Self-sent update or active open chat is suppressed
        val selfConvoUpdate = initialConvo.copy(
            lastMessageText = "My own reply",
            lastMessageSenderUid = myUid,
            lastMessageAt = Timestamp(1010L, 0)
        )
        assertTrue(tracker.onConversationsSnapshot(myUid, listOf(selfConvoUpdate), null).isEmpty())

        val peerWhileViewing = initialConvo.copy(
            lastMessageText = "While viewing chat",
            lastMessageSenderUid = peerUid,
            lastMessageAt = Timestamp(1020L, 0)
        )
        assertTrue(tracker.onConversationsSnapshot(myUid, listOf(peerWhileViewing), convoId).isEmpty())

        // New message from peer while not viewing chat triggers alert
        val peerNewMessage = initialConvo.copy(
            lastMessageText = "Join Physics quiz at 7 PM!",
            lastMessageSenderUid = peerUid,
            lastMessageAt = Timestamp(1030L, 0)
        )
        val msgAlerts = tracker.onConversationsSnapshot(myUid, listOf(peerNewMessage), null)
        assertEquals(1, msgAlerts.size)
        assertEquals(InAppAlertKind.DIRECT_MESSAGE, msgAlerts.first().kind)
        assertEquals("Bob", msgAlerts.first().title)
        assertEquals("Join Physics quiz at 7 PM!", msgAlerts.first().message)
        assertEquals(convoId, msgAlerts.first().conversationId)
        assertEquals(peerUid, msgAlerts.first().senderUid)
        assertEquals(1030L * 1000L, msgAlerts.first().timestampMs)

        // Muted conversation suppresses alert
        val mutedPeerMsg = peerNewMessage.copy(
            lastMessageText = "Muted ping",
            lastMessageAt = Timestamp(1040L, 0),
            mutedByUids = listOf(myUid)
        )
        assertTrue(tracker.onConversationsSnapshot(myUid, listOf(mutedPeerMsg), null).isEmpty())

        // New incoming pending request triggers alert; outgoing request does not
        val incomingReq = FriendRequestDoc(
            id = "req_new_1",
            senderUid = "dev_999",
            senderName = "Devansh",
            senderUsername = "dev_jee",
            receiverUid = myUid,
            status = "pending"
        )
        val outgoingReq = FriendRequestDoc(
            id = "req_out_1",
            senderUid = myUid,
            senderName = "Alice",
            receiverUid = "someone_else",
            status = "pending"
        )
        val reqAlerts = tracker.onFriendRequestsSnapshot(
            myUid,
            listOf(initialRequest, incomingReq, outgoingReq)
        )
        assertEquals(1, reqAlerts.size)
        assertEquals(InAppAlertKind.FRIEND_REQUEST, reqAlerts.first().kind)
        assertTrue(reqAlerts.first().message.contains("Devansh (@dev_jee)"))
    }

    @Test
    fun `presence enforces 3 minute freshness window and formats accurate last seen`() {
        val nowMs = 1_750_000_000_000L
        val freshPeer = PublicUserDirectory(
            uid = "peer_1",
            displayName = "Riya",
            showOnlineStatus = true,
            showLastSeen = true,
            isOnline = true,
            lastSeenAt = Timestamp(Date(nowMs - 90_000L)) // 1.5 min ago
        )
        assertTrue(freshPeer.isActivelyOnline(nowMs))
        assertEquals("Active now", freshPeer.formatPresenceLabel(nowMs))

        val staleOnlinePeer = freshPeer.copy(
            lastSeenAt = Timestamp(Date(nowMs - PRESENCE_ACTIVE_WINDOW_MS - 120_000L)) // 5 min ago
        )
        assertFalse(staleOnlinePeer.isActivelyOnline(nowMs))
        assertEquals("Last seen 5m ago", staleOnlinePeer.formatPresenceLabel(nowMs))

        val offlinePeer = freshPeer.copy(
            isOnline = false,
            lastSeenAt = Timestamp(Date(nowMs - 2 * 3_600_000L)) // 2h ago
        )
        assertFalse(offlinePeer.isActivelyOnline(nowMs))
        assertEquals("Last seen 2h ago", offlinePeer.formatPresenceLabel(nowMs))

        val privatePeer = offlinePeer.copy(
            showOnlineStatus = false,
            showLastSeen = false
        )
        assertFalse(privatePeer.isActivelyOnline(nowMs))
        assertEquals("Offline", privatePeer.formatPresenceLabel(nowMs))
    }

    @Test
    fun `conversation hiddenAt archive and lock helpers enforce per-user visibility and auto-reappear`() {
        val aliceUid = "alice_1"
        val bobUid = "bob_2"
        val hiddenConvo = ConversationDoc(
            id = "alice_1_bob_2",
            participantUids = listOf(aliceUid, bobUid),
            userAUid = aliceUid,
            userAName = "Alice",
            userBUid = bobUid,
            userBName = "Bob",
            lastMessageText = "Old msg",
            lastMessageSenderUid = bobUid,
            lastMessageAt = Timestamp(1_000L, 0),
            archivedBy = listOf(bobUid),
            lockedBy = listOf(aliceUid),
            hiddenAt = mapOf(aliceUid to Timestamp(1_005L, 0))
        )

        assertTrue(hiddenConvo.isHiddenFor(aliceUid))
        assertFalse(hiddenConvo.isHiddenFor(bobUid))
        assertTrue(hiddenConvo.isLockedBy(aliceUid))
        assertFalse(hiddenConvo.isLockedBy(bobUid))
        assertFalse(hiddenConvo.isArchivedBy(aliceUid))
        assertTrue(hiddenConvo.isArchivedBy(bobUid))

        // New message arrives after hiddenAt -> auto-reappears for Alice
        val revivedConvo = hiddenConvo.copy(
            lastMessageText = "Hey Alice!",
            lastMessageSenderUid = bobUid,
            lastMessageAt = Timestamp(1_020L, 0)
        )
        assertFalse(revivedConvo.isHiddenFor(aliceUid))
    }

    @Test
    fun `chat lock manager saves and verifies 4 digit pin securely`() {
        val context = RuntimeEnvironment.getApplication()
        ChatLockManager.clearPin(context)
        assertFalse(ChatLockManager.hasPinConfigured(context))
        assertFalse(ChatLockManager.savePin(context, "12a4"))
        assertFalse(ChatLockManager.savePin(context, "123"))

        assertTrue(ChatLockManager.savePin(context, "4829"))
        assertTrue(ChatLockManager.hasPinConfigured(context))
        assertTrue(ChatLockManager.verifyPin(context, "4829"))
        assertFalse(ChatLockManager.verifyPin(context, "0000"))

        ChatLockManager.clearPin(context)
        assertFalse(ChatLockManager.hasPinConfigured(context))
    }

    @Test
    fun `conversation typing indicator enforces 4 second active window`() {
        val aliceUid = "alice_1"
        val bobUid = "bob_2"
        val nowMs = 1_750_000_000_000L

        val activeTypingConvo = ConversationDoc(
            id = "alice_1_bob_2",
            participantUids = listOf(aliceUid, bobUid),
            userAUid = aliceUid,
            userAName = "Alice",
            userBUid = bobUid,
            userBName = "Bob",
            typingBy = mapOf(bobUid to Timestamp(Date(nowMs - 2_000L)))
        )
        assertTrue(activeTypingConvo.isPeerTyping(aliceUid, nowMs))
        assertFalse(activeTypingConvo.isPeerTyping(bobUid, nowMs))

        val expiredTypingConvo = activeTypingConvo.copy(
            typingBy = mapOf(bobUid to Timestamp(Date(nowMs - 5_500L)))
        )
        assertFalse(expiredTypingConvo.isPeerTyping(aliceUid, nowMs))
    }

    @Test
    fun `conversation recording indicator enforces 10 second active window`() {
        val aliceUid = "alice_1"
        val bobUid = "bob_2"
        val nowMs = 1_750_000_000_000L

        val activeRecordingConvo = ConversationDoc(
            id = "alice_1_bob_2",
            participantUids = listOf(aliceUid, bobUid),
            userAUid = aliceUid,
            userAName = "Alice",
            userBUid = bobUid,
            userBName = "Bob",
            recordingBy = mapOf(bobUid to Timestamp(Date(nowMs - 6_500L)))
        )
        assertTrue(activeRecordingConvo.isPeerRecording(aliceUid, nowMs))
        assertFalse(activeRecordingConvo.isPeerRecording(bobUid, nowMs))

        val expiredRecordingConvo = activeRecordingConvo.copy(
            recordingBy = mapOf(bobUid to Timestamp(Date(nowMs - 11_500L)))
        )
        assertFalse(expiredRecordingConvo.isPeerRecording(aliceUid, nowMs))
    }

    @Test
    fun `notification contract uses fresh v4 high-importance channels`() {
        assertEquals("studyverse_calls_v4", StudyVerseNotificationContract.CHANNEL_INCOMING_CALLS)
        assertEquals("studyverse_messages_v4", StudyVerseNotificationContract.CHANNEL_MESSAGES)
        assertEquals("studyverse_listener_service_v1", StudyVerseNotificationContract.CHANNEL_SERVICE_STATUS)
    }

    @Test
    fun `incoming call freshness filter keeps only ringing calls for callee within 60 seconds`() {
        val myUid = "callee_1"
        val nowMs = 1_750_000_000_000L
        val freshRinging = com.example.calling.CallSessionDoc(
            id = "call_fresh",
            callerUid = "caller_1",
            calleeUid = myUid,
            status = com.example.calling.CallSessionDoc.STATUS_RINGING,
            createdAt = Timestamp(Date(nowMs - 15_000L))
        )
        val staleRinging = freshRinging.copy(
            id = "call_stale",
            createdAt = Timestamp(Date(nowMs - 75_000L))
        )
        val acceptedCall = freshRinging.copy(
            id = "call_accepted",
            status = com.example.calling.CallSessionDoc.STATUS_ACCEPTED
        )
        val otherCalleeCall = freshRinging.copy(
            id = "call_other",
            calleeUid = "someone_else"
        )
        val pendingServerTimestampCall = freshRinging.copy(
            id = "call_pending_ts",
            createdAt = null,
            updatedAt = null
        )

        val filtered = com.example.data.repository.filterFreshIncomingRingingCalls(
            calls = listOf(freshRinging, staleRinging, acceptedCall, otherCalleeCall, pendingServerTimestampCall),
            calleeUid = myUid,
            nowMs = nowMs
        )
        assertEquals(setOf("call_fresh", "call_pending_ts"), filtered.map { it.id }.toSet())
    }

    @Test
    fun `single emoji detector matches standalone emojis and rejects text or multiple emojis`() {
        assertTrue(com.example.core.model.isSingleEmojiMessage("🔥"))
        assertTrue(com.example.core.model.isSingleEmojiMessage("❤️"))
        assertTrue(com.example.core.model.isSingleEmojiMessage("👍🏽"))
        assertTrue(com.example.core.model.isSingleEmojiMessage("🧑‍🎓"))
        assertTrue(com.example.core.model.isSingleEmojiMessage("🇮🇳"))
        assertTrue(com.example.core.model.isSingleEmojiMessage("  🎉  "))

        assertFalse(com.example.core.model.isSingleEmojiMessage(""))
        assertFalse(com.example.core.model.isSingleEmojiMessage("😀😀"))
        assertFalse(com.example.core.model.isSingleEmojiMessage("Nice job 🔥"))
        assertFalse(com.example.core.model.isSingleEmojiMessage("1"))
        assertFalse(com.example.core.model.isSingleEmojiMessage("Hello"))
    }

    @Test
    fun `live location active helper respects flag and expiry timestamp`() {
        val nowMs = 1_750_000_000_000L
        val activeLive = com.example.core.model.ChatMessageDoc(
            id = "loc_1",
            messageType = "location",
            locationLat = 28.6139,
            locationLng = 77.2090,
            locationLabel = "New Delhi",
            isLiveLocation = true,
            liveLocationExpiresAt = Timestamp(Date(nowMs + 10 * 60_000L))
        )
        assertTrue(activeLive.isLiveLocationCurrentlyActive(nowMs))

        val expiredLive = activeLive.copy(
            liveLocationExpiresAt = Timestamp(Date(nowMs - 5_000L))
        )
        assertFalse(expiredLive.isLiveLocationCurrentlyActive(nowMs))

        val stoppedLive = activeLive.copy(isLiveLocation = false)
        assertFalse(stoppedLive.isLiveLocationCurrentlyActive(nowMs))

        val oneTimeLocation = com.example.core.model.ChatMessageDoc(
            id = "loc_2",
            messageType = "location",
            locationLat = 28.6139,
            locationLng = 77.2090,
            isLiveLocation = false,
            liveLocationExpiresAt = null
        )
        assertFalse(oneTimeLocation.isLiveLocationCurrentlyActive(nowMs))
        assertEquals(
            "28.61390, 77.20900",
            com.example.core.location.StudyVerseLocationHelper.formatCoordinates(28.6139, 77.2090)
        )
    }

    @Test
    fun `notification avatar helper extracts initials and renders circular bitmap`() {
        assertEquals("AS", NotificationAvatarHelper.extractInitials("Aarav Sharma"))
        assertEquals("R", NotificationAvatarHelper.extractInitials("Riya"))
        assertEquals("S", NotificationAvatarHelper.extractInitials("   "))

        val bitmap = NotificationAvatarHelper.createCircularInitialAvatar(
            name = "Aarav Sharma",
            seedKey = "uid_aarav"
        )
        assertEquals(128, bitmap.width)
        assertEquals(128, bitmap.height)
        assertEquals(Bitmap.Config.ARGB_8888, bitmap.config)
        assertFalse(bitmap.isRecycled)

        val rectSource = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        val circular = NotificationAvatarHelper.toCircularBitmap(rectSource, sizePx = 96)
        assertEquals(96, circular.width)
        assertEquals(96, circular.height)
        assertEquals(Bitmap.Config.ARGB_8888, circular.config)
        assertFalse(circular.isRecycled)
    }

    @Test
    fun `direct message notification uses MessagingStyle custom icon circular avatar and inline actions`() {
        val context = RuntimeEnvironment.getApplication()
        val avatar = NotificationAvatarHelper.createCircularInitialAvatar("Ananya Verma", "uid_ananya")
        val lines = listOf(
            StudyVerseNotificationContract.StackedChatLine(
                text = "Hey! Solved chapter 4 yet?",
                timestampMs = 1_750_000_000_000L,
                isFromMe = false,
                senderName = "Ananya Verma"
            ),
            StudyVerseNotificationContract.StackedChatLine(
                text = "Almost done, check notes",
                timestampMs = 1_750_000_030_000L,
                isFromMe = true,
                senderName = "Me"
            )
        )

        val notification = StudyVerseNotificationContract.buildDirectMessageNotification(
            context = context,
            conversationId = "uid_me_uid_ananya",
            peerUid = "uid_ananya",
            peerName = "Ananya Verma",
            peerAvatar = avatar,
            lines = lines,
            currentUserUid = "uid_me",
            currentUserName = "Me"
        )

        assertEquals(R.drawable.ic_stat_studyverse, notification.smallIcon.resId)
        assertEquals(StudyVerseNotificationContract.NOTIFICATION_ACCENT_COLOR, notification.color)
        assertNotNull(notification.getLargeIcon())

        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        assertNotNull(style)
        assertEquals(2, style!!.messages.size)
        assertEquals("Hey! Solved chapter 4 yet?", style.messages[0].text.toString())
        assertEquals("Almost done, check notes", style.messages[1].text.toString())
        assertNotNull(style.messages[0].person?.icon)

        val actionCount = NotificationCompat.getActionCount(notification)
        assertEquals(2, actionCount)
        val replyAction = NotificationCompat.getAction(notification, 0)
        val markReadAction = NotificationCompat.getAction(notification, 1)
        assertEquals("Reply", replyAction?.title?.toString())
        assertEquals("Mark as Read", markReadAction?.title?.toString())
        assertEquals(1, replyAction?.remoteInputs?.size)
        assertEquals(
            StudyVerseNotificationContract.KEY_TEXT_REPLY,
            replyAction?.remoteInputs?.firstOrNull()?.resultKey
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            assertTrue(replyAction?.actionIntent?.isImmutable == false)
            assertTrue(markReadAction?.actionIntent?.isImmutable == true)
        } else {
            assertNotNull(replyAction?.actionIntent)
            assertNotNull(markReadAction?.actionIntent)
        }
        assertTrue((notification.flags and android.app.Notification.FLAG_AUTO_CANCEL) != 0)
    }

    @Test
    fun `missed call notification uses studyverse icon circular avatar and Call Back action`() {
        val context = RuntimeEnvironment.getApplication()
        val callerAvatar = NotificationAvatarHelper.createCircularInitialAvatar("Rohan Mehta", "uid_rohan")
        val missedVideoCall = com.example.calling.CallSessionDoc(
            id = "call_missed_42",
            conversationId = "uid_me_uid_rohan",
            callerUid = "uid_rohan",
            callerName = "Rohan Mehta",
            calleeUid = "uid_me",
            callType = com.example.calling.CallMediaType.VIDEO.name,
            status = "missed"
        )

        val videoNotif = StudyVerseNotificationContract.buildMissedCallNotification(
            context = context,
            call = missedVideoCall,
            callerAvatarBitmap = callerAvatar
        )
        assertEquals(R.drawable.ic_stat_studyverse, videoNotif.smallIcon.resId)
        assertEquals(StudyVerseNotificationContract.CHANNEL_INCOMING_CALLS, videoNotif.channelId)
        assertEquals(
            "Missed Video Call",
            videoNotif.extras.getString(android.app.Notification.EXTRA_TITLE)
        )
        assertNotNull(videoNotif.getLargeIcon())
        assertTrue((videoNotif.flags and android.app.Notification.FLAG_AUTO_CANCEL) != 0)
        assertEquals(1, NotificationCompat.getActionCount(videoNotif))
        val callBackAction = NotificationCompat.getAction(videoNotif, 0)
        assertEquals("Call Back", callBackAction?.title?.toString())

        val shadowCallBackPi = org.robolectric.Shadows.shadowOf(callBackAction?.actionIntent)
        val savedIntent = shadowCallBackPi.savedIntent
        assertEquals(MainActivity::class.java.name, savedIntent.component?.className)
        assertEquals("uid_me_uid_rohan", savedIntent.getStringExtra(StudyVerseNotificationContract.EXTRA_CONVERSATION_ID))
        assertEquals("uid_rohan", savedIntent.getStringExtra(StudyVerseNotificationContract.EXTRA_CALL_BACK_PEER_UID))
        assertEquals(
            com.example.calling.CallMediaType.VIDEO.name,
            savedIntent.getStringExtra(StudyVerseNotificationContract.EXTRA_CALL_BACK_MEDIA_TYPE)
        )
        assertEquals(
            StudyVerseNotificationContract.missedCallNotificationId("call_missed_42"),
            savedIntent.getIntExtra(StudyVerseNotificationContract.EXTRA_MISSED_CALL_NOTIFICATION_ID, 0)
        )

        val missedAudioCall = missedVideoCall.copy(
            id = "call_missed_43",
            callType = com.example.calling.CallMediaType.AUDIO.name,
            status = "cancelled"
        )
        val audioNotif = StudyVerseNotificationContract.buildMissedCallNotification(
            context = context,
            call = missedAudioCall,
            callerAvatarBitmap = callerAvatar
        )
        assertEquals(
            "Missed Audio Call",
            audioNotif.extras.getString(android.app.Notification.EXTRA_TITLE)
        )
        val audioCallBackIntent = org.robolectric.Shadows.shadowOf(
            NotificationCompat.getAction(audioNotif, 0)?.actionIntent
        ).savedIntent
        assertEquals(
            com.example.calling.CallMediaType.AUDIO.name,
            audioCallBackIntent.getStringExtra(StudyVerseNotificationContract.EXTRA_CALL_BACK_MEDIA_TYPE)
        )
    }

    @Test
    fun `missed or cancelled call status helper classifies terminal unanswered states`() {
        assertTrue(com.example.data.repository.isMissedOrCancelledCallStatus("missed"))
        assertTrue(com.example.data.repository.isMissedOrCancelledCallStatus("MISSED"))
        assertTrue(com.example.data.repository.isMissedOrCancelledCallStatus("cancelled"))
        assertTrue(com.example.data.repository.isMissedOrCancelledCallStatus("canceled"))

        assertFalse(com.example.data.repository.isMissedOrCancelledCallStatus("ended"))
        assertFalse(com.example.data.repository.isMissedOrCancelledCallStatus("accepted"))
        assertFalse(com.example.data.repository.isMissedOrCancelledCallStatus("declined"))
        assertFalse(com.example.data.repository.isMissedOrCancelledCallStatus("ringing"))
    }

    @Test
    fun `inbox call display prefers calls newer than last message and filters 24h activity`() {
        val nowMs = 1_750_000_000_000L
        val lastMsgMs = nowMs - 10 * 60_000L // 10 min ago

        val newerMissedVideoCall = com.example.calling.CallSessionDoc(
            id = "c1",
            callerUid = "peer_1",
            calleeUid = "me_1",
            callType = com.example.calling.CallMediaType.VIDEO.name,
            status = "missed",
            createdAt = Timestamp(Date(nowMs - 3 * 60_000L)),
            updatedAt = Timestamp(Date(nowMs - 2 * 60_000L))
        )
        val missedDisplay = com.example.ui.screens.friends.resolveInboxCallDisplay(
            call = newerMissedVideoCall,
            lastMessageMs = lastMsgMs
        )
        assertNotNull(missedDisplay)
        assertEquals("Missed Video Call", missedDisplay!!.label)
        assertTrue(missedDisplay.isMissedStyle)
        assertTrue(missedDisplay.isVideo)

        val newerEndedAudioCall = com.example.calling.CallSessionDoc(
            id = "c2",
            callerUid = "me_1",
            calleeUid = "peer_1",
            callType = com.example.calling.CallMediaType.AUDIO.name,
            status = com.example.calling.CallSessionDoc.STATUS_ENDED,
            createdAt = Timestamp(Date(nowMs - 5 * 60_000L)),
            updatedAt = Timestamp(Date(nowMs - 1 * 60_000L))
        )
        val endedDisplay = com.example.ui.screens.friends.resolveInboxCallDisplay(
            call = newerEndedAudioCall,
            lastMessageMs = lastMsgMs
        )
        assertNotNull(endedDisplay)
        assertEquals("Audio Call", endedDisplay!!.label)
        assertFalse(endedDisplay.isMissedStyle)
        assertFalse(endedDisplay.isVideo)

        val olderCall = newerMissedVideoCall.copy(
            id = "c3",
            createdAt = Timestamp(Date(nowMs - 20 * 60_000L)),
            updatedAt = Timestamp(Date(nowMs - 15 * 60_000L))
        )
        assertEquals(
            null,
            com.example.ui.screens.friends.resolveInboxCallDisplay(
                call = olderCall,
                lastMessageMs = lastMsgMs
            )
        )

        val expiredCall = newerEndedAudioCall.copy(
            id = "c_expired",
            createdAt = Timestamp(Date(nowMs - 25 * 3_600_000L)),
            updatedAt = Timestamp(Date(nowMs - 25 * 3_600_000L))
        )
        val ringingCall = newerEndedAudioCall.copy(
            id = "c_ringing",
            status = com.example.calling.CallSessionDoc.STATUS_RINGING
        )
        val filteredCalls = com.example.ui.screens.friends.filterRecentCalls24h(
            calls = listOf(newerMissedVideoCall, newerEndedAudioCall, expiredCall, ringingCall),
            nowMs = nowMs
        )
        assertEquals(listOf("c1", "c2"), filteredCalls.map { it.id })

        val freshConvo = ConversationDoc(
            id = "convo_fresh",
            lastMessageAt = Timestamp(Date(nowMs - 2 * 3_600_000L))
        )
        val oldConvo = ConversationDoc(
            id = "convo_old",
            lastMessageAt = Timestamp(Date(nowMs - 30 * 3_600_000L))
        )
        assertEquals(
            listOf("convo_fresh"),
            com.example.ui.screens.friends.filterRecentConversations24h(
                listOf(freshConvo, oldConvo),
                nowMs = nowMs
            ).map { it.id }
        )

        val freshReq = FriendRequestDoc(
            id = "req_fresh",
            updatedAt = Timestamp(Date(nowMs - 4 * 3_600_000L))
        )
        val oldReq = FriendRequestDoc(
            id = "req_old",
            updatedAt = Timestamp(Date(nowMs - 26 * 3_600_000L))
        )
        assertEquals(
            listOf("req_fresh"),
            com.example.ui.screens.friends.filterRecentAcceptedRequests24h(
                listOf(freshReq, oldReq),
                nowMs = nowMs
            ).map { it.id }
        )

        assertEquals(
            "Missed",
            com.example.ui.screens.friends.resolveCallActivityStatusLabel(newerMissedVideoCall, "me_1")
        )
        assertEquals(
            "Outgoing",
            com.example.ui.screens.friends.resolveCallActivityStatusLabel(newerEndedAudioCall, "me_1")
        )
        assertEquals(
            "Incoming",
            com.example.ui.screens.friends.resolveCallActivityStatusLabel(newerEndedAudioCall, "peer_1")
        )
        assertEquals(
            "Declined",
            com.example.ui.screens.friends.resolveCallActivityStatusLabel(
                newerEndedAudioCall.copy(status = com.example.calling.CallSessionDoc.STATUS_DECLINED),
                "me_1"
            )
        )

        val twoMinFiveSecCall = newerEndedAudioCall.copy(
            createdAt = Timestamp(Date(nowMs - 125_000L)),
            updatedAt = Timestamp(Date(nowMs))
        )
        assertEquals("02:05", com.example.ui.screens.friends.formatCallDurationLabel(twoMinFiveSecCall))
        assertEquals(
            "00:00 (Unanswered)",
            com.example.ui.screens.friends.formatCallDurationLabel(newerMissedVideoCall)
        )
        assertEquals(
            "00:00 (Unanswered)",
            com.example.ui.screens.friends.formatCallDurationLabel(
                newerEndedAudioCall.copy(status = com.example.calling.CallSessionDoc.STATUS_DECLINED)
            )
        )
    }

    @Test
    fun `dual admin lock grants access to primary email backup email and backup uid only`() {
        assertTrue(
            com.example.core.model.isAdminAccount(
                uid = "primary_uid",
                email = "sabarealam23@gmail.com",
                isEmailVerified = true
            )
        )
        assertTrue(
            com.example.core.model.isAdminAccount(
                uid = "backup_email_uid",
                email = "SabreAlam6390@gmail.com",
                isEmailVerified = true
            )
        )
        assertTrue(
            com.example.core.model.isAdminAccount(
                uid = com.example.core.model.BACKUP_ADMIN_UID,
                email = null,
                isEmailVerified = false
            )
        )
        assertFalse(
            com.example.core.model.isAdminAccount(
                uid = "attacker_uid",
                email = "sabarealam23@gmail.com",
                isEmailVerified = false
            )
        )
        assertFalse(
            com.example.core.model.isAdminAccount(
                uid = "regular_uid",
                email = "student@gmail.com",
                isEmailVerified = true
            )
        )

        val backupSession = com.example.core.model.AuthSessionState.Authenticated(
            uid = "other_uid",
            displayName = "Backup Admin",
            email = "sabrealam6390@gmail.com",
            isEmailVerified = true
        )
        assertTrue(backupSession.isAdmin)
    }
}
