const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const path = require("node:path");
const firebaseCompat = require(
  path.join(
    path.dirname(require.resolve("@firebase/rules-unit-testing/package.json")),
    "node_modules/firebase/compat/app"
  )
);
require(
  path.join(
    path.dirname(require.resolve("@firebase/rules-unit-testing/package.json")),
    "node_modules/firebase/compat/firestore"
  )
);
const serverTimestamp = () =>
  firebaseCompat.firestore.FieldValue.serverTimestamp();
const deleteField = () =>
  firebaseCompat.firestore.FieldValue.delete();

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function directoryDoc(uid, username, displayName) {
  return {
    uid,
    username,
    usernameLower: username.toLowerCase(),
    displayName,
    showOnlineStatus: true,
    showLastSeen: true,
    isOnline: true,
    lastSeenAt: serverTimestamp(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

function privateProfileDoc(uid, email) {
  return {
    uid,
    email,
    emailVerified: true,
    allowFriendRequests: true,
    showOnlineStatus: true,
    showLastSeen: true,
    dailyGoalMinutes: 45,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

test("Unauthenticated users are blocked from all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("user_directory").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("private").doc("profile").get());
  await assertFails(unauth.collection("friend_requests").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get());
});

test("User profile PII isolation and directory security", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("user_directory").doc(ALICE_UID).set(directoryDoc(ALICE_UID, "alice_study", "Alice"))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("profile").set(
      privateProfileDoc(ALICE_UID, "alice@studyverse.app")
    )
  );

  // Bob can search public directory (no PII)
  await assertSucceeds(bob.collection("user_directory").doc(ALICE_UID).get());
  // Bob CANNOT read or write Alice's private PII profile
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("private").doc("profile").get()
  );
  await assertFails(
    bob.collection("user_directory").doc(ALICE_UID).update({ displayName: "Hacked" })
  );

  // Alice can update her own bio, photoUrl, coverPhotoUrl, streakDays, and xpPoints
  await assertSucceeds(
    alice.collection("user_directory").doc(ALICE_UID).update({
      bio: "UPSC & Physics aspirant • Daily mock tests",
      photoUrl: "https://res.cloudinary.com/demo/image/upload/avatar.jpg",
      coverPhotoUrl: "https://res.cloudinary.com/demo/image/upload/cover.jpg",
      streakDays: 5,
      xpPoints: 275,
      updatedAt: serverTimestamp(),
    })
  );

  // Oversized bio (> 150 chars) fails
  await assertFails(
    alice.collection("user_directory").doc(ALICE_UID).update({
      bio: "a".repeat(151),
      updatedAt: serverTimestamp(),
    })
  );

  // Ghost field shadow update fails
  await assertFails(
    alice.collection("user_directory").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      isAdmin: true,
      updatedAt: serverTimestamp(),
    })
  );
});

test("Friend request creation, acceptance, terminal lock, and query alignment", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await alice.collection("user_directory").doc(ALICE_UID).set(directoryDoc(ALICE_UID, "alice_sv", "Alice"));
  await bob.collection("user_directory").doc(BOB_UID).set(directoryDoc(BOB_UID, "bob_sv", "Bob"));

  const reqPayload = {
    senderUid: ALICE_UID,
    senderName: "Alice",
    senderUsername: "alice_sv",
    receiverUid: BOB_UID,
    receiverName: "Bob",
    receiverUsername: "bob_sv",
    participantUids: [ALICE_UID, BOB_UID],
    status: "pending",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  // Unfiltered list query fails
  await assertFails(alice.collection("friend_requests").get());

  // Valid request succeeds
  await assertSucceeds(alice.collection("friend_requests").doc("req_1").set(reqPayload));

  // Matching participant query succeeds for Alice and Bob, fails for Charlie
  await assertSucceeds(
    alice.collection("friend_requests").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(charlie.collection("friend_requests").doc("req_1").get());

  // Alice cannot accept her own sent request
  await assertFails(
    alice.collection("friend_requests").doc("req_1").update({
      status: "accepted",
      updatedAt: serverTimestamp(),
    })
  );

  // Bob accepts request
  await assertSucceeds(
    bob.collection("friend_requests").doc("req_1").update({
      status: "accepted",
      updatedAt: serverTimestamp(),
    })
  );

  // Terminal state lock prevents reverting accepted request
  await assertFails(
    bob.collection("friend_requests").doc("req_1").update({
      status: "rejected",
      updatedAt: serverTimestamp(),
    })
  );
});

test("Conversation and message isolation, read receipts, and soft delete", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const convoId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    alice.collection("conversations").doc(convoId).set({
      participantUids: [ALICE_UID, BOB_UID],
      userAUid: ALICE_UID,
      userAName: "Alice",
      userBUid: BOB_UID,
      userBName: "Bob",
      lastMessageText: "",
      lastMessageSenderUid: ALICE_UID,
      mutedByUids: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Charlie cannot read Alice & Bob's conversation or list messages unfiltered
  await assertFails(charlie.collection("conversations").doc(convoId).get());
  await assertFails(
    charlie.collection("conversations").doc(convoId).collection("messages").get()
  );

  // Alice sends message (Stage 1: sent only) with synced Aa fontStyle
  const msgRef = alice.collection("conversations").doc(convoId).collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      conversationId: convoId,
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Hello Bob! Ready to revise Physics?",
      fontStyle: "bold",
      messageType: "text",
      isDeleted: false,
      deliveredToUids: [ALICE_UID],
      readByUids: [ALICE_UID],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Oversized or non-string fontStyle is rejected
  await assertFails(
    alice.collection("conversations").doc(convoId).collection("messages").doc("msg_bad_font").set({
      conversationId: convoId,
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Bad font",
      fontStyle: "x".repeat(30),
      messageType: "text",
      isDeleted: false,
      readByUids: [ALICE_UID],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Charlie cannot read Alice & Bob's message directly or query Alice's messages
  await assertFails(
    charlie.collection("conversations").doc(convoId).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlie.collection("conversations").doc(convoId).collection("messages")
      .where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Alice (sender) cannot forge Bob's deliveredToUids or readByUids
  await assertFails(
    msgRef.update({
      deliveredToUids: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    msgRef.update({
      readByUids: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob can query messages, mark Stage 2 delivered without opening, then mark Stage 3 opened
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).collection("messages")
      .where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      deliveredToUids: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).update({
      lastMessageDeliveredToUids: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    alice.collection("conversations").doc(convoId).update({
      lastMessageReadByUids: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      readByUids: [ALICE_UID, BOB_UID],
      deliveredToUids: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).update({
      lastMessageReadByUids: [ALICE_UID, BOB_UID],
      lastMessageDeliveredToUids: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob CAN delete Alice's message for himself only (deletedFor)
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      deletedFor: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Alice can add herself to deletedFor as well
  await assertSucceeds(
    msgRef.update({
      deletedFor: [BOB_UID, ALICE_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Alice CANNOT remove Bob's UID from deletedFor
  await assertFails(
    msgRef.update({
      deletedFor: [ALICE_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Charlie (non-participant) CANNOT update deletedFor
  await assertFails(
    charlie.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      deletedFor: [BOB_UID, ALICE_UID, CHARLIE_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob CANNOT edit, soft-delete, or hard-delete Alice's message
  await assertFails(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      text: "Tampered by Bob",
      isEdited: true,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      text: "Deleted by attacker",
      isDeleted: true,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").delete()
  );

  // Alice CAN edit her own message with isEdited: true
  await assertSucceeds(
    msgRef.update({
      text: "Updated: join the Physics revision room at 8 PM",
      isEdited: true,
      updatedAt: serverTimestamp(),
    })
  );

  // Alice CANNOT edit a message without setting isEdited: true
  await assertFails(
    msgRef.update({
      text: "Silent unflagged edit",
      isEdited: false,
      updatedAt: serverTimestamp(),
    })
  );

  // Alice & Bob can set/remove their own reactions.{uid} and toggle their own savedBy entry
  await assertSucceeds(
    msgRef.update({
      [`reactions.${ALICE_UID}`]: "❤️",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      [`reactions.${BOB_UID}`]: "🔥",
      updatedAt: serverTimestamp(),
    })
  );
  // Bob CANNOT overwrite or delete Alice's reaction entry, nor write oversized strings
  await assertFails(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      [`reactions.${ALICE_UID}`]: "😂",
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      [`reactions.${BOB_UID}`]: "a".repeat(33),
      updatedAt: serverTimestamp(),
    })
  );
  // Charlie (non-participant) CANNOT react
  await assertFails(
    charlie.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      [`reactions.${CHARLIE_UID}`]: "👍",
      updatedAt: serverTimestamp(),
    })
  );
  // Bob CAN remove his own reaction
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      [`reactions.${BOB_UID}`]: deleteField(),
      updatedAt: serverTimestamp(),
    })
  );

  // Save in Chat (savedBy): Alice and Bob toggle only their own UIDs
  await assertSucceeds(
    msgRef.update({
      savedBy: [ALICE_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      savedBy: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  // Bob CANNOT remove Alice from savedBy, Charlie CANNOT add himself
  await assertFails(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      savedBy: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    charlie.collection("conversations").doc(convoId).collection("messages").doc("msg_1").update({
      savedBy: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Alice CAN silently hard-delete her own message for everyone
  await assertSucceeds(msgRef.delete());

  // Per-user Archive, Lock, and Temporary Delete (hiddenAt) on conversation doc
  const convoRef = alice.collection("conversations").doc(convoId);
  const bobConvoRef = bob.collection("conversations").doc(convoId);
  const charlieConvoRef = charlie.collection("conversations").doc(convoId);

  // Alice and Bob can archive/lock/hide for themselves without touching peer UIDs
  await assertSucceeds(
    convoRef.update({
      archivedBy: [ALICE_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobConvoRef.update({
      archivedBy: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  // Bob CANNOT remove Alice from archivedBy
  await assertFails(
    bobConvoRef.update({
      archivedBy: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  // Charlie (non-participant) CANNOT archive
  await assertFails(
    charlieConvoRef.update({
      archivedBy: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Alice locks and Bob locks separately
  await assertSucceeds(
    convoRef.update({
      lockedBy: [ALICE_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobConvoRef.update({
      lockedBy: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  // Alice CANNOT remove Bob from lockedBy
  await assertFails(
    convoRef.update({
      lockedBy: [],
      updatedAt: serverTimestamp(),
    })
  );

  // Alice sets hiddenAt for herself, Bob sets hiddenAt for himself via dotted field
  await assertSucceeds(
    convoRef.update({
      [`hiddenAt.${ALICE_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobConvoRef.update({
      [`hiddenAt.${BOB_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Bob CANNOT overwrite Alice's hiddenAt entry
  await assertFails(
    bobConvoRef.update({
      [`hiddenAt.${ALICE_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Charlie CANNOT add himself to hiddenAt
  await assertFails(
    charlieConvoRef.update({
      [`hiddenAt.${CHARLIE_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Typing status: Alice and Bob can set/clear only their own typingBy.{uid} timestamp
  await assertSucceeds(
    convoRef.update({
      [`typingBy.${ALICE_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobConvoRef.update({
      [`typingBy.${BOB_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Bob CANNOT overwrite or delete Alice's typingBy entry
  await assertFails(
    bobConvoRef.update({
      [`typingBy.${ALICE_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobConvoRef.update({
      [`typingBy.${ALICE_UID}`]: deleteField(),
      updatedAt: serverTimestamp(),
    })
  );
  // Charlie CANNOT inject himself into typingBy
  await assertFails(
    charlieConvoRef.update({
      [`typingBy.${CHARLIE_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Alice CAN clear her own typingBy entry or clear it alongside sending a message
  await assertSucceeds(
    convoRef.update({
      [`typingBy.${ALICE_UID}`]: deleteField(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobConvoRef.update({
      lastMessageText: "Finished typing!",
      lastMessageSenderUid: BOB_UID,
      lastMessageAt: serverTimestamp(),
      [`typingBy.${BOB_UID}`]: deleteField(),
      updatedAt: serverTimestamp(),
    })
  );

  // Recording status: Alice and Bob can set/clear only their own recordingBy.{uid} timestamp
  await assertSucceeds(
    convoRef.update({
      [`recordingBy.${ALICE_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobConvoRef.update({
      [`recordingBy.${BOB_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Bob CANNOT spoof or delete Alice's recordingBy entry
  await assertFails(
    bobConvoRef.update({
      [`recordingBy.${ALICE_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobConvoRef.update({
      [`recordingBy.${ALICE_UID}`]: deleteField(),
      updatedAt: serverTimestamp(),
    })
  );
  // Charlie CANNOT inject himself into recordingBy
  await assertFails(
    charlieConvoRef.update({
      [`recordingBy.${CHARLIE_UID}`]: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Alice CAN clear her own recordingBy entry and Bob CAN clear his atomically alongside sending a voice note
  await assertSucceeds(
    convoRef.update({
      [`recordingBy.${ALICE_UID}`]: deleteField(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobConvoRef.update({
      lastMessageText: "Voice note",
      lastMessageSenderUid: BOB_UID,
      lastMessageAt: serverTimestamp(),
      [`typingBy.${BOB_UID}`]: deleteField(),
      [`recordingBy.${BOB_UID}`]: deleteField(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("Blocks and write-only user reports", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("blocks").doc(BOB_UID).set({
      blockerUid: ALICE_UID,
      blockedUid: BOB_UID,
      reason: "Spam",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("blocks").get());

  await assertSucceeds(
    alice.collection("user_reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      reportedUid: BOB_UID,
      reason: "Harassment",
      details: "Inappropriate message",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(alice.collection("user_reports").doc("rep_1").get());
});

test("Study curriculum allows authenticated seed-once & read for 6 core tracks and blocks tampering", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  const cbsePayload = {
    categoryId: "cbse",
    title: "CBSE",
    lessons: [
      {
        id: "cbse_l1",
        title: "NCERT Linear Equations & Graphs",
        summary: "Core concept walkthrough with solved examples.",
        durationMinutes: 25,
      },
    ],
    mockTests: [
      {
        id: "cbse_m1",
        title: "CBSE Board Pattern Mock Test 1",
        questionCount: 30,
        durationMinutes: 40,
        difficulty: "Standard",
      },
    ],
    seededByUid: ALICE_UID,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  // Unauthenticated reads/writes are blocked
  await assertFails(unauth.collection("study_curriculum").doc("cbse").get());
  await assertFails(unauth.collection("study_curriculum").doc("cbse").set(cbsePayload));

  // Unfiltered list scraping is disabled
  await assertFails(alice.collection("study_curriculum").get());

  // Unsupported track ID or spoofed seededByUid or ghost field fails
  await assertFails(
    alice.collection("study_curriculum").doc("upsc").set({
      ...cbsePayload,
      categoryId: "upsc",
      title: "UPSC",
    })
  );
  await assertFails(
    alice.collection("study_curriculum").doc("cbse").set({
      ...cbsePayload,
      seededByUid: BOB_UID,
    })
  );
  await assertFails(
    alice.collection("study_curriculum").doc("cbse").set({
      ...cbsePayload,
      isAdmin: true,
    })
  );

  // Valid seed-on-first-load succeeds and any signed-in learner can read it
  await assertSucceeds(alice.collection("study_curriculum").doc("cbse").set(cbsePayload));
  await assertSucceeds(bob.collection("study_curriculum").doc("cbse").get());

  // Immutability prevents overwriting or deleting seeded curriculum
  await assertFails(
    bob.collection("study_curriculum").doc("cbse").update({ title: "Tampered CBSE" })
  );
  await assertFails(alice.collection("study_curriculum").doc("cbse").delete());
});

test("Chat messages support HTTPS media attachments and reject insecure or incomplete media", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const convoId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    alice.collection("conversations").doc(convoId).set({
      participantUids: [ALICE_UID, BOB_UID],
      userAUid: ALICE_UID,
      userAName: "Alice",
      userBUid: BOB_UID,
      userBName: "Bob",
      lastMessageText: "",
      lastMessageSenderUid: ALICE_UID,
      mutedByUids: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Valid HTTPS image message succeeds
  const imgRef = alice.collection("conversations").doc(convoId).collection("messages").doc("msg_img");
  await assertSucceeds(
    imgRef.set({
      conversationId: convoId,
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Shared photo: notes.png",
      messageType: "image",
      mediaUrl: "https://res.cloudinary.com/demo/image/upload/v1/notes.png",
      mediaName: "notes.png",
      mediaMimeType: "image/png",
      mediaSizeBytes: 245760,
      isDeleted: false,
      readByUids: [ALICE_UID],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Valid HTTPS document & voice_note messages succeed
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).collection("messages").doc("msg_doc").set({
      conversationId: convoId,
      senderUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Shared document: syllabus.pdf",
      messageType: "document",
      mediaUrl: "https://res.cloudinary.com/demo/raw/upload/v1/syllabus.pdf",
      mediaName: "syllabus.pdf",
      mediaMimeType: "application/pdf",
      mediaSizeBytes: 512000,
      isDeleted: false,
      readByUids: [BOB_UID],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Owner CANNOT soft-delete a media message without clearing media fields
  await assertFails(
    imgRef.update({
      text: "This message was deleted",
      isDeleted: true,
      updatedAt: serverTimestamp(),
    })
  );

  // Owner CAN Delete for Everyone on a media message when clearing media URLs & metadata
  await assertSucceeds(
    imgRef.update({
      text: "This message was deleted",
      isDeleted: true,
      mediaUrl: deleteField(),
      mediaName: deleteField(),
      mediaMimeType: deleteField(),
      mediaSizeBytes: deleteField(),
      updatedAt: serverTimestamp(),
    })
  );

  // Non-HTTPS mediaUrl is rejected
  await assertFails(
    alice.collection("conversations").doc(convoId).collection("messages").doc("msg_http").set({
      conversationId: convoId,
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Insecure link",
      messageType: "video",
      mediaUrl: "http://insecure.example.com/clip.mp4",
      mediaName: "clip.mp4",
      mediaMimeType: "video/mp4",
      mediaSizeBytes: 1024000,
      isDeleted: false,
      readByUids: [ALICE_UID],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Missing media metadata on non-text message is rejected
  await assertFails(
    alice.collection("conversations").doc(convoId).collection("messages").doc("msg_missing").set({
      conversationId: convoId,
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Missing URL",
      messageType: "voice_note",
      isDeleted: false,
      readByUids: [ALICE_UID],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("Study reels enforce auth reads, creator publish, self-only like/save toggles, and seed protection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  const userReelPayload = (uid, isSeed = false) => ({
    creatorUid: uid,
    creatorName: "Alice",
    title: "Newton's 2nd Law in 45s",
    description: "Force equals rate of change of momentum for Class 11 & JEE.",
    subjectLabel: "Physics • STEM",
    categoryTab: "FOR_YOU",
    videoUrl: "https://storage.googleapis.com/exoplayer-test-media-0/shortform_1.mp4",
    likedByUids: [],
    savedByUids: [],
    commentCount: 0,
    isCuratedSeed: isSeed,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });

  // Unauthenticated reads/writes blocked
  await assertFails(unauth.collection("reels").get());
  await assertFails(unauth.collection("reels").doc("reel_unauth").set(userReelPayload(ALICE_UID)));

  // Spoofed creatorUid or non-HTTPS videoUrl blocked
  await assertFails(alice.collection("reels").doc("reel_spoof").set(userReelPayload(BOB_UID)));
  await assertFails(
    alice.collection("reels").doc("reel_http").set({
      ...userReelPayload(ALICE_UID),
      videoUrl: "http://example.com/lesson.mp4",
    })
  );

  // Seeded reel creation & non-seed reel creation by Alice succeed
  await assertSucceeds(alice.collection("reels").doc("seed_physics").set(userReelPayload(ALICE_UID, true)));
  await assertSucceeds(alice.collection("reels").doc("reel_alice_1").set(userReelPayload(ALICE_UID, false)));

  // Bob can read reels list
  await assertSucceeds(bob.collection("reels").get());

  // Bob can like & bookmark Alice's reel using only his own UID
  await assertSucceeds(
    bob.collection("reels").doc("reel_alice_1").update({
      likedByUids: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bob.collection("reels").doc("reel_alice_1").update({
      savedByUids: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob CANNOT inject Charlie's UID into likedByUids or edit title/videoUrl
  await assertFails(
    bob.collection("reels").doc("reel_alice_1").update({
      likedByUids: [BOB_UID, CHARLIE_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    bob.collection("reels").doc("reel_alice_1").update({
      title: "Hijacked Reel",
      updatedAt: serverTimestamp(),
    })
  );

  // Bob can remove only his own like
  await assertSucceeds(
    bob.collection("reels").doc("reel_alice_1").update({
      likedByUids: [],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob CANNOT delete Alice's reel; Alice CAN delete her own non-seed reel, NOT a curated seed reel
  await assertFails(bob.collection("reels").doc("reel_alice_1").delete());
  await assertFails(alice.collection("reels").doc("seed_physics").delete());
  await assertSucceeds(alice.collection("reels").doc("reel_alice_1").delete());
});

test("WebRTC call signaling enforces participant isolation, offer/answer exchange, terminal lock, and ICE rules", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const callRefAlice = alice.collection("calls").doc("call_1");
  const callRefBob = bob.collection("calls").doc("call_1");
  const callRefCharlie = charlie.collection("calls").doc("call_1");

  const validCallPayload = {
    callerUid: ALICE_UID,
    callerName: "Alice",
    calleeUid: BOB_UID,
    calleeName: "Bob",
    participantUids: [ALICE_UID, BOB_UID],
    conversationId: `${ALICE_UID}_${BOB_UID}`,
    callType: "VIDEO",
    status: "calling",
    offerSdp: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
    offerType: "offer",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  // Unauthenticated access or spoofed callerUid or initial accepted state fails
  await assertFails(unauth.collection("calls").doc("call_1").get());
  await assertFails(unauth.collection("calls").doc("call_1").set(validCallPayload));
  await assertFails(
    alice.collection("calls").doc("call_spoof").set({
      ...validCallPayload,
      callerUid: BOB_UID,
    })
  );
  await assertFails(
    alice.collection("calls").doc("call_init_accepted").set({
      ...validCallPayload,
      status: "accepted",
    })
  );

  // Alice places call in 'calling' state
  await assertSucceeds(callRefAlice.set(validCallPayload));

  // Alice cannot self-acknowledge 'calling' -> 'ringing'
  await assertFails(
    callRefAlice.update({
      status: "ringing",
      updatedAt: serverTimestamp(),
    })
  );

  // Charlie cannot read call or insert ICE candidates
  await assertFails(callRefCharlie.get());
  await assertFails(
    charlie.collection("calls").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    callRefCharlie.collection("candidates").doc("ice_charlie").set({
      callId: "call_1",
      senderUid: CHARLIE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.0.2.1 54321 typ host",
      createdAt: serverTimestamp(),
    })
  );

  // Alice cannot self-accept her outgoing call
  await assertFails(
    callRefAlice.update({
      status: "accepted",
      answerSdp: "v=0 self-answer",
      answerType: "answer",
      updatedAt: serverTimestamp(),
    })
  );

  // Bob queries incoming call (both participantUids and single-field calleeUid queries), acknowledges 'ringing', and accepts
  await assertSucceeds(
    bob.collection("calls").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bob.collection("calls").where("calleeUid", "==", BOB_UID).get()
  );
  await assertFails(
    charlie.collection("calls").where("calleeUid", "==", BOB_UID).get()
  );
  await assertSucceeds(
    callRefBob.update({
      status: "ringing",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    callRefBob.update({
      status: "accepted",
      answerSdp: "v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n",
      answerType: "answer",
      updatedAt: serverTimestamp(),
    })
  );

  // Alice and Bob exchange append-only ICE candidates
  await assertSucceeds(
    callRefAlice.collection("candidates").doc("ice_a1").set({
      callId: "call_1",
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.0.2.1 50000 typ host",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    callRefBob.collection("candidates").doc("ice_b1").set({
      callId: "call_1",
      senderUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:2 1 UDP 2122252543 198.51.100.2 50001 typ srflx",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    callRefBob.collection("candidates").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    callRefAlice.collection("candidates").doc("ice_a1").update({ candidate: "tampered" })
  );
  await assertFails(callRefAlice.collection("candidates").doc("ice_a1").delete());

  // Alice ends call, locking terminal state
  await assertSucceeds(
    callRefAlice.update({
      status: "ended",
      endedByUid: ALICE_UID,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    callRefBob.update({
      status: "accepted",
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(callRefAlice.delete());
});

test("Unfriending, location sharing, live location updates, and call camera toggle rules", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const pairId = `${ALICE_UID}_${BOB_UID}`;

  // Friendship create & unfriend delete
  const friendshipRefAlice = alice.collection("friendships").doc(pairId);
  const friendshipRefBob = bob.collection("friendships").doc(pairId);
  const friendshipRefCharlie = charlie.collection("friendships").doc(pairId);
  await assertSucceeds(
    friendshipRefAlice.set({
      participantUids: [ALICE_UID, BOB_UID],
      userAUid: ALICE_UID,
      userBUid: BOB_UID,
      createdByUid: ALICE_UID,
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(friendshipRefCharlie.delete());
  await assertSucceeds(friendshipRefBob.delete());

  // Conversation setup
  await assertSucceeds(
    alice.collection("conversations").doc(pairId).set({
      participantUids: [ALICE_UID, BOB_UID],
      userAUid: ALICE_UID,
      userAName: "Alice",
      userBUid: BOB_UID,
      userBName: "Bob",
      lastMessageText: "",
      lastMessageSenderUid: ALICE_UID,
      mutedByUids: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Current location message succeeds
  const currentLocRef = alice.collection("conversations").doc(pairId).collection("messages").doc("loc_current");
  await assertSucceeds(
    currentLocRef.set({
      conversationId: pairId,
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Connaught Place, New Delhi",
      messageType: "location",
      locationLat: 28.6315,
      locationLng: 77.2167,
      locationLabel: "Connaught Place, New Delhi",
      isLiveLocation: false,
      isDeleted: false,
      readByUids: [ALICE_UID],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Live location message with valid future expiry succeeds
  const futureExpiry = firebaseCompat.firestore.Timestamp.fromMillis(Date.now() + 15 * 60 * 1000);
  const liveLocRefAlice = alice.collection("conversations").doc(pairId).collection("messages").doc("loc_live");
  const liveLocRefBob = bob.collection("conversations").doc(pairId).collection("messages").doc("loc_live");
  await assertSucceeds(
    liveLocRefAlice.set({
      conversationId: pairId,
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Sector 18, Noida",
      messageType: "location",
      locationLat: 28.5708,
      locationLng: 77.3261,
      locationLabel: "Sector 18, Noida",
      isLiveLocation: true,
      liveLocationExpiresAt: futureExpiry,
      isDeleted: false,
      readByUids: [ALICE_UID],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Sender can update live coordinates while active
  await assertSucceeds(
    liveLocRefAlice.update({
      locationLat: 28.5720,
      locationLng: 77.3280,
      locationLabel: "Sector 18 Metro",
      text: "Sector 18 Metro",
      updatedAt: serverTimestamp(),
    })
  );

  // Peer CANNOT tamper with Alice's live location coordinates
  await assertFails(
    liveLocRefBob.update({
      locationLat: 19.0760,
      locationLng: 72.8777,
      locationLabel: "Spoofed Mumbai",
      text: "Spoofed Mumbai",
      updatedAt: serverTimestamp(),
    })
  );

  // Sender can stop live location sharing cleanly
  await assertSucceeds(
    liveLocRefAlice.update({
      isLiveLocation: false,
      updatedAt: serverTimestamp(),
    })
  );

  // After stopping live location, coordinate updates are blocked
  await assertFails(
    liveLocRefAlice.update({
      locationLat: 28.5800,
      locationLng: 77.3300,
      updatedAt: serverTimestamp(),
    })
  );

  // Call session camera toggle rules (caller/callee isolated, status untouched)
  const callAlice = alice.collection("calls").doc("call_cam_1");
  const callBob = bob.collection("calls").doc("call_cam_1");
  await assertSucceeds(
    callAlice.set({
      callerUid: ALICE_UID,
      callerName: "Alice",
      calleeUid: BOB_UID,
      calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      conversationId: pairId,
      callType: "VIDEO",
      status: "ringing",
      offerSdp: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      offerType: "offer",
      callerCameraEnabled: true,
      calleeCameraEnabled: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    callBob.update({
      status: "accepted",
      answerSdp: "v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n",
      answerType: "answer",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    callAlice.update({
      callerCameraEnabled: false,
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    callBob.update({
      calleeCameraEnabled: false,
      updatedAt: serverTimestamp(),
    })
  );
  // Caller cannot overwrite calleeCameraEnabled
  await assertFails(
    callAlice.update({
      calleeCameraEnabled: true,
      updatedAt: serverTimestamp(),
    })
  );

  // Caller and callee can each toggle only their own mute state
  await assertSucceeds(
    callAlice.update({
      callerMuted: true,
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    callBob.update({
      calleeMuted: true,
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    callAlice.update({
      callerMuted: false,
      updatedAt: serverTimestamp(),
    })
  );
  // Cross-participant and third-party mute tampering is blocked
  await assertFails(
    callAlice.update({
      calleeMuted: false,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    callBob.update({
      callerMuted: true,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    charlie.collection("calls").doc("call_cam_1").update({
      callerMuted: true,
      updatedAt: serverTimestamp(),
    })
  );
});

test("AI Tutor cloud sessions and messages enforce strict owner isolation and schema validation", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  const sessionId = "s_algebra_001";
  const aliceSessionRef = alice
    .collection("users")
    .doc(ALICE_UID)
    .collection("ai_sessions")
    .doc(sessionId);
  const bobAliceSessionRef = bob
    .collection("users")
    .doc(ALICE_UID)
    .collection("ai_sessions")
    .doc(sessionId);

  const validSessionPayload = {
    ownerUid: ALICE_UID,
    title: "Quadratic Equations Step-by-Step",
    subject: "Mathematics",
    lastMessagePreview: "Explain completing the square",
    messageCount: 1,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  // Unauthenticated access blocked
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("ai_sessions").get()
  );
  await assertFails(
    unauth
      .collection("users")
      .doc(ALICE_UID)
      .collection("ai_sessions")
      .doc(sessionId)
      .set(validSessionPayload)
  );

  // Empty sessions list query succeeds for owner (does not inspect existing())
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("ai_sessions")
      .orderBy("updatedAt", "desc")
      .limit(50)
      .get()
  );

  // Spoofed ownerUid, ghost field, or oversized title fails
  await assertFails(
    aliceSessionRef.set({
      ...validSessionPayload,
      ownerUid: BOB_UID,
    })
  );
  await assertFails(
    aliceSessionRef.set({
      ...validSessionPayload,
      extraField: "hack",
    })
  );
  await assertFails(
    aliceSessionRef.set({
      ...validSessionPayload,
      title: "x".repeat(121),
    })
  );

  // Owner creates session and first user message
  await assertSucceeds(aliceSessionRef.set(validSessionPayload));

  const userMsgRef = aliceSessionRef.collection("messages").doc("m_user_1");
  await assertSucceeds(
    userMsgRef.set({
      ownerUid: ALICE_UID,
      sessionId,
      role: "user",
      text: "Explain completing the square for x^2 + 6x + 5 = 0",
      subjectTag: "Mathematics",
      attachmentNames: ["algebra_notes.pdf"],
      createdAt: serverTimestamp(),
    })
  );

  // Owner saves assistant reply and updates session metadata with increment
  const assistantMsgRef = aliceSessionRef.collection("messages").doc("m_ai_1");
  await assertSucceeds(
    assistantMsgRef.set({
      ownerUid: ALICE_UID,
      sessionId,
      role: "assistant",
      text: "1. x^2 + 6x = -5\n2. Add (6/2)^2 = 9 to both sides: (x + 3)^2 = 4\n3. x = -1 or x = -5.",
      subjectTag: "Mathematics",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceSessionRef.update({
      lastMessagePreview: "1. x^2 + 6x = -5",
      messageCount: firebaseCompat.firestore.FieldValue.increment(1),
      updatedAt: serverTimestamp(),
    })
  );

  // Owner queries sessions and messages cleanly (matches Kotlin queries)
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("ai_sessions")
      .orderBy("updatedAt", "desc")
      .limit(50)
      .get()
  );
  await assertSucceeds(
    aliceSessionRef.collection("messages").orderBy("createdAt", "asc").limit(200).get()
  );

  // Bob CANNOT read, list, create, update, or delete Alice's AI sessions or messages
  await assertFails(bobAliceSessionRef.get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("ai_sessions").get()
  );
  await assertFails(bobAliceSessionRef.collection("messages").get());
  await assertFails(
    bobAliceSessionRef.collection("messages").doc("m_user_1").get()
  );
  await assertFails(
    bobAliceSessionRef.update({
      title: "Hijacked",
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobAliceSessionRef.collection("messages").doc("m_bob_inject").set({
      ownerUid: BOB_UID,
      sessionId,
      role: "user",
      text: "Injected message",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(bobAliceSessionRef.delete());

  // Invalid message role, empty text, or mutated createdAt rejected
  await assertFails(
    aliceSessionRef.collection("messages").doc("m_bad_role").set({
      ownerUid: ALICE_UID,
      sessionId,
      role: "system_admin",
      text: "Invalid role",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    aliceSessionRef.collection("messages").doc("m_empty").set({
      ownerUid: ALICE_UID,
      sessionId,
      role: "user",
      text: "",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    aliceSessionRef.update({
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Owner can delete messages and session cleanly
  await assertSucceeds(userMsgRef.delete());
  await assertSucceeds(assistantMsgRef.delete());
  await assertSucceeds(aliceSessionRef.delete());
});

test("Per-friend conversation chatTheme updates allow participants and block outsiders or invalid values", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const convoId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    alice.collection("conversations").doc(convoId).set({
      participantUids: [ALICE_UID, BOB_UID],
      userAUid: ALICE_UID,
      userAName: "Alice",
      userBUid: BOB_UID,
      userBName: "Bob",
      lastMessageText: "Hey!",
      lastMessageSenderUid: ALICE_UID,
      mutedByUids: [],
      chatTheme: "default",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Alice can switch theme to Love
  await assertSucceeds(
    alice.collection("conversations").doc(convoId).update({
      chatTheme: "love",
      updatedAt: serverTimestamp(),
    })
  );

  // Bob can switch theme to Midnight
  await assertSucceeds(
    bob.collection("conversations").doc(convoId).update({
      chatTheme: "midnight",
      updatedAt: serverTimestamp(),
    })
  );

  // Invalid theme ID is rejected
  await assertFails(
    alice.collection("conversations").doc(convoId).update({
      chatTheme: "neon_invalid",
      updatedAt: serverTimestamp(),
    })
  );

  // Non-participant Charlie cannot change theme
  await assertFails(
    charlie.collection("conversations").doc(convoId).update({
      chatTheme: "cute",
      updatedAt: serverTimestamp(),
    })
  );
});

test("Blocked peer can check own block status (get only) and participants can self-delete call history", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Alice blocks Bob
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("blocks").doc(BOB_UID).set({
      blockerUid: ALICE_UID,
      blockedUid: BOB_UID,
      reason: "Blocked from chat",
      createdAt: serverTimestamp(),
    })
  );

  // Bob can get ONLY his own block doc under Alice to display "You are unavailable to this user"
  await assertSucceeds(
    bob.collection("users").doc(ALICE_UID).collection("blocks").doc(BOB_UID).get()
  );
  // Bob CANNOT list Alice's blocks collection, and Charlie CANNOT read Bob's block doc
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("blocks").get()
  );
  await assertFails(
    charlie.collection("users").doc(ALICE_UID).collection("blocks").doc(BOB_UID).get()
  );

  // Terminal call per-user deletion (deletedBy)
  const callRefAlice = alice.collection("calls").doc("call_hist_1");
  const callRefBob = bob.collection("calls").doc("call_hist_1");
  const callRefCharlie = charlie.collection("calls").doc("call_hist_1");
  await assertSucceeds(
    callRefAlice.set({
      callerUid: ALICE_UID,
      callerName: "Alice",
      calleeUid: BOB_UID,
      calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      conversationId: `${ALICE_UID}_${BOB_UID}`,
      callType: "AUDIO",
      status: "ringing",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    callRefAlice.update({
      status: "ended",
      endedByUid: ALICE_UID,
      updatedAt: serverTimestamp(),
    })
  );

  // Alice can delete the ended call from her own activity list
  await assertSucceeds(
    callRefAlice.update({
      deletedBy: [ALICE_UID],
      updatedAt: serverTimestamp(),
    })
  );
  // Bob can also add himself to deletedBy without removing Alice
  await assertSucceeds(
    callRefBob.update({
      deletedBy: [ALICE_UID, BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  // Bob CANNOT remove Alice from deletedBy; Charlie CANNOT touch deletedBy
  await assertFails(
    callRefBob.update({
      deletedBy: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    callRefCharlie.update({
      deletedBy: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Orphaned accepted calls can also be self-deleted from history by participants only
  const acceptedCallAlice = alice.collection("calls").doc("call_hist_accepted");
  const acceptedCallBob = bob.collection("calls").doc("call_hist_accepted");
  const acceptedCallCharlie = charlie.collection("calls").doc("call_hist_accepted");
  await assertSucceeds(
    acceptedCallAlice.set({
      callerUid: ALICE_UID,
      callerName: "Alice",
      calleeUid: BOB_UID,
      calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      conversationId: `${ALICE_UID}_${BOB_UID}`,
      callType: "VIDEO",
      status: "ringing",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    acceptedCallBob.update({
      status: "accepted",
      answerSdp: "v=0\r\no=- 789 2 IN IP4 127.0.0.1\r\n",
      answerType: "answer",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    acceptedCallAlice.update({
      deletedBy: [ALICE_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    acceptedCallCharlie.update({
      deletedBy: [ALICE_UID, CHARLIE_UID],
      updatedAt: serverTimestamp(),
    })
  );
});

test("24-hour user_statuses creation, view tracking, expiry cap, and owner-only deletion", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  const expires24h = firebaseCompat.firestore.Timestamp.fromMillis(Date.now() + 24 * 60 * 60 * 1000);
  const expires48h = firebaseCompat.firestore.Timestamp.fromMillis(Date.now() + 48 * 60 * 60 * 1000);

  // Unauthenticated read/write denied
  await assertFails(unauth.collection("user_statuses").get());
  await assertFails(
    unauth.collection("user_statuses").doc("st_unauth").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      statusType: "text",
      text: "Hello",
      viewerUids: [],
      expiresAt: expires24h,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Expiry beyond 25h rejected
  await assertFails(
    alice.collection("user_statuses").doc("st_too_long").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      statusType: "text",
      text: "Too long expiry",
      viewerUids: [],
      expiresAt: expires48h,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Alice creates a valid 24h Shayari text status
  const statusRefAlice = alice.collection("user_statuses").doc("st_alice_1");
  const statusRefBob = bob.collection("user_statuses").doc("st_alice_1");
  await assertSucceeds(
    statusRefAlice.set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      statusType: "text",
      text: "Manzil unhi ko milti hai jinke sapno mein jaan hoti hai ✨",
      backgroundColorHex: "#4C1D95",
      viewerUids: [],
      expiresAt: expires24h,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Bob can read statuses and add himself to viewerUids
  await assertSucceeds(bob.collection("user_statuses").get());
  await assertSucceeds(
    statusRefBob.update({
      viewerUids: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob CANNOT tamper with Alice's status text or delete Alice's status
  await assertFails(
    statusRefBob.update({
      text: "Tampered",
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(statusRefBob.delete());

  // Alice CAN delete her own status
  await assertSucceeds(statusRefAlice.delete());
});

test("Study channels & communities discovery, privacy isolation, join/leave, and posts", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const pubRefAlice = alice.collection("study_channels").doc("ch_shayari_1");
  const pubRefBob = bob.collection("study_channels").doc("ch_shayari_1");
  const privRefAlice = alice.collection("study_channels").doc("ch_private_1");
  const privRefBob = bob.collection("study_channels").doc("ch_private_1");

  // Alice creates a public Shayari & Quotes channel
  await assertSucceeds(
    pubRefAlice.set({
      creatorUid: ALICE_UID,
      creatorName: "Alice",
      name: "Midnight Shayari Club",
      description: "Daily shayari, quotes & calm study motivation",
      category: "SHAYARI_QUOTES",
      iconEmoji: "🌙",
      coverColorHex: "#7C3AED",
      isPrivate: false,
      memberUids: [ALICE_UID],
      memberCount: 1,
      postCount: 0,
      lastPostPreview: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Alice creates a private study committee
  await assertSucceeds(
    privRefAlice.set({
      creatorUid: ALICE_UID,
      creatorName: "Alice",
      name: "UPSC Prelims Core Group",
      description: "Private revision notes",
      category: "STUDY_EXAM",
      iconEmoji: "📚",
      coverColorHex: "#1D4ED8",
      isPrivate: true,
      memberUids: [ALICE_UID],
      memberCount: 1,
      postCount: 0,
      lastPostPreview: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Bob can query public channels and his joined channels, but CANNOT read Alice's private channel
  await assertSucceeds(
    bob.collection("study_channels").where("isPrivate", "==", false).get()
  );
  await assertSucceeds(
    bob.collection("study_channels").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(privRefBob.get());

  // Bob CANNOT post before joining
  await assertFails(
    pubRefBob.collection("posts").doc("post_premature").set({
      channelId: "ch_shayari_1",
      authorUid: BOB_UID,
      authorName: "Bob",
      postType: "shayari",
      text: "Not a member yet",
      likedByUids: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Bob joins public channel
  await assertSucceeds(
    pubRefBob.update({
      memberUids: [ALICE_UID, BOB_UID],
      memberCount: 2,
      updatedAt: serverTimestamp(),
    })
  );

  // Bob CANNOT join Alice's private channel directly
  await assertFails(
    privRefBob.update({
      memberUids: [ALICE_UID, BOB_UID],
      memberCount: 2,
      updatedAt: serverTimestamp(),
    })
  );

  // Now Bob posts a Shayari inside the public channel and updates postCount/lastPostPreview
  const postRefBob = pubRefBob.collection("posts").doc("post_1");
  const postRefAlice = pubRefAlice.collection("posts").doc("post_1");
  await assertSucceeds(
    postRefBob.set({
      channelId: "ch_shayari_1",
      authorUid: BOB_UID,
      authorName: "Bob",
      postType: "shayari",
      text: "Waqt se lad kar jo naseeb badal de, insaan wahi jo apni taqdeer badal de.",
      accentColorHex: "#6D28D9",
      likedByUids: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    pubRefBob.update({
      postCount: 1,
      lastPostPreview: "Waqt se lad kar jo naseeb badal de...",
      updatedAt: serverTimestamp(),
    })
  );

  // Alice likes Bob's post; Charlie cannot forge Alice's like
  await assertSucceeds(
    postRefAlice.update({
      likedByUids: [ALICE_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    charlie.collection("study_channels").doc("ch_shayari_1").collection("posts").doc("post_1").update({
      likedByUids: [CHARLIE_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob cannot delete Alice's channel, but can delete his own post and leave
  await assertFails(pubRefBob.delete());
  await assertSucceeds(postRefBob.delete());
  await assertSucceeds(
    pubRefBob.update({
      memberUids: [ALICE_UID],
      memberCount: 1,
      updatedAt: serverTimestamp(),
    })
  );

  // Creator Alice can delete her channel
  await assertSucceeds(pubRefAlice.delete());
});

test("View-Once and View-Twice media messages enforce recipient-only viewCount increment up to maxViews", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  const convoId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    alice.collection("conversations").doc(convoId).set({
      participantUids: [ALICE_UID, BOB_UID],
      userAUid: ALICE_UID,
      userAName: "Alice",
      userBUid: BOB_UID,
      userBName: "Bob",
      lastMessageText: "",
      lastMessageSenderUid: ALICE_UID,
      mutedByUids: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Alice sends a 2x View Twice photo
  const msgRefAlice = alice.collection("conversations").doc(convoId).collection("messages").doc("msg_2x");
  const msgRefBob = bob.collection("conversations").doc(convoId).collection("messages").doc("msg_2x");
  await assertSucceeds(
    msgRefAlice.set({
      conversationId: convoId,
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Photo • 2x View",
      messageType: "image",
      mediaUrl: "https://res.cloudinary.com/demo/image/upload/sample.jpg",
      mediaName: "photo.jpg",
      mediaMimeType: "image/jpeg",
      mediaSizeBytes: 12345,
      maxViews: 2,
      viewCount: 0,
      isDeleted: false,
      isEdited: false,
      readByUids: [ALICE_UID],
      deletedFor: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Sender Alice CANNOT increment viewCount
  await assertFails(msgRefAlice.update({ viewCount: 1, updatedAt: serverTimestamp() }));

  // Recipient Bob CANNOT skip directly to 2
  await assertFails(msgRefBob.update({ viewCount: 2, updatedAt: serverTimestamp() }));

  // Recipient Bob increments viewCount 0 -> 1 -> 2
  await assertSucceeds(msgRefBob.update({ viewCount: 1, updatedAt: serverTimestamp() }));
  await assertSucceeds(msgRefBob.update({ viewCount: 2, updatedAt: serverTimestamp() }));

  // Exceeding maxViews (2 -> 3) is denied
  await assertFails(msgRefBob.update({ viewCount: 3, updatedAt: serverTimestamp() }));
});

test("Status privacy rules enforce ONLY_WITH allowedUids and EXCEPT excludedUids on direct get", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const expires24h = firebaseCompat.firestore.Timestamp.fromMillis(Date.now() + 24 * 60 * 60 * 1000);

  // Alice posts ONLY_WITH status shared exclusively with Bob
  await assertSucceeds(
    alice.collection("user_statuses").doc("st_only_bob").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      statusType: "text",
      text: "Secret revision checklist",
      viewerUids: [],
      privacyMode: "ONLY_WITH",
      allowedUids: [BOB_UID],
      excludedUids: [],
      expiresAt: expires24h,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(alice.collection("user_statuses").doc("st_only_bob").get());
  await assertSucceeds(bob.collection("user_statuses").doc("st_only_bob").get());
  await assertFails(charlie.collection("user_statuses").doc("st_only_bob").get());

  // Alice posts EXCEPT status hiding from Charlie
  await assertSucceeds(
    alice.collection("user_statuses").doc("st_except_charlie").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      statusType: "text",
      text: "Evening shayari",
      viewerUids: [],
      privacyMode: "EXCEPT",
      allowedUids: [],
      excludedUids: [CHARLIE_UID],
      expiresAt: expires24h,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(bob.collection("user_statuses").doc("st_except_charlie").get());
  await assertFails(charlie.collection("user_statuses").doc("st_except_charlie").get());
});

test("Friend story and note notifications enforce sender/recipient isolation and isRead-only updates", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertFails(unauth.collection("notifications").where("recipientId", "==", BOB_UID).get());
  await assertFails(
    unauth.collection("notifications").doc("notif_unauth").set({
      recipientId: BOB_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      type: "story",
      previewText: "Unauthorized",
      isRead: false,
      createdAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    alice.collection("notifications").doc("notif_story_bob").set({
      recipientId: BOB_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderPhoto: "https://example.com/alice.jpg",
      type: "story",
      previewText: "Posted a new photo story",
      isRead: false,
      createdAt: serverTimestamp(),
    })
  );

  await assertFails(
    alice.collection("notifications").doc("notif_self").set({
      recipientId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      type: "note",
      previewText: "Self note",
      isRead: false,
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    alice.collection("notifications").doc("notif_spoof").set({
      recipientId: BOB_UID,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      type: "note",
      previewText: "Spoofed",
      isRead: false,
      createdAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    bob.collection("notifications")
      .where("recipientId", "==", BOB_UID)
      .where("isRead", "==", false)
      .get()
  );

  await assertFails(charlie.collection("notifications").doc("notif_story_bob").get());
  await assertFails(charlie.collection("notifications").where("recipientId", "==", BOB_UID).get());
  await assertFails(charlie.collection("notifications").get());

  await assertFails(
    bob.collection("notifications").doc("notif_story_bob").update({ previewText: "Tampered" })
  );
  await assertSucceeds(
    bob.collection("notifications").doc("notif_story_bob").update({ isRead: true })
  );
});

test("Story likes enforce viewer privacy, self-only likedByUids & likes map, one-time notifiedLikeUids, and story_like notifications", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const expires24h = firebaseCompat.firestore.Timestamp.fromMillis(Date.now() + 24 * 60 * 60 * 1000);

  const stAlice = alice.collection("user_statuses").doc("st_like_1");
  const stBob = bob.collection("user_statuses").doc("st_like_1");
  const stCharlie = charlie.collection("user_statuses").doc("st_like_1");

  await assertSucceeds(
    stAlice.set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      statusType: "text",
      text: "Late night study session!",
      viewerUids: [],
      privacyMode: "EXCEPT",
      allowedUids: [],
      excludedUids: [CHARLIE_UID],
      expiresAt: expires24h,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Author Alice cannot self-like her own story
  await assertFails(
    stAlice.update({
      likedByUids: [ALICE_UID],
      [`likes.${ALICE_UID}`]: {
        uid: ALICE_UID,
        name: "Alice",
        likedAt: serverTimestamp(),
      },
      notifiedLikeUids: [ALICE_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Excluded Charlie cannot like Alice's story
  await assertFails(
    stCharlie.update({
      likedByUids: [CHARLIE_UID],
      [`likes.${CHARLIE_UID}`]: {
        uid: CHARLIE_UID,
        name: "Charlie",
        likedAt: serverTimestamp(),
      },
      notifiedLikeUids: [CHARLIE_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob likes Alice's story for the first time (sets likedByUids, likes.bob, notifiedLikeUids)
  await assertSucceeds(
    stBob.update({
      likedByUids: [BOB_UID],
      [`likes.${BOB_UID}`]: {
        uid: BOB_UID,
        name: "Bob",
        avatar: "https://example.com/bob.jpg",
        likedAt: serverTimestamp(),
      },
      notifiedLikeUids: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob sends first-time story_like notification to Alice with statusId
  await assertSucceeds(
    bob.collection("notifications").doc("notif_slike_st_like_1_bob").set({
      recipientId: ALICE_UID,
      senderId: BOB_UID,
      senderName: "Bob",
      senderPhoto: "https://example.com/bob.jpg",
      type: "story_like",
      statusId: "st_like_1",
      previewText: "Late night study session!",
      isRead: false,
      createdAt: serverTimestamp(),
    })
  );

  // Alice marks story_like notification as read
  await assertSucceeds(
    alice.collection("notifications").doc("notif_slike_st_like_1_bob").update({
      isRead: true,
    })
  );

  // Bob CANNOT spoof Charlie's UID in likes or likedByUids
  await assertFails(
    stBob.update({
      likedByUids: [BOB_UID, CHARLIE_UID],
      [`likes.${CHARLIE_UID}`]: {
        uid: CHARLIE_UID,
        name: "Charlie",
        likedAt: serverTimestamp(),
      },
      updatedAt: serverTimestamp(),
    })
  );

  // Bob CANNOT remove his UID from notifiedLikeUids while unliking
  await assertFails(
    stBob.update({
      likedByUids: [],
      [`likes.${BOB_UID}`]: deleteField(),
      notifiedLikeUids: [],
      updatedAt: serverTimestamp(),
    })
  );

  // Bob unlikes cleanly without touching notifiedLikeUids
  await assertSucceeds(
    stBob.update({
      likedByUids: [],
      [`likes.${BOB_UID}`]: deleteField(),
      updatedAt: serverTimestamp(),
    })
  );

  // Bob re-likes cleanly without touching notifiedLikeUids
  await assertSucceeds(
    stBob.update({
      likedByUids: [BOB_UID],
      [`likes.${BOB_UID}`]: {
        uid: BOB_UID,
        name: "Bob",
        likedAt: serverTimestamp(),
      },
      updatedAt: serverTimestamp(),
    })
  );
});

test("User root doc allows owner-only fcmToken registration and rejects spoofing/oversized tokens", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();

  const aliceUserRef = alice.collection("users").doc(ALICE_UID);
  const bobViewOfAliceRef = bob.collection("users").doc(ALICE_UID);

  // Alice can write her own fcmToken via merge
  await assertSucceeds(
    aliceUserRef.set(
      {
        fcmToken: "fcm_token_example_1234567890",
        fcmTokenUpdatedAt: serverTimestamp(),
      },
      { merge: true }
    )
  );

  // Alice can combine activeChatWithUid and fcmToken updates cleanly
  await assertSucceeds(
    aliceUserRef.set(
      {
        activeChatWithUid: BOB_UID,
        activeChatUpdatedAt: serverTimestamp(),
      },
      { merge: true }
    )
  );

  // Bob CANNOT overwrite Alice's fcmToken
  await assertFails(
    bobViewOfAliceRef.set(
      {
        fcmToken: "hijacked_token",
        fcmTokenUpdatedAt: serverTimestamp(),
      },
      { merge: true }
    )
  );

  // Unauthenticated access is denied
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).get()
  );

  // Oversized fcmToken (>512 chars) is rejected
  await assertFails(
    aliceUserRef.set(
      {
        fcmToken: "t".repeat(513),
        fcmTokenUpdatedAt: serverTimestamp(),
      },
      { merge: true }
    )
  );

  // Ghost field is rejected
  await assertFails(
    aliceUserRef.set(
      {
        fcmToken: "valid_token",
        fcmTokenUpdatedAt: serverTimestamp(),
        isAdmin: true,
      },
      { merge: true }
    )
  );
});

test("Dual Admin Lock grants full access to both verified admin emails and backup UID while blocking privilege escalation", async () => {
  const PRIMARY_ADMIN_EMAIL = "sabarealam23@gmail.com";
  const BACKUP_ADMIN_EMAIL = "sabrealam6390@gmail.com";
  const BACKUP_ADMIN_UID = "iX7B54JV5IQsOdMF0KcNK9EOlh93";

  const primaryAdmin = testEnv
    .authenticatedContext("primary_admin_uid", {
      email: PRIMARY_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const backupAdminByEmail = testEnv
    .authenticatedContext("backup_email_uid", {
      email: BACKUP_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const backupAdminByUid = testEnv
    .authenticatedContext(BACKUP_ADMIN_UID, {
      email: "unverified_alias@example.com",
      email_verified: false,
    })
    .firestore();

  const spoofedUnverifiedAdmin = testEnv
    .authenticatedContext("attacker_uid", {
      email: PRIMARY_ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  // Regular user Alice submits a safety report
  await assertSucceeds(
    alice.collection("reports").doc("rep_dual_1").set({
      reporterUid: ALICE_UID,
      reporterName: "Alice",
      reportedUid: BOB_UID,
      reportedName: "Bob",
      reason: "Spam",
      details: "Repeated off-topic links",
      timestamp: serverTimestamp(),
      status: "pending",
    })
  );

  // Regular user & unverified email spoof CANNOT read or resolve reports
  await assertFails(alice.collection("reports").get());
  await assertFails(alice.collection("reports").doc("rep_dual_1").get());
  await assertFails(spoofedUnverifiedAdmin.collection("reports").get());
  await assertFails(
    spoofedUnverifiedAdmin.collection("reports").doc("rep_dual_1").update({
      status: "resolved",
      resolvedAt: serverTimestamp(),
    })
  );

  // Primary Admin (verified email) can read, update, and resolve reports
  await assertSucceeds(primaryAdmin.collection("reports").get());
  await assertSucceeds(
    primaryAdmin.collection("reports").doc("rep_dual_1").update({
      status: "resolved",
      resolvedAt: serverTimestamp(),
    })
  );

  // Backup Admin (verified email) has full read/write/delete access
  await assertSucceeds(backupAdminByEmail.collection("reports").get());
  await assertSucceeds(
    backupAdminByEmail.collection("reports").doc("rep_dual_1").update({
      status: "pending",
    })
  );

  // Backup Admin (UID match even without verified email) has full read/write/delete access
  await assertSucceeds(backupAdminByUid.collection("reports").get());
  await assertSucceeds(
    backupAdminByUid.collection("reports").doc("rep_dual_1").update({
      status: "resolved",
      resolvedAt: serverTimestamp(),
    })
  );

  // Non-admin user CANNOT escalate their own role or isAdmin on users/{uid} (create or update)
  await assertFails(
    alice.collection("users").doc(ALICE_UID).set({
      role: "admin",
      isAdmin: true,
      fcmToken: "alice_token",
      fcmTokenUpdatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      fcmToken: "alice_token_v1",
      fcmTokenUpdatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "admin",
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
    })
  );
  await assertFails(
    spoofedUnverifiedAdmin.collection("users").doc(ALICE_UID).set(
      { role: "admin", isAdmin: true },
      { merge: true }
    )
  );

  // Both Primary Admin and Backup Admin CAN manage role/isAdmin on users/{uid}
  await assertSucceeds(
    primaryAdmin.collection("users").doc(ALICE_UID).set(
      { role: "moderator", isAdmin: false },
      { merge: true }
    )
  );
  await assertSucceeds(
    backupAdminByUid.collection("users").doc(ALICE_UID).set(
      { role: "member", isAdmin: false },
      { merge: true }
    )
  );
  await assertSucceeds(
    backupAdminByEmail.collection("users").doc(BOB_UID).set(
      { role: "admin", isAdmin: true },
      { merge: true }
    )
  );

  // Regular user can STILL update their own fcmToken via merge without touching admin-managed role/isAdmin
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(
      {
        fcmToken: "alice_token_v2",
        fcmTokenUpdatedAt: serverTimestamp(),
      },
      { merge: true }
    )
  );
  // Regular user still CANNOT mutate the existing role/isAdmin fields
  await assertFails(
    alice.collection("users").doc(ALICE_UID).set(
      {
        role: "admin",
        fcmToken: "alice_token_v3",
        fcmTokenUpdatedAt: serverTimestamp(),
      },
      { merge: true }
    )
  );

  // Backup Admin and Primary Admin can delete reports and manage cross-user documents
  await assertSucceeds(backupAdminByUid.collection("reports").doc("rep_dual_1").delete());
  await assertSucceeds(
    primaryAdmin.collection("users").doc(BOB_UID).delete()
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).delete());
});

test("Rate-limited moderation appeals enforce 1 appeal per penalty actionId, 300-char limit, owner-only read, and admin review", async () => {
  const PRIMARY_ADMIN_EMAIL = "sabarealam23@gmail.com";
  const BACKUP_ADMIN_UID = "iX7B54JV5IQsOdMF0KcNK9EOlh93";

  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const primaryAdmin = testEnv
    .authenticatedContext("primary_admin_uid", {
      email: PRIMARY_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const backupAdmin = testEnv
    .authenticatedContext(BACKUP_ADMIN_UID, {
      email: "backup@example.com",
      email_verified: false,
    })
    .firestore();

  // Seed penalized user docs for Alice
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      isSuspended: true,
      suspensionActionId: "susp_1001",
      suspensionReason: "Repeated off-topic spam",
      isBlocked: true,
      blockActionId: "block_2002",
      blockReason: "Severe chat violation",
      hasActiveWarning: true,
    });
    await adminDb.collection("user_directory").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      isSuspended: true,
      suspensionActionId: "susp_1001",
      isAdminBlocked: true,
      isBlocked: true,
      blockActionId: "block_2002",
      hasActiveWarning: true,
    });
  });

  const suspAppealId = `${ALICE_UID}_susp_1001`;
  const blockAppealId = `${ALICE_UID}_block_2002`;

  // Unauthenticated cannot read, list, or write appeals
  await assertFails(unauth.collection("moderation_appeals").get());
  await assertFails(unauth.collection("moderation_appeals").doc(suspAppealId).get());

  // Alice can check existence (get) on her own non-existent deterministic appeal doc before submitting
  await assertSucceeds(alice.collection("moderation_appeals").doc(suspAppealId).get());
  // Bob cannot get Alice's appeal doc (even before it exists)
  await assertFails(bob.collection("moderation_appeals").doc(suspAppealId).get());

  // Oversized message (>300 chars) fails
  await assertFails(
    alice.collection("moderation_appeals").doc(suspAppealId).set({
      uid: ALICE_UID,
      userName: "Alice",
      actionId: "susp_1001",
      actionType: "suspension",
      originalReason: "Repeated off-topic spam",
      appealMessage: "a".repeat(301),
      status: "pending",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Spoofed approved status on create fails
  await assertFails(
    alice.collection("moderation_appeals").doc(suspAppealId).set({
      uid: ALICE_UID,
      userName: "Alice",
      actionId: "susp_1001",
      actionType: "suspension",
      originalReason: "Repeated off-topic spam",
      appealMessage: "Please review my account.",
      status: "approved",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Random doc ID (not <uid>_<actionId>) fails to prevent bypassing 1-per-penalty limit
  await assertFails(
    alice.collection("moderation_appeals").doc("random_appeal_id").set({
      uid: ALICE_UID,
      userName: "Alice",
      actionId: "susp_1001",
      actionType: "suspension",
      originalReason: "Repeated off-topic spam",
      appealMessage: "Please review my account.",
      status: "pending",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Alice can submit 1 appeal for susp_1001
  await assertSucceeds(
    alice.collection("moderation_appeals").doc(suspAppealId).set({
      uid: ALICE_UID,
      userName: "Alice",
      actionId: "susp_1001",
      actionType: "suspension",
      originalReason: "Repeated off-topic spam",
      appealMessage: "I apologize and will strictly follow community guidelines.",
      status: "pending",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Duplicate appeal (update/overwrite) for same actionId fails for Alice
  await assertFails(
    alice.collection("moderation_appeals").doc(suspAppealId).set({
      uid: ALICE_UID,
      userName: "Alice",
      actionId: "susp_1001",
      actionType: "suspension",
      originalReason: "Repeated off-topic spam",
      appealMessage: "Second spam attempt.",
      status: "pending",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    alice.collection("moderation_appeals").doc(suspAppealId).update({
      appealMessage: "Edited message",
    })
  );
  await assertFails(
    alice.collection("moderation_appeals").doc(suspAppealId).delete()
  );

  // Alice can list her own appeals with uid filter and get her own appeal
  await assertSucceeds(
    alice.collection("moderation_appeals").where("uid", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    alice.collection("moderation_appeals").doc(suspAppealId).get()
  );

  // Bob cannot list all appeals, list Alice's appeals, or read Alice's appeal
  await assertFails(bob.collection("moderation_appeals").get());
  await assertFails(
    bob.collection("moderation_appeals").where("uid", "==", ALICE_UID).get()
  );
  await assertFails(bob.collection("moderation_appeals").doc(suspAppealId).get());

  // Alice can submit 1 appeal for a DIFFERENT penalty (block_2002)
  await assertSucceeds(
    alice.collection("moderation_appeals").doc(blockAppealId).set({
      uid: ALICE_UID,
      userName: "Alice",
      actionId: "block_2002",
      actionType: "block",
      originalReason: "Severe chat violation",
      appealMessage: "Please review this block.",
      status: "pending",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Admins can list all appeals, approve suspension appeal and clear penalty, or reject block appeal
  await assertSucceeds(primaryAdmin.collection("moderation_appeals").get());
  await assertSucceeds(
    primaryAdmin.collection("moderation_appeals").doc(suspAppealId).update({
      status: "approved",
      reviewedByAdminEmail: PRIMARY_ADMIN_EMAIL,
      reviewedAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    primaryAdmin.collection("users").doc(ALICE_UID).update({
      isSuspended: false,
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    primaryAdmin.collection("user_directory").doc(ALICE_UID).update({
      isSuspended: false,
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    backupAdmin.collection("moderation_appeals").doc(blockAppealId).update({
      status: "rejected",
      reviewedByAdminEmail: "backup@example.com",
      reviewedAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // After rejection, Alice STILL cannot overwrite or re-submit the same block_2002 appeal
  await assertFails(
    alice.collection("moderation_appeals").doc(blockAppealId).set({
      uid: ALICE_UID,
      userName: "Alice",
      actionId: "block_2002",
      actionType: "block",
      originalReason: "Severe chat violation",
      appealMessage: "Re-appealing after rejection.",
      status: "pending",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});
