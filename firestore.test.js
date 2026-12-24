const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_detective_01";
const BOB_UID = "bob_detective_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Agent Vance",
    highestUnlockedLevel: 1,
    currentLevel: 1,
    totalCompletedLevels: 0,
    totalStars: 0,
    hintTokens: 12,
    totalHintsUsed: 0,
    totalPlayTimeSec: 0,
    dailyStreak: 0,
    lastDailyClaimDay: 0,
    createdAt,
    updatedAt: createdAt,
  };
}

function validLevelPayload(uid, levelNumber = 1, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    levelNumber,
    completed: false,
    stars: 0,
    bestTimeSec: 0,
    hintsUsed: 0,
    attempts: 1,
    unlockedStageIndex: 0,
    createdAt,
    updatedAt: createdAt,
  };
}

function validNotePayload(uid, levelNumber = 1, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    levelNumber,
    content: "Clock hands point to III-IX-XII -> 3912",
    createdAt,
    updatedAt: createdAt,
  };
}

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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("level_progress").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("journal_notes").get()
  );
});

test("PlayerProfile: owner can create and run allowed action updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Action: Complete level
  await assertSucceeds(
    profileRef.update({
      highestUnlockedLevel: 2,
      currentLevel: 2,
      totalCompletedLevels: 1,
      totalStars: 3,
      hintTokens: 13,
      totalPlayTimeSec: 84,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action: Consume hint token
  await assertSucceeds(
    profileRef.update({
      hintTokens: 12,
      totalHintsUsed: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Action: Claim daily hint reward
  await assertSucceeds(
    profileRef.update({
      hintTokens: 15,
      dailyStreak: 1,
      lastDailyClaimDay: 20445,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("PlayerProfile: rejects shadow fields, future timestamps, out-of-bounds levels, and immutable edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Ghost field rejected
  await assertFails(
    profileRef.set({
      ...validProfilePayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // Future timestamp rejected
  await assertFails(
    profileRef.set(validProfilePayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Create valid profile first
  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));

  // Out-of-bounds level (> 200) rejected
  await assertFails(
    profileRef.update({
      highestUnlockedLevel: 201,
      currentLevel: 200,
      totalCompletedLevels: 200,
      totalStars: 600,
      hintTokens: 12,
      totalPlayTimeSec: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's profile, levels, or notes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("level_progress")
      .doc("level_1")
      .set(validLevelPayload(BOB_UID, 1));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("journal_notes")
      .doc("note_1")
      .set(validNotePayload(BOB_UID, 1));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      currentLevel: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("level_progress").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("level_progress")
      .doc("level_1")
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("journal_notes").get()
  );
});

test("LevelProgress: owner can list empty/populated subcollection, create, checkpoint, and complete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const levelsCol = aliceDb.collection("users").doc(ALICE_UID).collection("level_progress");

  // Empty subcollection list must succeed
  await assertSucceeds(levelsCol.get());

  const levelDoc = levelsCol.doc("level_42");
  await assertSucceeds(levelDoc.set(validLevelPayload(ALICE_UID, 42)));

  // Action: Save mid-level stage checkpoint
  await assertSucceeds(
    levelDoc.update({
      unlockedStageIndex: 2,
      hintsUsed: 1,
      attempts: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action: Complete level
  await assertSucceeds(
    levelDoc.update({
      completed: true,
      stars: 3,
      bestTimeSec: 127,
      hintsUsed: 1,
      attempts: 2,
      unlockedStageIndex: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating immutable levelNumber
  await assertFails(
    levelDoc.update({
      levelNumber: 43,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject @DocumentId 'id' inside written payload
  await assertFails(
    levelsCol.doc("level_43").set({
      id: "level_43",
      ...validLevelPayload(ALICE_UID, 43),
    })
  );
});

test("DetectiveNote: owner can create, list, edit, and delete notes; rejects oversized content", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const notesCol = aliceDb.collection("users").doc(ALICE_UID).collection("journal_notes");

  // Empty subcollection list succeeds
  await assertSucceeds(notesCol.get());

  const noteDoc = notesCol.doc("note_abc");
  await assertSucceeds(noteDoc.set(validNotePayload(ALICE_UID, 15)));
  await assertSucceeds(notesCol.where("levelNumber", "==", 15).get());

  // Edit content succeeds
  await assertSucceeds(
    noteDoc.update({
      content: "Updated deduction: shift Caesar by +7",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Oversized content (> 500 chars) rejected
  await assertFails(
    noteDoc.update({
      content: "x".repeat(501),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(noteDoc.delete());
});
