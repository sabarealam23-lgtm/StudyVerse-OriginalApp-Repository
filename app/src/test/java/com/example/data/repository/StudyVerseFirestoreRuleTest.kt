package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.calling.CallMediaType
import com.example.calling.CallSessionDoc
import com.example.calling.FirestoreCallSignaling
import com.example.core.model.ReelFeedTab
import com.example.core.model.deterministicPairId
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class StudyVerseFirestoreRuleTest : FirestoreEmulatorTestBase() {

    private fun runTag(): String = UUID.randomUUID().toString().replace("-", "").take(6)

    @Test
    fun unauthenticatedCaller_queriesProtectedCollections_rejectedWithPermissionDenied() = runBlocking {
        auth.signOut()
        val friendsRepo = FirestoreFriendsChatRepository(firestore, auth)
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)

        val requestsErr = try {
            withTimeout(FLOW_TIMEOUT_MS) {
                friendsRepo.observeFriendRequests("alice_dummy").first()
            }
            null
        } catch (e: Exception) {
            e
        }
        assertNotNull("Expected unauthenticated friend_requests query to fail", requestsErr)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            requestsErr?.unwrapFirestoreException()?.code
        )

        val convoErr = try {
            withTimeout(FLOW_TIMEOUT_MS) {
                friendsRepo.observeConversations("alice_dummy").first()
            }
            null
        } catch (e: Exception) {
            e
        }
        assertNotNull("Expected unauthenticated conversations query to fail", convoErr)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            convoErr?.unwrapFirestoreException()?.code
        )

        val privErr = try {
            withTimeout(FLOW_TIMEOUT_MS) {
                profileRepo.observePrivateProfile("alice_dummy").first()
            }
            null
        } catch (e: Exception) {
            e
        }
        assertNotNull("Expected unauthenticated private profile read to fail", privErr)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            privErr?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun twoAccountEndToEnd_profileSearchFriendRequestMessagingReadReceiptPersistenceAndSecurity() = runBlocking {
        val tag = runTag()
        val aliceEmail = "alice_$tag@studyverse.test"
        val bobEmail = "bob_$tag@studyverse.test"
        val charlieEmail = "charlie_$tag@studyverse.test"

        // 1. Account A registers / logs in and creates real profile
        val aliceUid = signInTestUser(aliceEmail, "Alice Verma")
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)

        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess
            }
        )
        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                profileRepo.updateProfileAndPrivacy(
                    uid = aliceUid,
                    displayName = "Alice Verma",
                    username = "alice_$tag",
                    showOnlineStatus = true,
                    showLastSeen = true,
                    allowFriendRequests = true
                ).isSuccess
            }
        )
        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                profileRepo.syncStudyPreferences(aliceUid, 60, "upsc").isSuccess
            }
        )

        val alicePublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null && it.username == "alice_$tag" }
        }!!
        val alicePrivate = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePrivateProfile(aliceUid).first { it != null && it.dailyGoalMinutes == 60L }
        }!!
        assertEquals(aliceEmail, alicePrivate.email)

        // 2. Account B registers / logs in and creates real profile
        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob Sharma")
        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess
            }
        )
        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                profileRepo.updateProfileAndPrivacy(
                    uid = bobUid,
                    displayName = "Bob Sharma",
                    username = "bob_$tag",
                    showOnlineStatus = true,
                    showLastSeen = false,
                    allowFriendRequests = true
                ).isSuccess
            }
        )

        // Verify Account B cannot read Account A's private profile (PII isolation)
        try {
            withTimeout(OP_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid)
                    .collection("private").document("profile").get().await()
            }
            fail("Account B should not read Account A private profile")
        } catch (e: Exception) {
            assertEquals(
                FirebaseFirestoreException.Code.PERMISSION_DENIED,
                e.unwrapFirestoreException()?.code
            )
        }

        // 3. Log in as Account A, search Account B, and send friend request
        auth.signOut()
        signInTestUser(aliceEmail)
        val searchResults = withTimeout(OP_TIMEOUT_MS) {
            profileRepo.searchUsers("bob_$tag", excludeUid = aliceUid).getOrThrow()
        }
        assertTrue(searchResults.any { it.uid == bobUid && it.username == "bob_$tag" })
        val bobPublic = searchResults.first { it.uid == bobUid }

        val requestId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendFriendRequest(alicePublic, bobPublic).getOrThrow()
        }
        val aliceOutgoing = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeFriendRequests(aliceUid).first { list ->
                list.any { it.id == requestId && it.status == "pending" }
            }
        }
        assertEquals(bobUid, aliceOutgoing.first { it.id == requestId }.receiverUid)

        // Verify Account A cannot self-accept the outgoing request
        val selfAcceptResult = withTimeout(OP_TIMEOUT_MS) {
            firestore.collection("friend_requests").document(requestId)
                .update("status", "accepted")
                .let { runCatching { it.await() } }
        }
        assertTrue(selfAcceptResult.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            selfAcceptResult.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        // 4. Switch to Account B, receive incoming request, and accept it
        auth.signOut()
        signInTestUser(bobEmail)
        val bobIncoming = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeFriendRequests(bobUid).first { list ->
                list.any { it.id == requestId && it.status == "pending" }
            }
        }
        val pendingRequest = bobIncoming.first { it.id == requestId }
        val conversationId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.acceptFriendRequest(pendingRequest).getOrThrow()
        }
        assertEquals(deterministicPairId(aliceUid, bobUid), conversationId)

        // Verify terminal lock prevents mutating accepted request
        val revertResult = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.rejectFriendRequest(requestId)
        }
        assertTrue(revertResult.isFailure)

        val bobFriendships = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeFriendships(bobUid).first { list -> list.any { it.id == conversationId } }
        }
        assertEquals(1, bobFriendships.size)

        // 5. Switch to Account A, send message + reply message in real-time
        auth.signOut()
        signInTestUser(aliceEmail)
        val convoForAlice = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(aliceUid).first { list -> list.any { it.id == conversationId } }
        }.first { it.id == conversationId }

        val firstMsgId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = conversationId,
                participantUids = convoForAlice.participantUids,
                text = "Hey Bob, let's revise Polity articles today!"
            ).getOrThrow()
        }

        // 6. Switch to Account B, confirm message arrives, mark read, and reply
        auth.signOut()
        signInTestUser(bobEmail)
        val bobMessages = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(conversationId, bobUid).first { msgs ->
                msgs.any { it.id == firstMsgId }
            }
        }
        val receivedFromAlice = bobMessages.first { it.id == firstMsgId }
        assertEquals("Hey Bob, let's revise Polity articles today!", receivedFromAlice.text)

        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                chatRepo.markMessagesAsRead(conversationId, bobMessages).isSuccess
            }
        )

        // Verify Account B cannot delete Account A's message
        val illegalDelete = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.deleteOwnMessage(conversationId, firstMsgId)
        }
        assertTrue(illegalDelete.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            illegalDelete.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        val replyMsgId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = conversationId,
                participantUids = convoForAlice.participantUids,
                text = "Count me in! Starting at 7 PM.",
                replyToMessageId = firstMsgId,
                replyPreviewText = receivedFromAlice.text
            ).getOrThrow()
        }

        // 7. Account A logs back in and sees Bob's reply + confirmed read receipt + conversation summary
        auth.signOut()
        signInTestUser(aliceEmail)
        val aliceMessagesAfterReLogin = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(conversationId, aliceUid).first { msgs ->
                val firstRead = msgs.firstOrNull { it.id == firstMsgId }?.readByUids?.contains(bobUid) == true
                val hasReply = msgs.any { it.id == replyMsgId }
                firstRead && hasReply
            }
        }
        val replyDoc = aliceMessagesAfterReLogin.first { it.id == replyMsgId }
        assertEquals(firstMsgId, replyDoc.replyToMessageId)
        assertEquals("Count me in! Starting at 7 PM.", replyDoc.text)

        // Account A CAN silently hard-delete her own message, mute conversation, block/unblock, and report
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.deleteOwnMessage(conversationId, firstMsgId).isSuccess })
        val updatedAfterDelete = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(conversationId, aliceUid).first { msgs ->
                msgs.none { it.id == firstMsgId } && msgs.any { it.id == replyMsgId }
            }
        }
        assertFalse(updatedAfterDelete.any { it.id == firstMsgId })
        val deletedDocExists = withTimeout(OP_TIMEOUT_MS) {
            firestore.collection("conversations").document(conversationId)
                .collection("messages").document(firstMsgId).get().await().exists()
        }
        assertFalse("Silent hard delete should remove Firestore message document", deletedDocExists)

        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.toggleMuteConversation(convoForAlice, true).isSuccess })

        // 8. Unauthorized third user Charlie cannot read or query Alice & Bob's conversation/messages
        auth.signOut()
        val charlieUid = signInTestUser(charlieEmail, "Charlie Intruder")
        val unauthorizedConvoGet = try {
            withTimeout(OP_TIMEOUT_MS) {
                firestore.collection("conversations").document(conversationId).get().await()
            }
            null
        } catch (e: Exception) {
            e
        }
        assertNotNull("Charlie should not read Alice & Bob's conversation", unauthorizedConvoGet)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            unauthorizedConvoGet?.unwrapFirestoreException()?.code
        )

        val unauthorizedMsgGet = try {
            withTimeout(OP_TIMEOUT_MS) {
                firestore.collection("conversations").document(conversationId)
                    .collection("messages").document(replyMsgId).get().await()
            }
            null
        } catch (e: Exception) {
            e
        }
        assertNotNull("Charlie should not read Alice & Bob's message", unauthorizedMsgGet)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            unauthorizedMsgGet?.unwrapFirestoreException()?.code
        )

        // Block, unblock, and write-only report back as Alice
        auth.signOut()
        signInTestUser(aliceEmail)
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.blockUser(charlieUid, "Unsolicited spam").isSuccess })
        val blockedList = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeBlockedUsers(aliceUid).first { list -> list.any { it.blockedUid == charlieUid } }
        }
        assertEquals(1, blockedList.size)
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.unblockUser(charlieUid).isSuccess })
        val afterUnblock = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeBlockedUsers(aliceUid).first { list -> list.none { it.blockedUid == charlieUid } }
        }
        assertFalse(afterUnblock.any { it.blockedUid == charlieUid })

        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                chatRepo.reportUser(charlieUid, "Spam", "Repeated test intrusion").isSuccess
            }
        )
    }

    @Test
    fun authEmulator_registrationVerificationLoginResetAndPersistentSession(): Unit = runBlocking {
        val tag = runTag()
        val aliceEmail = "auth_alice_$tag@studyverse.test"
        val bobEmail = "auth_bob_$tag@studyverse.test"
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)

        // 1. Register Account A on Auth Emulator + create Firestore profile + custom username
        val aliceUid = signInTestUser(aliceEmail, "Alice Auth")
        val aliceUser = checkNotNull(auth.currentUser)
        assertEquals(aliceEmail, aliceUser.email)
        assertFalse("Freshly registered test user should start unverified", aliceUser.isEmailVerified)

        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(aliceUser).isSuccess })
        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                profileRepo.updateProfileAndPrivacy(
                    uid = aliceUid,
                    displayName = "Alice Auth",
                    username = "auth_alice_$tag",
                    showOnlineStatus = true,
                    showLastSeen = true,
                    allowFriendRequests = true
                ).isSuccess
            }
        )
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.syncStudyPreferences(aliceUid, 75, "ssc").isSuccess })

        // 2. Verification email dispatch + reload + Firestore emailVerified sync
        withTimeout(OP_TIMEOUT_MS) {
            aliceUser.sendEmailVerification().await()
            aliceUser.reload().await()
            profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).getOrThrow()
        }
        val initialPrivate = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePrivateProfile(aliceUid).first { it != null }
        }!!
        assertEquals(false, initialPrivate.emailVerified)
        assertEquals(75L, initialPrivate.dailyGoalMinutes)

        // 3. Logout Account A and verify cleared session
        auth.signOut()
        assertNull("Session should be null after signOut", auth.currentUser)

        // 4. Register Account B on Auth Emulator + create Firestore profile
        val bobUid = signInTestUser(bobEmail, "Bob Auth")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        assertTrue(aliceUid != bobUid)

        // 5. Logout Account B and re-login Account A; confirm session & Firestore profile persist
        auth.signOut()
        val reLoggedAliceUid = signInTestUser(aliceEmail)
        assertEquals(aliceUid, reLoggedAliceUid)
        assertEquals(aliceUid, auth.currentUser?.uid)

        val persistedPublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null && it.username == "auth_alice_$tag" }
        }!!
        assertEquals("Alice Auth", persistedPublic.displayName)
        val persistedPrivate = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePrivateProfile(aliceUid).first { it != null && it.dailyGoalMinutes == 75L }
        }!!
        assertEquals("ssc", persistedPrivate.activeFocusCategoryId)

        // 6. Logout Account A, re-login Account B, and exercise password reset dispatch on Auth Emulator
        auth.signOut()
        assertEquals(bobUid, signInTestUser(bobEmail))
        withTimeout(OP_TIMEOUT_MS) {
            auth.sendPasswordResetEmail(aliceEmail).await()
        }
    }

    @Test
    fun networkOfflineAndRecovery_queuesLocalWritesAndSyncsOnReconnect(): Unit = runBlocking {
        val tag = runTag()
        val aliceEmail = "offline_alice_$tag@studyverse.test"
        val bobEmail = "offline_bob_$tag@studyverse.test"
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)

        // 1. Online setup: create Account A & B and establish a conversation
        val aliceUid = signInTestUser(aliceEmail, "Alice Offline")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val alicePublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null }
        }!!

        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob Offline")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val bobPublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(bobUid).first { it != null }
        }!!

        val convoId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.openOrCreateConversation(bobPublic, alicePublic).getOrThrow()
        }
        val participants = listOf(aliceUid, bobUid).sorted()

        // 2. Switch to Alice, go offline, queue a message write, confirm local cache emission, then reconnect
        auth.signOut()
        signInTestUser(aliceEmail)
        var sentMessageId: String? = null
        try {
            withTimeout(OP_TIMEOUT_MS) { firestore.disableNetwork().await() }

            val pendingWrite = async {
                chatRepo.sendMessage(
                    conversationId = convoId,
                    participantUids = participants,
                    text = "Offline queued message before reconnect"
                )
            }

            // While offline, Firestore raises local snapshot events for pending writes in the local cache
            val localCachedMsgs = withTimeout(FLOW_TIMEOUT_MS) {
                chatRepo.observeMessages(convoId, aliceUid).first { msgs ->
                    msgs.any { it.text == "Offline queued message before reconnect" }
                }
            }
            assertTrue(localCachedMsgs.any { it.text == "Offline queued message before reconnect" })
            assertFalse("Write should still await server ack while network is disabled", pendingWrite.isCompleted)

            // Re-enable network and verify the queued batch flushes cleanly to Firestore
            withTimeout(OP_TIMEOUT_MS) { firestore.enableNetwork().await() }
            val sendResult = withTimeout(OP_TIMEOUT_MS) { pendingWrite.await() }
            assertTrue("Queued offline message should succeed after reconnect", sendResult.isSuccess)
            sentMessageId = sendResult.getOrThrow()
        } finally {
            runCatching { firestore.enableNetwork().await() }
        }

        // 3. Account B logs in online and receives Alice's previously queued offline message
        auth.signOut()
        signInTestUser(bobEmail)
        val bobReceived = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, bobUid).first { msgs ->
                msgs.any { it.id == sentMessageId }
            }
        }
        val syncedMsg = bobReceived.first { it.id == sentMessageId }
        assertEquals("Offline queued message before reconnect", syncedMsg.text)
    }

    @Test
    fun studyCurriculum_unauthenticatedBlocked_authenticatedAutoSeedsAndReadsSixCoreTracks() = runBlocking {
        val tag = runTag()
        val aliceEmail = "curr_alice_$tag@studyverse.test"
        val bobEmail = "curr_bob_$tag@studyverse.test"
        val catalogRepo = FirestoreStudyCatalogRepository(firestore, auth)

        // 1. Unauthenticated caller is blocked both in repository and Firestore rules
        auth.signOut()
        val unauthRepoResult = withTimeout(OP_TIMEOUT_MS) {
            catalogRepo.getCategoryCurriculum("cbse")
        }
        assertTrue("Expected unauthenticated curriculum fetch to fail", unauthRepoResult.isFailure)

        val unauthRuleErr = try {
            withTimeout(OP_TIMEOUT_MS) {
                firestore.collection("study_curriculum").document("cbse").get().await()
            }
            null
        } catch (e: Exception) {
            e
        }
        assertNotNull("Expected unauthenticated Firestore curriculum get to fail", unauthRuleErr)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            unauthRuleErr?.unwrapFirestoreException()?.code
        )

        // 2. Authenticated Account A triggers seed-on-first-load for all 6 tracks
        signInTestUser(aliceEmail, "Alice Curriculum")
        val seedResult = withTimeout(OP_TIMEOUT_MS * 2) {
            catalogRepo.ensureSeededCurriculumForSupportedTracks()
        }
        assertTrue(
            "Expected seed-on-first-load to succeed, got: ${seedResult.exceptionOrNull()?.stackTraceToString()}",
            seedResult.isSuccess
        )

        val expectedTracks = listOf("class_6_12", "up_board", "cbse", "ssc", "railway", "banking")
        for (trackId in expectedTracks) {
            val loaded = withTimeout(OP_TIMEOUT_MS) {
                catalogRepo.getCategoryCurriculum(trackId).getOrThrow()
            }
            assertNotNull("Expected curriculum for $trackId", loaded)
            assertEquals(trackId, loaded?.categoryId)
            assertTrue("Expected lessons for $trackId", (loaded?.lessons?.size ?: 0) >= 3)
            assertTrue("Expected mock tests for $trackId", (loaded?.mockTests?.size ?: 0) >= 2)
        }

        // Unsupported track returns null without hitting Firestore
        val unsupported = withTimeout(OP_TIMEOUT_MS) {
            catalogRepo.getCategoryCurriculum("upsc").getOrThrow()
        }
        assertNull(unsupported)

        // 3. Account B logs in, reads live Firestore curriculum, and cannot overwrite/delete
        auth.signOut()
        signInTestUser(bobEmail, "Bob Curriculum")
        val bobRepo = FirestoreStudyCatalogRepository(firestore, auth)
        val bobCbse = withTimeout(OP_TIMEOUT_MS) {
            bobRepo.getCategoryCurriculum("cbse").getOrThrow()
        }
        assertNotNull(bobCbse)
        assertEquals("CBSE", bobCbse?.title)

        val illegalUpdate = withTimeout(OP_TIMEOUT_MS) {
            runCatching {
                firestore.collection("study_curriculum").document("cbse")
                    .update("title", "Tampered").await()
            }
        }
        assertTrue(illegalUpdate.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            illegalUpdate.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        val illegalDelete = withTimeout(OP_TIMEOUT_MS) {
            runCatching {
                firestore.collection("study_curriculum").document("cbse").delete().await()
            }
        }
        assertTrue(illegalDelete.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            illegalDelete.exceptionOrNull()?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun chatMediaAttachments_httpsAccepted_insecureUrlRejected() = runBlocking {
        val tag = runTag()
        val aliceEmail = "media_alice_$tag@studyverse.test"
        val bobEmail = "media_bob_$tag@studyverse.test"
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)

        val aliceUid = signInTestUser(aliceEmail, "Alice Media")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val alicePublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null }
        }!!

        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob Media")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val bobPublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(bobUid).first { it != null }
        }!!

        val convoId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.openOrCreateConversation(bobPublic, alicePublic).getOrThrow()
        }
        val participants = listOf(aliceUid, bobUid).sorted()

        val imageMsgId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "",
                messageType = "image",
                mediaUrl = "https://res.cloudinary.com/studyverse/image/upload/v1/formula_sheet.png",
                mediaName = "formula_sheet.png",
                mediaMimeType = "image/png",
                mediaSizeBytes = 128_000L
            ).getOrThrow()
        }

        val docMsgId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "NCERT chapter notes",
                messageType = "document",
                mediaUrl = "https://res.cloudinary.com/studyverse/raw/upload/v1/ncert_notes.pdf",
                mediaName = "ncert_notes.pdf",
                mediaMimeType = "application/pdf",
                mediaSizeBytes = 420_000L
            ).getOrThrow()
        }

        // Verify Alice reads both HTTPS media attachments with complete metadata
        auth.signOut()
        signInTestUser(aliceEmail)
        val received = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, aliceUid).first { msgs ->
                msgs.any { it.id == imageMsgId } && msgs.any { it.id == docMsgId }
            }
        }
        val imgMsg = received.first { it.id == imageMsgId }
        assertEquals("image", imgMsg.messageType)
        assertEquals("formula_sheet.png", imgMsg.mediaName)
        assertEquals("image/png", imgMsg.mediaMimeType)
        assertEquals(128_000L, imgMsg.mediaSizeBytes)

        val pdfMsg = received.first { it.id == docMsgId }
        assertEquals("document", pdfMsg.messageType)
        assertEquals("NCERT chapter notes", pdfMsg.text)

        // Direct non-HTTPS media message must be rejected by Firestore rules
        val insecureWrite = withTimeout(OP_TIMEOUT_MS) {
            runCatching {
                firestore.collection("conversations").document(convoId)
                    .collection("messages").document("msg_insecure_$tag")
                    .set(
                        mapOf(
                            "conversationId" to convoId,
                            "senderUid" to aliceUid,
                            "participantUids" to participants,
                            "text" to "Insecure attachment",
                            "messageType" to "image",
                            "mediaUrl" to "http://example.com/photo.jpg",
                            "mediaName" to "photo.jpg",
                            "mediaMimeType" to "image/jpeg",
                            "mediaSizeBytes" to 1024L,
                            "isDeleted" to false,
                            "readByUids" to listOf(aliceUid),
                            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    ).await()
            }
        }
        assertTrue(insecureWrite.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            insecureWrite.exceptionOrNull()?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun reelsFeed_seedsStreamsPublishesTogglesLikesAndEnforcesRules() = runBlocking {
        val tag = runTag()
        val aliceEmail = "reels_alice_$tag@studyverse.test"
        val bobEmail = "reels_bob_$tag@studyverse.test"
        val reelsRepo = FirestoreReelsRepository(firestore, auth)

        // 1. Unauthenticated read/write is blocked directly on Firestore
        auth.signOut()
        val unauthReadErr = withTimeout(OP_TIMEOUT_MS) {
            runCatching { firestore.collection("reels").limit(1).get().await() }
        }
        assertTrue(unauthReadErr.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            unauthReadErr.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        // Unauthenticated repository fallback still exposes curated HTTPS reels safely
        val unauthFallback = withTimeout(FLOW_TIMEOUT_MS) {
            reelsRepo.observeReels(uid = null, tab = ReelFeedTab.EXAM_SHORTS).first()
        }
        assertTrue(unauthFallback.isNotEmpty())
        assertTrue(unauthFallback.all { it.videoUrl.startsWith("https://") })

        // 2. Alice signs in, seeds curated reels, and publishes a new Exam Shorts reel
        val aliceUid = signInTestUser(aliceEmail, "Alice Educator")
        val seedResult = withTimeout(OP_TIMEOUT_MS * 2) {
            reelsRepo.ensureSeededReels()
        }
        assertTrue(
            "Expected ensureSeededReels to succeed, got: ${seedResult.exceptionOrNull()?.stackTraceToString()}",
            seedResult.isSuccess
        )

        val publishedReelId = withTimeout(OP_TIMEOUT_MS) {
            reelsRepo.publishReel(
                title = "Trigonometry Ratio Table ($tag)",
                description = "Quick sin/cos/tan finger trick for Class 10 & SSC.",
                subjectLabel = "Maths • SSC",
                categoryTab = ReelFeedTab.EXAM_SHORTS,
                videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/shortform_1.mp4"
            ).getOrThrow()
        }

        val examShorts = withTimeout(FLOW_TIMEOUT_MS) {
            reelsRepo.observeReels(uid = aliceUid, tab = ReelFeedTab.EXAM_SHORTS).first { list ->
                list.any { it.id == publishedReelId }
            }
        }
        val createdReel = examShorts.first { it.id == publishedReelId }
        assertEquals(aliceUid, createdReel.creatorUid)
        assertFalse(createdReel.isCuratedSeed)

        // 3. Bob logs in, toggles like & bookmark on Alice's reel, and verifies rule bounds
        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob Learner")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { reelsRepo.toggleLike(createdReel).isSuccess })

        val afterBobLike = withTimeout(FLOW_TIMEOUT_MS) {
            reelsRepo.observeReels(uid = bobUid, tab = ReelFeedTab.EXAM_SHORTS).first { list ->
                list.firstOrNull { it.id == publishedReelId }?.likedByUids?.contains(bobUid) == true
            }
        }.first { it.id == publishedReelId }

        assertTrue(withTimeout(OP_TIMEOUT_MS) { reelsRepo.toggleBookmark(afterBobLike).isSuccess })
        val afterBobBookmark = withTimeout(FLOW_TIMEOUT_MS) {
            reelsRepo.observeReels(uid = bobUid, tab = ReelFeedTab.EXAM_SHORTS).first { list ->
                list.firstOrNull { it.id == publishedReelId }?.savedByUids?.contains(bobUid) == true
            }
        }.first { it.id == publishedReelId }
        assertTrue(bobUid in afterBobBookmark.likedByUids)
        assertTrue(bobUid in afterBobBookmark.savedByUids)

        // Bob cannot spoof another user's UID or delete a curated seed reel directly
        val spoofCreate = withTimeout(OP_TIMEOUT_MS) {
            runCatching {
                firestore.collection("reels").document("spoof_$tag").set(
                    mapOf(
                        "creatorUid" to aliceUid,
                        "creatorName" to "Spoofed",
                        "title" to "Spoof Reel",
                        "description" to "Attempted cross-user publish",
                        "subjectLabel" to "Maths",
                        "categoryTab" to "FOR_YOU",
                        "videoUrl" to "https://storage.googleapis.com/exoplayer-test-media-0/shortform_2.mp4",
                        "likedByUids" to emptyList<String>(),
                        "savedByUids" to emptyList<String>(),
                        "commentCount" to 0L,
                        "isCuratedSeed" to false,
                        "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        assertTrue(spoofCreate.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            spoofCreate.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        val deleteSeed = withTimeout(OP_TIMEOUT_MS) {
            runCatching {
                firestore.collection("reels").document("seed_physics_motion").delete().await()
            }
        }
        assertTrue(deleteSeed.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            deleteSeed.exceptionOrNull()?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun webrtcCallSignaling_enforcesParticipantIsolationOfferAnswerIceAndTerminalLock() = runBlocking {
        val tag = runTag()
        val aliceEmail = "call_alice_$tag@studyverse.test"
        val bobEmail = "call_bob_$tag@studyverse.test"
        val charlieEmail = "call_charlie_$tag@studyverse.test"

        val signaling = FirestoreCallSignaling(firestore, auth)

        // 1. Unauthenticated read fails on /calls
        auth.signOut()
        val unauthErr = withTimeout(OP_TIMEOUT_MS) {
            runCatching { firestore.collection("calls").document("call_unauth_$tag").get().await() }
        }
        assertTrue(unauthErr.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            unauthErr.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        // 2. Register Bob & Charlie first to obtain UIDs
        val bobUid = signInTestUser(bobEmail, "Bob Callee")
        auth.signOut()
        val charlieUid = signInTestUser(charlieEmail, "Charlie Intruder")
        auth.signOut()

        // 3. Alice starts outgoing WebRTC video call with SDP offer
        val aliceUid = signInTestUser(aliceEmail, "Alice Caller")
        val convoId = deterministicPairId(aliceUid, bobUid)
        val participants = listOf(aliceUid, bobUid).sorted()
        val callId = withTimeout(OP_TIMEOUT_MS) {
            signaling.createOutgoingCall(
                callerName = "Alice Caller",
                calleeUid = bobUid,
                calleeName = "Bob Callee",
                conversationId = convoId,
                callType = CallMediaType.VIDEO,
                offerSdp = "v=0\r\no=- 1001 2 IN IP4 127.0.0.1\r\n"
            ).getOrThrow()
        }

        // 4. Non-participant Charlie is denied reading call doc or adding ICE candidates
        auth.signOut()
        signInTestUser(charlieEmail)
        val charlieReadErr = withTimeout(OP_TIMEOUT_MS) {
            runCatching { firestore.collection("calls").document(callId).get().await() }
        }
        assertTrue(charlieReadErr.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            charlieReadErr.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        val charlieIceErr = withTimeout(OP_TIMEOUT_MS) {
            signaling.sendIceCandidate(
                callId = callId,
                participantUids = participants,
                sdpMid = "0",
                sdpMLineIndex = 0,
                candidate = "candidate:99 1 UDP 2122252543 192.0.2.99 44444 typ host"
            )
        }
        assertTrue(charlieIceErr.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            charlieIceErr.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        // 5. Bob receives incoming ringing call via both single-field calleeUid observer and participantUids observer, accepts with answer SDP, and sends ICE candidate
        auth.signOut()
        signInTestUser(bobEmail)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)
        val directIncoming = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeIncomingRingingCalls(bobUid).first { calls ->
                calls.any { it.id == callId && it.status == CallSessionDoc.STATUS_RINGING }
            }
        }.first { it.id == callId }
        assertEquals(aliceUid, directIncoming.callerUid)

        val incoming = withTimeout(FLOW_TIMEOUT_MS) {
            signaling.observeIncomingCalls(bobUid).first { calls ->
                calls.any { it.id == callId && it.status == CallSessionDoc.STATUS_RINGING }
            }
        }.first { it.id == callId }
        assertTrue(incoming.offerSdp?.contains("1001") == true)

        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                signaling.acceptCallAndPublishAnswer(
                    callId = callId,
                    answerSdp = "v=0\r\no=- 2002 2 IN IP4 127.0.0.1\r\n"
                ).isSuccess
            }
        )
        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                signaling.sendIceCandidate(
                    callId = callId,
                    participantUids = participants,
                    sdpMid = "0",
                    sdpMLineIndex = 0,
                    candidate = "candidate:2 1 UDP 2122252543 198.51.100.2 50002 typ srflx"
                ).isSuccess
            }
        )

        // 6. Alice sees accepted answer SDP and Bob's remote ICE candidate, then ends the call
        auth.signOut()
        signInTestUser(aliceEmail)
        val acceptedSession = withTimeout(FLOW_TIMEOUT_MS) {
            signaling.observeCallSession(callId).first { session ->
                session?.status == CallSessionDoc.STATUS_ACCEPTED &&
                    session.answerSdp?.contains("2002") == true
            }
        }!!
        assertEquals(aliceUid, acceptedSession.callerUid)

        val remoteIce = withTimeout(FLOW_TIMEOUT_MS) {
            signaling.observeRemoteCandidates(callId, aliceUid).first { it.isNotEmpty() }
        }
        assertEquals(bobUid, remoteIce.first().senderUid)

        assertTrue(withTimeout(OP_TIMEOUT_MS) { signaling.endCall(callId).isSuccess })

        // 7. Terminal state lock rejects mutating an ended call
        auth.signOut()
        signInTestUser(bobEmail)
        val postEndMutate = withTimeout(OP_TIMEOUT_MS) {
            signaling.acceptCallAndPublishAnswer(callId, "v=0\r\nlate\r\n")
        }
        assertTrue(postEndMutate.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            postEndMutate.exceptionOrNull()?.unwrapFirestoreException()?.code
        )
        assertTrue(charlieUid != aliceUid)
    }

    @Test
    fun messageDeleteForMeDeleteForEveryoneAndClearChat_enforcesPerUserAndSenderRules() = runBlocking {
        val tag = runTag()
        val aliceEmail = "del_alice_$tag@studyverse.test"
        val bobEmail = "del_bob_$tag@studyverse.test"
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)

        val aliceUid = signInTestUser(aliceEmail, "Alice Delete")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val alicePublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null }
        }!!

        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob Delete")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val bobPublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(bobUid).first { it != null }
        }!!

        val convoId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.openOrCreateConversation(bobPublic, alicePublic).getOrThrow()
        }
        val participants = listOf(aliceUid, bobUid).sorted()

        val bobReplyId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "Bob note: check chapter 4"
            ).getOrThrow()
        }

        auth.signOut()
        signInTestUser(aliceEmail)
        val aliceTextId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "Alice copyable formula: E = mc^2"
            ).getOrThrow()
        }
        val aliceMediaId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "Diagram snapshot",
                messageType = "image",
                mediaUrl = "https://res.cloudinary.com/studyverse/image/upload/v1/diagram.png",
                mediaName = "diagram.png",
                mediaMimeType = "image/png",
                mediaSizeBytes = 90_000L
            ).getOrThrow()
        }

        // 1. Bob deletes Alice's text message for himself only
        auth.signOut()
        signInTestUser(bobEmail)
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.deleteMessageForMe(convoId, aliceTextId).isSuccess })

        val bobMsgsAfterDeleteForMe = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, bobUid).first { msgs ->
                msgs.none { it.id == aliceTextId } && msgs.any { it.id == aliceMediaId }
            }
        }
        assertFalse(bobMsgsAfterDeleteForMe.any { it.id == aliceTextId })

        // Bob CANNOT edit or delete Alice's media message for everyone
        val unauthorizedEdit = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.editMessage(convoId, aliceMediaId, "Tampered by Bob")
        }
        assertTrue(unauthorizedEdit.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            unauthorizedEdit.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        val unauthorizedEveryoneDelete = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.deleteMessageForEveryone(convoId, aliceMediaId)
        }
        assertTrue(unauthorizedEveryoneDelete.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            unauthorizedEveryoneDelete.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        // 2. Alice edits aliceTextId and silently hard-deletes aliceMediaId for everyone
        auth.signOut()
        signInTestUser(aliceEmail)
        val aliceMsgsBeforeEveryoneDelete = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, aliceUid).first { msgs ->
                msgs.any { it.id == aliceTextId } && msgs.any { it.id == aliceMediaId }
            }
        }
        assertTrue(aliceMsgsBeforeEveryoneDelete.any { it.id == aliceTextId })

        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                chatRepo.editMessage(convoId, aliceTextId, "Read NCERT Ch 5 (Updated)").isSuccess
            }
        )
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.deleteMessageForEveryone(convoId, aliceMediaId).isSuccess })
        val aliceMsgsAfterEveryoneDelete = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, aliceUid).first { msgs ->
                msgs.none { it.id == aliceMediaId } &&
                    msgs.firstOrNull { it.id == aliceTextId }?.isEdited == true
            }
        }
        val editedAliceMsg = aliceMsgsAfterEveryoneDelete.first { it.id == aliceTextId }
        assertEquals("Read NCERT Ch 5 (Updated)", editedAliceMsg.text)
        assertTrue(editedAliceMsg.isEdited)
        assertFalse(aliceMsgsAfterEveryoneDelete.any { it.id == aliceMediaId })

        // 3. Bob sees edited message and that aliceMediaId vanished completely without any placeholder, then clears chat for himself only
        auth.signOut()
        signInTestUser(bobEmail)
        val bobObservedAfterHardDelete = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, bobUid).first { msgs ->
                msgs.none { it.id == aliceMediaId } && msgs.any { it.id == bobReplyId }
            }
        }
        assertFalse(bobObservedAfterHardDelete.any { it.id == aliceMediaId })
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.clearChatForUser(convoId).isSuccess })
        val bobMsgsAfterClear = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, bobUid).first { it.isEmpty() }
        }
        assertTrue(bobMsgsAfterClear.isEmpty())

        // 4. Alice STILL sees remaining 2 non-deleted messages unaffected by Bob's Clear Chat
        auth.signOut()
        signInTestUser(aliceEmail)
        val aliceMsgsAfterBobClear = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, aliceUid).first { msgs ->
                msgs.any { it.id == bobReplyId } && msgs.any { it.id == aliceTextId }
            }
        }
        assertEquals(2, aliceMsgsAfterBobClear.size)
    }

    @Test
    fun conversationTemporaryDeleteArchiveAndLock_enforcesPerUserRulesAndAutoReappearsOnNewMessage(): Unit = runBlocking {
        val tag = runTag()
        val aliceEmail = "vault_alice_$tag@studyverse.test"
        val bobEmail = "vault_bob_$tag@studyverse.test"
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)

        val aliceUid = signInTestUser(aliceEmail, "Alice Vault")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val alicePublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null }
        }!!

        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob Vault")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val bobPublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(bobUid).first { it != null }
        }!!

        val convoId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.openOrCreateConversation(bobPublic, alicePublic).getOrThrow()
        }
        val participants = listOf(aliceUid, bobUid).sorted()
        withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "Initial study message"
            ).getOrThrow()
        }

        // 1. Bob archives & locks for himself cleanly
        val bobConvoInitial = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(bobUid).first { convos ->
                convos.any { it.id == convoId }
            }
        }.first { it.id == convoId }

        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.toggleArchiveConversation(bobConvoInitial, true).isSuccess })
        val bobConvoArchived = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(bobUid).first { convos ->
                convos.firstOrNull { it.id == convoId }?.isArchivedBy(bobUid) == true
            }
        }.first { it.id == convoId }
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.toggleLockConversation(bobConvoArchived, true).isSuccess })

        // 2. Alice's view is unaffected by Bob's archive/lock; Alice locks & temporarily deletes chat
        auth.signOut()
        signInTestUser(aliceEmail)
        val aliceConvoBeforeHide = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(aliceUid).first { convos ->
                convos.firstOrNull { it.id == convoId }?.isLockedBy(bobUid) == true
            }
        }.first { it.id == convoId }
        assertFalse(aliceConvoBeforeHide.isArchivedBy(aliceUid))
        assertFalse(aliceConvoBeforeHide.isLockedBy(aliceUid))

        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.temporaryDeleteChat(convoId).isSuccess })
        val aliceConvoHidden = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(aliceUid).first { convos ->
                convos.firstOrNull { it.id == convoId }?.isHiddenFor(aliceUid) == true
            }
        }.first { it.id == convoId }
        assertTrue(aliceConvoHidden.isHiddenFor(aliceUid))
        assertFalse(aliceConvoHidden.isHiddenFor(bobUid))

        // Older messages cleared for Alice
        val aliceMessagesAfterHide = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, aliceUid).first { it.isEmpty() }
        }
        assertTrue(aliceMessagesAfterHide.isEmpty())

        // 3. Bob sends a new message -> conversation auto-reappears for Alice with only the new message
        auth.signOut()
        signInTestUser(bobEmail)
        // Small delay ensures server timestamp advances cleanly past hiddenAt
        kotlinx.coroutines.delay(1100L)
        val newMsgId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "New ping after temporary delete"
            ).getOrThrow()
        }

        auth.signOut()
        signInTestUser(aliceEmail)
        val aliceConvoRevived = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(aliceUid).first { convos ->
                val c = convos.firstOrNull { it.id == convoId }
                c != null && !c.isHiddenFor(aliceUid)
            }
        }.first { it.id == convoId }
        assertFalse(aliceConvoRevived.isHiddenFor(aliceUid))

        val aliceMessagesAfterRevive = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, aliceUid).first { msgs ->
                msgs.any { it.id == newMsgId }
            }
        }
        assertEquals(1, aliceMessagesAfterRevive.size)
        assertEquals("New ping after temporary delete", aliceMessagesAfterRevive.first().text)
    }

    @Test
    fun conversationTypingStatus_allowsSelfUpdates_blocksSpoofing_andClearsOnSend(): Unit = runBlocking {
        val tag = runTag()
        val aliceEmail = "typing_alice_$tag@studyverse.test"
        val bobEmail = "typing_bob_$tag@studyverse.test"
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)

        val aliceUid = signInTestUser(aliceEmail, "Alice Typing")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val alicePublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null }
        }!!

        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob Typing")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val bobPublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(bobUid).first { it != null }
        }!!

        val convoId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.openOrCreateConversation(bobPublic, alicePublic).getOrThrow()
        }
        val participants = listOf(aliceUid, bobUid).sorted()

        // Bob updates his own typing status
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.setTypingStatus(convoId, true).isSuccess })

        // Bob cannot spoof Alice's typingBy key
        val spoofErr = withTimeout(OP_TIMEOUT_MS) {
            runCatching {
                firestore.collection("conversations").document(convoId)
                    .update("typingBy.$aliceUid", com.google.firebase.firestore.FieldValue.serverTimestamp())
                    .await()
            }
        }
        assertTrue(spoofErr.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            spoofErr.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        // Alice sees Bob typing in real time
        auth.signOut()
        signInTestUser(aliceEmail)
        val aliceSawTyping = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(aliceUid).first { convos ->
                convos.firstOrNull { it.id == convoId }?.isPeerTyping(aliceUid, System.currentTimeMillis() + 500L) == true
            }
        }.first { it.id == convoId }
        assertNotNull(aliceSawTyping.typingBy[bobUid])

        // Bob sends a message -> sendMessage atomically clears Bob's typingBy entry
        auth.signOut()
        signInTestUser(bobEmail)
        withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "Finished typing this message!"
            ).getOrThrow()
        }

        auth.signOut()
        signInTestUser(aliceEmail)
        val afterSend = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(aliceUid).first { convos ->
                val c = convos.firstOrNull { it.id == convoId }
                c != null && c.typingBy[bobUid] == null
            }
        }.first { it.id == convoId }
        assertNull(afterSend.typingBy[bobUid])
    }

    @Test
    fun conversationRecordingStatus_allowsSelfUpdates_blocksSpoofing_andClearsOnStop(): Unit = runBlocking {
        val tag = runTag()
        val aliceEmail = "rec_alice_$tag@studyverse.test"
        val bobEmail = "rec_bob_$tag@studyverse.test"
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)

        val aliceUid = signInTestUser(aliceEmail, "Alice Recording")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val alicePublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null }
        }!!

        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob Recording")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val bobPublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(bobUid).first { it != null }
        }!!

        val convoId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.openOrCreateConversation(bobPublic, alicePublic).getOrThrow()
        }
        val participants = listOf(aliceUid, bobUid).sorted()

        // Bob starts recording audio
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.setRecordingStatus(convoId, true).isSuccess })

        // Bob cannot spoof Alice's recordingBy key
        val spoofErr = withTimeout(OP_TIMEOUT_MS) {
            runCatching {
                firestore.collection("conversations").document(convoId)
                    .update("recordingBy.$aliceUid", com.google.firebase.firestore.FieldValue.serverTimestamp())
                    .await()
            }
        }
        assertTrue(spoofErr.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            spoofErr.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        // Alice sees Bob recording in real time
        auth.signOut()
        signInTestUser(aliceEmail)
        val aliceSawRecording = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(aliceUid).first { convos ->
                convos.firstOrNull { it.id == convoId }?.isPeerRecording(aliceUid, System.currentTimeMillis() + 500L) == true
            }
        }.first { it.id == convoId }
        assertNotNull(aliceSawRecording.recordingBy[bobUid])

        // Bob sends a voice_note -> atomically clears Bob's recordingBy entry
        auth.signOut()
        signInTestUser(bobEmail)
        withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "Voice note",
                messageType = "voice_note",
                mediaUrl = "https://res.cloudinary.com/demo/video/upload/v1/voice_note.m4a",
                mediaName = "voice_note",
                mediaMimeType = "audio/mp4",
                mediaSizeBytes = 24_000L
            ).getOrThrow()
        }

        auth.signOut()
        signInTestUser(aliceEmail)
        val afterVoiceSend = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeConversations(aliceUid).first { convos ->
                val c = convos.firstOrNull { it.id == convoId }
                c != null && c.recordingBy[bobUid] == null
            }
        }.first { it.id == convoId }
        assertNull(afterVoiceSend.recordingBy[bobUid])
    }

    @Test
    fun messageReactionsAndSaveInChat_enforcePerUserRules(): Unit = runBlocking {
        val tag = runTag()
        val aliceEmail = "react_alice_$tag@studyverse.test"
        val bobEmail = "react_bob_$tag@studyverse.test"
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)

        val aliceUid = signInTestUser(aliceEmail, "Alice React")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val alicePublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null }
        }!!

        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob React")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val bobPublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(bobUid).first { it != null }
        }!!

        val convoId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.openOrCreateConversation(bobPublic, alicePublic).getOrThrow()
        }
        val participants = listOf(aliceUid, bobUid).sorted()

        auth.signOut()
        signInTestUser(aliceEmail)
        val msgId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendMessage(
                conversationId = convoId,
                participantUids = participants,
                text = "Solved the Laplace transform problem!"
            ).getOrThrow()
        }
        val aliceMsg = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, aliceUid).first { list -> list.any { it.id == msgId } }
        }.first { it.id == msgId }

        val aliceReactRes = withTimeout(OP_TIMEOUT_MS) { chatRepo.toggleMessageReaction(convoId, aliceMsg, "❤️") }
        assertTrue("Alice react failed: ${aliceReactRes.exceptionOrNull()?.stackTraceToString()}", aliceReactRes.isSuccess)
        val aliceSaveRes = withTimeout(OP_TIMEOUT_MS) { chatRepo.toggleMessageSaved(convoId, aliceMsg) }
        assertTrue("Alice save failed: ${aliceSaveRes.exceptionOrNull()?.stackTraceToString()}", aliceSaveRes.isSuccess)

        // Switch to Bob, react & save, and verify Bob cannot tamper with Alice's reaction or savedBy entry
        auth.signOut()
        signInTestUser(bobEmail)
        val bobObserved = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, bobUid).first { list ->
                val m = list.firstOrNull { it.id == msgId }
                m != null && m.reactions[aliceUid] == "❤️" && aliceUid in m.savedBy
            }
        }.first { it.id == msgId }

        val bobReactRes = withTimeout(OP_TIMEOUT_MS) { chatRepo.toggleMessageReaction(convoId, bobObserved, "🔥") }
        assertTrue("Bob react failed: ${bobReactRes.exceptionOrNull()?.stackTraceToString()}", bobReactRes.isSuccess)
        val bobSaveRes = withTimeout(OP_TIMEOUT_MS) { chatRepo.toggleMessageSaved(convoId, bobObserved) }
        assertTrue("Bob save failed: ${bobSaveRes.exceptionOrNull()?.stackTraceToString()}", bobSaveRes.isSuccess)

        val afterBobActions = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, bobUid).first { list ->
                val m = list.firstOrNull { it.id == msgId }
                m != null && m.reactions[bobUid] == "🔥" && bobUid in m.savedBy
            }
        }.first { it.id == msgId }
        assertEquals("❤️", afterBobActions.reactions[aliceUid])
        assertEquals("🔥", afterBobActions.reactions[bobUid])
        assertTrue(aliceUid in afterBobActions.savedBy && bobUid in afterBobActions.savedBy)

        // Toggle Bob's reaction off while keeping Alice's reaction intact
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.toggleMessageReaction(convoId, afterBobActions, "🔥").isSuccess })
        val afterBobUnreact = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, bobUid).first { list ->
                val m = list.firstOrNull { it.id == msgId }
                m != null && bobUid !in m.reactions
            }
        }.first { it.id == msgId }
        assertEquals("❤️", afterBobUnreact.reactions[aliceUid])

        // Cross-user tamper checks fail with PERMISSION_DENIED
        val tamperReactionErr = withTimeout(OP_TIMEOUT_MS) {
            runCatching {
                firestore.collection("conversations").document(convoId)
                    .collection("messages").document(msgId)
                    .update("reactions.$aliceUid", "👎")
                    .await()
            }
        }
        assertTrue(tamperReactionErr.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            tamperReactionErr.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        val tamperSavedErr = withTimeout(OP_TIMEOUT_MS) {
            runCatching {
                firestore.collection("conversations").document(convoId)
                    .collection("messages").document(msgId)
                    .update("savedBy", listOf(bobUid))
                    .await()
            }
        }
        assertTrue(tamperSavedErr.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            tamperSavedErr.exceptionOrNull()?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun unfriendLocationSharingAndCallCameraToggle_persistAndEnforceRules(): Unit = runBlocking {
        val tag = runTag()
        val aliceEmail = "loc_alice_$tag@studyverse.test"
        val bobEmail = "loc_bob_$tag@studyverse.test"
        val profileRepo = FirestoreUserProfileRepository(firestore, auth)
        val chatRepo = FirestoreFriendsChatRepository(firestore, auth)
        val signaling = FirestoreCallSignaling(firestore, auth)

        val aliceUid = signInTestUser(aliceEmail, "Alice Loc")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val alicePublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(aliceUid).first { it != null }
        }!!

        auth.signOut()
        val bobUid = signInTestUser(bobEmail, "Bob Loc")
        assertTrue(withTimeout(OP_TIMEOUT_MS) { profileRepo.ensureUserProfile(checkNotNull(auth.currentUser)).isSuccess })
        val bobPublic = withTimeout(FLOW_TIMEOUT_MS) {
            profileRepo.observePublicProfile(bobUid).first { it != null }
        }!!

        // 1. Become friends via request & accept, then verify unfriendPeer removes friendship
        val reqId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendFriendRequest(bobPublic, alicePublic).getOrThrow()
        }
        auth.signOut()
        signInTestUser(aliceEmail)
        val pendingReq = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeFriendRequests(aliceUid).first { list -> list.any { it.id == reqId } }
        }.first { it.id == reqId }
        val convoId = withTimeout(OP_TIMEOUT_MS) { chatRepo.acceptFriendRequest(pendingReq).getOrThrow() }
        val participants = listOf(aliceUid, bobUid).sorted()

        withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeFriendships(aliceUid).first { list -> list.any { it.id == convoId } }
        }
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.unfriendPeer(bobUid).isSuccess })
        val afterUnfriend = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeFriendships(aliceUid).first { list -> list.none { it.id == convoId } }
        }
        assertTrue(afterUnfriend.none { it.id == convoId })

        // 2. Send current & live location messages, update live location, and stop sharing
        val currentLocId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendLocationMessage(
                conversationId = convoId,
                participantUids = participants,
                latitude = 28.6139,
                longitude = 77.2090,
                label = "India Gate, New Delhi",
                isLiveLocation = false,
                liveLocationDurationMinutes = null
            ).getOrThrow()
        }
        val liveLocId = withTimeout(OP_TIMEOUT_MS) {
            chatRepo.sendLocationMessage(
                conversationId = convoId,
                participantUids = participants,
                latitude = 28.5355,
                longitude = 77.3910,
                label = "Noida City Centre",
                isLiveLocation = true,
                liveLocationDurationMinutes = 15
            ).getOrThrow()
        }
        assertTrue(
            withTimeout(OP_TIMEOUT_MS) {
                chatRepo.updateLiveLocation(
                    conversationId = convoId,
                    messageId = liveLocId,
                    latitude = 28.5400,
                    longitude = 77.3950,
                    label = "Sector 32, Noida"
                ).isSuccess
            }
        )

        auth.signOut()
        signInTestUser(bobEmail)
        val bobSawLocations = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, bobUid).first { msgs ->
                val cur = msgs.firstOrNull { it.id == currentLocId }
                val live = msgs.firstOrNull { it.id == liveLocId }
                cur != null && live != null && live.locationLabel == "Sector 32, Noida"
            }
        }
        val liveMsg = bobSawLocations.first { it.id == liveLocId }
        assertTrue(liveMsg.isLiveLocation)
        assertEquals(28.5400, liveMsg.locationLat ?: 0.0, 0.0001)

        // Alice stops live sharing and Bob observes isLiveLocation = false
        auth.signOut()
        signInTestUser(aliceEmail)
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.stopLiveLocation(convoId, liveLocId).isSuccess })

        auth.signOut()
        signInTestUser(bobEmail)
        val stoppedLive = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeMessages(convoId, bobUid).first { msgs ->
                msgs.firstOrNull { it.id == liveLocId }?.isLiveLocation == false
            }
        }.first { it.id == liveLocId }
        assertFalse(stoppedLive.isLiveLocation)

        // 3. Call camera state sync over /calls/{callId}
        auth.signOut()
        signInTestUser(aliceEmail)
        val callId = withTimeout(OP_TIMEOUT_MS) {
            signaling.createOutgoingCall(
                callerName = "Alice Loc",
                calleeUid = bobUid,
                calleeName = "Bob Loc",
                conversationId = convoId,
                callType = CallMediaType.VIDEO,
                offerSdp = "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n"
            ).getOrThrow()
        }
        assertTrue(withTimeout(OP_TIMEOUT_MS) { chatRepo.updateCallCameraEnabled(callId, isCaller = true, enabled = false).isSuccess })

        auth.signOut()
        signInTestUser(bobEmail)
        val remoteCamOff = withTimeout(FLOW_TIMEOUT_MS) {
            chatRepo.observeRemoteCallCameraEnabled(callId, isCaller = false).first { !it }
        }
        assertFalse(remoteCamOff)
    }

    private companion object {
        const val OP_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}

