const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_EMAIL = "bantuakarsh46@gmail.com";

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

test("Unauthenticated users cannot read or write collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("posts").where("visibility", "==", "public").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("reports").get());
});

test("User profile creation prevents role escalation and isolates private settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_photo",
      displayName: "Alice",
      bio: "Film & travel",
      privateAccount: false,
      verified: false,
      postsCount: 0,
      followersCount: 0,
      followingCount: 0,
      role: "user",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-assigned admin role
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_evil",
      displayName: "Bob",
      privateAccount: false,
      verified: true,
      postsCount: 0,
      followersCount: 0,
      followingCount: 0,
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner private settings allowed; cross-user denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      commentControl: "everyone",
      messagePermission: "everyone",
      hiddenWords: [],
      blockedUserIds: [],
      mutedUserIds: [],
      restrictedUserIds: [],
      pushLikes: true,
      pushComments: true,
      pushFollows: true,
      pushMessages: true,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").get()
  );

  // Filtered public profile search succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("users").where("privateAccount", "==", false).get()
  );
  await assertFails(bobDb.collection("users").get());
});

test("Posts enforce visibility, ownership, filtered list queries, and safe counters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      authorUsername: "alice_photo",
      authorDisplayName: "Alice",
      authorVerified: false,
      mediaType: "photo",
      mediaUrls: ["drawable:img_feed_coastal"],
      caption: "Morning coffee by the coast",
      hashtags: ["travel", "coffee"],
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject @DocumentId `id` field
  await assertFails(
    aliceDb.collection("posts").doc("post_2").set({
      id: "post_2",
      userId: ALICE_UID,
      authorUsername: "alice_photo",
      authorDisplayName: "Alice",
      authorVerified: false,
      mediaType: "photo",
      mediaUrls: ["drawable:img_feed_studio"],
      caption: "Bad id payload",
      hashtags: [],
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matches Kotlin repository
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Bob can increment likesCount by +1, cannot edit caption or jump likes by +100
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("posts").doc("post_1").update({
      caption: "Future",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Conversations and messages restrict access strictly to members", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "alice_photo", [BOB_UID]: "bob_creator" },
      groupChat: false,
      lastMessage: "Hey Bob!",
      unreadBy: [BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      senderId: ALICE_UID,
      senderUsername: "alice_photo",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Hey Bob!",
      messageType: "text",
      readBy: [ALICE_UID],
      unsent: false,
      createdAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("conversations").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());
  await assertFails(
    charlieDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .get()
  );
});

test("Reports allow user creation but only verified admin can read or resolve", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "post",
      targetId: "post_1",
      reason: "Spam",
      details: "Suspicious link",
      status: "pending",
      createdAt: now,
    })
  );

  await assertFails(aliceDb.collection("reports").get());
  await assertFails(spoofedAdminDb.collection("reports").get());
  await assertSucceeds(verifiedAdminDb.collection("reports").get());
  await assertSucceeds(
    verifiedAdminDb.collection("reports").doc("rep_1").update({ status: "resolved" })
  );
});

test("Username reservations enforce uniqueness, ownership, and prevent listing", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("usernames").doc("alice.photo").get());
  await assertFails(aliceDb.collection("usernames").get());

  // Invalid username characters or too short rejected
  await assertFails(
    aliceDb.collection("usernames").doc("ab").set({
      userId: ALICE_UID,
      username: "ab",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("usernames").doc("Alice_Photo").set({
      userId: ALICE_UID,
      username: "Alice_Photo",
      createdAt: now,
    })
  );

  // Alice reserves alice.photo (supports dots and underscores)
  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice.photo").set({
      userId: ALICE_UID,
      username: "alice.photo",
      createdAt: now,
    })
  );

  // Signed-in users can check availability via direct get
  await assertSucceeds(bobDb.collection("usernames").doc("alice.photo").get());

  // Bob cannot overwrite or delete Alice's username
  await assertFails(
    bobDb.collection("usernames").doc("alice.photo").set({
      userId: BOB_UID,
      username: "alice.photo",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("usernames").doc("alice.photo").delete());

  // Alice can release her own username (e.g., rename or account deletion)
  await assertSucceeds(aliceDb.collection("usernames").doc("alice.photo").delete());
});

