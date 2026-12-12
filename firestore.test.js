const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_candidate_1";
const BOB_UID = "bob_candidate_2";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb
      .collection("leaderboard")
      .where("totalXp", ">=", 0)
      .orderBy("totalXp", "desc")
      .limit(50)
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("profile")
      .doc("stats")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mcq_progress")
      .doc("p1_001")
      .set({
        questionId: "p1_001",
        paper: 1,
        selectedOption: 2,
        answeredCorrectly: true,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Owner can create and update stats, MCQ progress, flashcard progress, and essays", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("profile")
      .doc("stats")
      .set({
        userId: ALICE_UID,
        displayName: "Alice HSC",
        paper1Attempted: 1,
        paper1Correct: 1,
        paper2Attempted: 0,
        paper2Correct: 0,
        flashcardsMastered: 2,
        essaysCompleted: 0,
        totalXp: 35,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("profile")
      .doc("stats")
      .update({
        paper2Attempted: 1,
        paper2Correct: 1,
        totalXp: 55,
        updatedAt: updated,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mcq_progress")
      .doc("p1_001")
      .set({
        questionId: "p1_001",
        paper: 1,
        selectedOption: 1,
        answeredCorrectly: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("flashcard_progress")
      .doc("fc_p1_01")
      .set({
        cardId: "fc_p1_01",
        paper: 1,
        mastered: true,
        reviewCount: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("essay_submissions")
      .doc("sub_1")
      .set({
        promptId: "essay_p1_01",
        paper: 1,
        promptTitle: "Evaluate the impact of price ceilings on housing markets.",
        essayText:
          "A price ceiling set below equilibrium creates persistent excess demand and deadweight loss.",
        scoreOutOf10: 8,
        feedbackSummary: "Strong grasp of disequilibrium and welfare loss.",
        createdAt: created,
        updatedAt: created,
      })
  );

  // List subcollections as owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mcq_progress").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("flashcard_progress")
      .get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("essay_submissions")
      .get()
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice private progress", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const now = new Date(Date.now() - 10000);
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("profile")
      .doc("stats")
      .set({
        userId: ALICE_UID,
        displayName: "Alice HSC",
        paper1Attempted: 5,
        paper1Correct: 4,
        paper2Attempted: 2,
        paper2Correct: 2,
        flashcardsMastered: 3,
        essaysCompleted: 1,
        totalXp: 150,
        createdAt: now,
        updatedAt: now,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("profile")
      .doc("stats")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mcq_progress")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mcq_progress")
      .doc("p1_001")
      .set({
        questionId: "p1_001",
        paper: 1,
        selectedOption: 0,
        answeredCorrectly: false,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Leaderboard: owner writes succeed, cross-user writes fail, bounded query succeeds, unbounded fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice HSC",
      paper1Xp: 120,
      paper2Xp: 80,
      paper1Correct: 6,
      paper1Attempted: 8,
      paper2Correct: 4,
      paper2Attempted: 5,
      flashcardsMastered: 5,
      essaysCompleted: 1,
      totalXp: 200,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot overwrite Alice's leaderboard document
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      totalXp: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow field / @DocumentId 'id' rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob HSC",
      paper1Xp: 0,
      paper2Xp: 0,
      paper1Correct: 0,
      paper1Attempted: 0,
      paper2Correct: 0,
      paper2Attempted: 0,
      flashcardsMastered: 0,
      essaysCompleted: 0,
      totalXp: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob HSC",
      paper1Xp: 0,
      paper2Xp: 0,
      paper1Correct: 0,
      paper1Attempted: 0,
      paper2Correct: 0,
      paper2Attempted: 0,
      flashcardsMastered: 0,
      essaysCompleted: 0,
      totalXp: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Aligned bounded leaderboard query succeeds
  await assertSucceeds(
    bobDb
      .collection("leaderboard")
      .where("totalXp", ">=", 0)
      .orderBy("totalXp", "desc")
      .limit(50)
      .get()
  );

  // Unbounded or unfiltered leaderboard query fails
  await assertFails(bobDb.collection("leaderboard").get());
  await assertFails(
    bobDb.collection("leaderboard").where("totalXp", ">=", 0).limit(100).get()
  );
});
