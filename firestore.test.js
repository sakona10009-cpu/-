const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CHARLIE_UID = "charlie_uid_003";
const ADMIN_UID = "admin_uid_000";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("supplications").get());
  await assertFails(unauth.collection("readers").get());
  await assertFails(unauth.collection("profiles").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "a@example.com",
      role: "USER",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User & private-by-default profile initialization mirrors Kotlin payload and blocks role escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      role: "USER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-assigned ADMIN role on create
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject role mutation on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mirror Kotlin profile creation
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_001",
      usernameLower: "alice_001",
      displayName: "أليس",
      photoUrl: "",
      bio: "اجعل الذكر رفيق يومك",
      inviteCode: "ref_alice001",
      privateAccount: true,
      shareProgressWithFriends: false,
      totalMemorizedSections: 0,
      completionPercent: 0,
      weeklyGoalSections: 5,
      weeklyCompletedSections: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("username_directory").doc("alice_001").set({
      userId: ALICE_UID,
      username: "alice_001",
      usernameLower: "alice_001",
      displayName: "أليس",
      photoUrl: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject unfiltered list on username_directory
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("username_directory").get());
  await assertSucceeds(bobDb.collection("username_directory").doc("alice_001").get());

  // Private profile cannot be read by non-friend Bob
  await assertFails(bobDb.collection("profiles").doc(ALICE_UID).get());
});

test("User subcollections: memorization_progress, review_schedule, achievements, playback_settings, privacy_settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memorization_progress")
      .doc(`${ALICE_UID}_dua_sabah_1`)
      .set({
        userId: ALICE_UID,
        supplicationId: "dua_sabah",
        sectionNumber: 1,
        status: "MEMORIZED",
        highestStage: 5,
        lastScorePercent: 100,
        bookmarked: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("review_schedule")
      .doc(`${ALICE_UID}_dua_sabah_1`)
      .set({
        userId: ALICE_UID,
        supplicationId: "dua_sabah",
        sectionNumber: 1,
        intervalDays: 1,
        nextReviewEpochMs: Date.now() + 86400000,
        completedReviews: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playback_settings")
      .doc("default")
      .set({
        userId: ALICE_UID,
        preferredReaderId: "reader_hamad_abu_ali",
        playbackSpeed: 1.0,
        repeatMode: "SINGLE_SECTION",
        repeatCount: 3,
        rangeStartSection: 1,
        rangeEndSection: 5,
        lastSupplicationId: "dua_sabah",
        lastSectionNumber: 1,
        lastPositionMs: 0,
        updatedAt: now,
      })
  );

  // Cross-user isolation
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memorization_progress")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("privacy_settings")
      .doc("default")
      .get()
  );
});

test("Social flows: friend requests, blocks, friendships, and private group challenges", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_001",
      usernameLower: "alice_001",
      displayName: "أليس",
      photoUrl: "",
      bio: "",
      inviteCode: "ref_alice",
      privateAccount: true,
      shareProgressWithFriends: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Bob sends friend request to Alice
  await assertSucceeds(
    bobDb.collection("friend_requests").doc(`${BOB_UID}_to_${ALICE_UID}`).set({
      senderUid: BOB_UID,
      receiverUid: ALICE_UID,
      senderUsername: "bob_002",
      senderDisplayName: "بوب",
      receiverUsername: "alice_001",
      status: "PENDING",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sender cannot self-accept
  await assertFails(
    bobDb.collection("friend_requests").doc(`${BOB_UID}_to_${ALICE_UID}`).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Receiver Alice accepts and creates friendship
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(`${BOB_UID}_to_${ALICE_UID}`).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const pairDocId = ALICE_UID < BOB_UID ? `${ALICE_UID}_${BOB_UID}` : `${BOB_UID}_${ALICE_UID}`;
  await assertSucceeds(
    aliceDb.collection("friendships").doc(pairDocId).set({
      user1Uid: ALICE_UID < BOB_UID ? ALICE_UID : BOB_UID,
      user2Uid: ALICE_UID < BOB_UID ? BOB_UID : ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
    })
  );

  // Now Bob (friend) CAN view Alice's profile, Charlie (non-friend) CANNOT
  await assertSucceeds(bobDb.collection("profiles").doc(ALICE_UID).get());
  await assertFails(charlieDb.collection("profiles").doc(ALICE_UID).get());

  // Filtered queries match Kotlin repository
  await assertSucceeds(
    aliceDb.collection("friendships").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("friendships").get());

  // Private group + challenge
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").set({
      name: "حلقة الفجر",
      description: "ذكر الصباح",
      ownerUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      inviteCode: "g_1234",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(charlieDb.collection("groups").doc("grp_1").get());
  await assertSucceeds(
    aliceDb.collection("challenges").doc("chg_1").set({
      groupId: "grp_1",
      supplicationId: "dua_sabah",
      title: "حفظ ٥ مقاطع",
      targetSections: 5,
      creatorUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      completedUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("challenges").doc("chg_1").update({
      completedUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin catalog writes allowed only for verified admin", async () => {
  const now = new Date(Date.now() - 2000);
  const regularDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "dymaryh6@gmail.com",
    email_verified: true,
  }).firestore();

  await assertFails(
    regularDb.collection("readers").doc("rdr_1").set({
      name: "قارئ غير مصرح",
      groupType: "IRAQI",
      bio: "",
      photoUrl: "",
      featuredOrder: 2,
      verifiedSource: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("readers").doc("rdr_1").set({
      name: "قارئ عراقي موثق",
      groupType: "IRAQI",
      bio: "تسجيل أصلي مأذون",
      photoUrl: "",
      featuredOrder: 2,
      verifiedSource: "إذن رسمي",
      createdAt: now,
      updatedAt: now,
    })
  );
});
