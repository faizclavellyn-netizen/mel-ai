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

test("Unauthenticated user cannot read or write user data, conversations, or messages", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      credits: 5000,
      preferredModel: "mel-4-quantum",
      darkMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, read, and update profile and reject ghost fields or future timestamps", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Mel",
      email: "alice@example.com",
      credits: 5000,
      preferredModel: "mel-4-quantum",
      darkMode: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      credits: 4975,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      darkMode: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      credits: 4950,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject negative credits
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      credits: -5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage conversations and messages; cross-user access denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty collection list succeeds for owner
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("conversations").get()
  );

  // Create conversation (no @DocumentId `id` field)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Belajar Compose",
      mode: "chat",
      modelMode: "mel-4-quantum",
      lastMessagePreview: "Halo Mel!",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject conversation with forbidden extra `id` field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_bad").set({
      id: "conv_bad",
      userId: ALICE_UID,
      title: "Bad",
      mode: "chat",
      modelMode: "mel-4-quantum",
      lastMessagePreview: "",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create user message & assistant message
  await assertSucceeds(
    alice
      .collection("users").doc(ALICE_UID)
      .collection("conversations").doc("conv_1")
      .collection("messages").doc("msg_1")
      .set({
        userId: ALICE_UID,
        role: "user",
        text: "Bantu jelaskan StateFlow",
        modelName: "Mel 4.0 Quantum",
        liked: 0,
        attachmentLabels: ["diagram.png"],
        seq: 1700000000000,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    alice
      .collection("users").doc(ALICE_UID)
      .collection("conversations").doc("conv_1")
      .collection("messages").doc("msg_2")
      .set({
        userId: ALICE_UID,
        role: "assistant",
        text: "StateFlow adalah state holder reaktif di Kotlin Coroutines.",
        modelName: "Mel 4.0 Quantum",
        liked: 0,
        cotSummary: "Memahami pertanyaan\nMenyusun penjelasan ringkas",
        cotDurationText: "1,2 dtk",
        seq: 1700000000500,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Like feedback partial update
  await assertSucceeds(
    alice
      .collection("users").doc(ALICE_UID)
      .collection("conversations").doc("conv_1")
      .collection("messages").doc("msg_2")
      .update({
        liked: 1,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Edit message text partial update
  await assertSucceeds(
    alice
      .collection("users").doc(ALICE_UID)
      .collection("conversations").doc("conv_1")
      .collection("messages").doc("msg_1")
      .update({
        text: "Bantu jelaskan StateFlow dan SharedFlow",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject mutating role
  await assertFails(
    alice
      .collection("users").doc(ALICE_UID)
      .collection("conversations").doc("conv_1")
      .collection("messages").doc("msg_1")
      .update({
        role: "assistant",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // List messages ordered by seq
  await assertSucceeds(
    alice
      .collection("users").doc(ALICE_UID)
      .collection("conversations").doc("conv_1")
      .collection("messages")
      .orderBy("seq", "asc")
      .get()
  );

  // Cross-user read/write denied
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertFails(
    bob
      .collection("users").doc(ALICE_UID)
      .collection("conversations").doc("conv_1")
      .collection("messages").doc("msg_2")
      .update({ liked: -1, updatedAt: new Date(Date.now() - 500) })
  );

  // Owner can delete conversation & message
  await assertSucceeds(
    alice
      .collection("users").doc(ALICE_UID)
      .collection("conversations").doc("conv_1")
      .collection("messages").doc("msg_1")
      .delete()
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").delete()
  );
});
