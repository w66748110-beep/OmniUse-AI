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

test("Unauthenticated user cannot read or write sessions or messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set({
      userId: ALICE_UID,
      title: "Unauthorized",
      modeId: 1,
      lastMessagePreview: "hi",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").collection("messages").get()
  );
});

test("Owner can create, update, query, and delete own sessions and messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const sessionRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1");

  // Create session (mirrors Kotlin create payload without @DocumentId id)
  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      title: "Sci-Fi Roleplay",
      modeId: 1,
      lastMessagePreview: "Hey! Ready to start.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List sessions (mirrors Kotlin repository query)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").orderBy("updatedAt", "desc").get()
  );

  // Update session mode, title, and preview
  await assertSucceeds(
    sessionRef.update({
      title: "Health Check",
      modeId: 2,
      lastMessagePreview: "Stretch gently...",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create user & model messages in session
  const msg1Ref = sessionRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msg1Ref.set({
      userId: ALICE_UID,
      sessionId: "sess_1",
      role: "user",
      modeId: 2,
      text: "My lower back aches.",
      medicalDisclaimer: false,
      sequence: 1,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  const msg2Ref = sessionRef.collection("messages").doc("msg_2");
  await assertSucceeds(
    msg2Ref.set({
      userId: ALICE_UID,
      sessionId: "sess_1",
      role: "model",
      modeId: 2,
      text: "Gentle movement and heat can help.",
      medicalDisclaimer: true,
      sequence: 2,
      createdAt: new Date(Date.now() - 500),
    })
  );

  // List messages ordered by sequence
  await assertSucceeds(
    sessionRef.collection("messages").orderBy("sequence", "asc").get()
  );

  // Delete message and session
  await assertSucceeds(msg1Ref.delete());
  await assertSucceeds(msg2Ref.delete());
  await assertSucceeds(sessionRef.delete());
});

test("Cross-user access is strictly denied", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("sessions").doc("bob_sess").set({
      userId: BOB_UID,
      title: "Bob Chat",
      modeId: 3,
      lastMessagePreview: "Direct breakdown",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sessions").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sessions").doc("bob_sess").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("sessions").doc("bob_sess").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sessions").doc("bob_sess").delete());
});

test("Security bounds reject ghost fields, invalid modeId, orphaned messages, future timestamps, and message mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Ghost field (`id` or `isAdmin`) rejected on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_bad1").set({
      id: "sess_bad1",
      userId: ALICE_UID,
      title: "Bad Session",
      modeId: 1,
      lastMessagePreview: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Out-of-range modeId rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_bad2").set({
      userId: ALICE_UID,
      title: "Bad Mode",
      modeId: 99,
      lastMessagePreview: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_bad3").set({
      userId: ALICE_UID,
      title: "Future Time",
      modeId: 1,
      lastMessagePreview: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Orphaned message without parent session rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("missing_sess").collection("messages").doc("m1").set({
      userId: ALICE_UID,
      sessionId: "missing_sess",
      role: "user",
      modeId: 1,
      text: "Orphan",
      medicalDisclaimer: false,
      sequence: 1,
      createdAt: now,
    })
  );

  // Create valid session + message, then verify immutable fields & message immutability
  const sessRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_ok");
  await assertSucceeds(
    sessRef.set({
      userId: ALICE_UID,
      title: "Valid Session",
      modeId: 1,
      lastMessagePreview: "Hi",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    sessRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const msgRef = sessRef.collection("messages").doc("m_ok");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      sessionId: "sess_ok",
      role: "user",
      modeId: 1,
      text: "Hello",
      medicalDisclaimer: false,
      sequence: 1,
      createdAt: now,
    })
  );

  await assertFails(msgRef.update({ text: "Tampered" }));
});
