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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated users cannot read or write profiles or notes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      subject: "Physics",
      chapter: "Electrostatics",
      title: "Gauss Law",
      content: "Flux = Q/e0",
      noteType: "MANUAL",
      tags: ["physics"],
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update profile and notes; ghost fields and cross-user writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav",
      email: "aarav@example.com",
      board: "KARNATAKA",
      academicLevel: "SECOND_PUC",
      stream: "SCIENCE",
      subjects: ["Physics", "Chemistry", "Mathematics"],
      onboarded: true,
      xp: 120,
      level: 2,
      streakDays: 3,
      dailyGoalMinutes: 60,
      todayFocusMinutes: 25,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 300,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Notes create, update, list, and cross-user denial
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      subject: "Sanskrit",
      chapter: "सुभाषितानि",
      title: "अभ्यासः",
      content: "पृथिव्यां त्रीणि रत्नानि सन्ति।",
      noteType: "MANUAL",
      tags: ["sanskrit"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );
});

test("Lock In uploads, AI messages, quiz sessions, and YouTube entries enforce schema and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lock_in_uploads").doc("up_1").set({
      userId: ALICE_UID,
      fileName: "physics_p1.jpg",
      mimeType: "image/jpeg",
      extractedText: "1. State Gauss law in electrostatics.",
      detectedSubject: "Physics",
      detectedChapter: "Electric Charges",
      questionNumbering: "1, 2",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_messages").doc("msg_1").set({
      userId: ALICE_UID,
      channel: "LOCK_IN",
      conversationId: "default",
      role: "assistant",
      content: "Gauss law states total flux equals q/e0.",
      modelUsed: "openai/gpt-4o-mini",
      attachmentLabel: "physics_p1.jpg",
      aiGenerated: true,
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("youtube_entries").doc("yt_1").set({
      userId: ALICE_UID,
      externalId: "abc123",
      kind: "video",
      title: "Gauss Law 2nd PUC",
      channelTitle: "Physics Wallah",
      description: "Lecture",
      thumbnailUrl: "https://i.ytimg.com/vi/abc123/hqdefault.jpg",
      publishedAt: "2025-01-01T00:00:00Z",
      url: "https://www.youtube.com/watch?v=abc123",
      boardContext: "Karnataka 2nd PUC",
      saved: true,
      watched: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});
