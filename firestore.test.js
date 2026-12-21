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

test("Notifications inbox allows cross-user create (non-self) and owner-only read/delete", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Bob can notify Alice about following her
  await assertSucceeds(
    bob.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      recipientUid: ALICE_UID,
      actorUid: BOB_UID,
      actorName: "Bob",
      actorUsername: "bob",
      actorIsDev: false,
      type: "follow",
      message: "mulai mengikuti Anda",
      createdAt: now,
    })
  );

  // Bob cannot spoof actorUid or claim DEV badge
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_bad_dev").set({
      recipientUid: ALICE_UID,
      actorUid: BOB_UID,
      actorName: "Bob",
      actorUsername: "bob",
      actorIsDev: true,
      type: "follow",
      message: "palsu",
      createdAt: now,
    })
  );

  // Bob cannot read or delete Alice's notifications
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").delete()
  );

  // Alice can read and delete her own notification
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").delete()
  );
});

test("OwnerBroadcasts allows signed-in read and strictly DEV-only write/delete", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const dev = testEnv.authenticatedContext("dev_uid", { email: "hezelltech@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  // Non-DEV cannot publish or delete
  await assertFails(
    alice.collection("ownerBroadcasts").doc("b_1").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      category: "update",
      title: "Fake update",
      message: "Should fail",
      createdAt: now,
    })
  );

  // Unauthenticated cannot read
  await assertFails(unauth.collection("ownerBroadcasts").get());

  // Verified DEV can publish
  await assertSucceeds(
    dev.collection("ownerBroadcasts").doc("b_1").set({
      authorUid: "dev_uid",
      authorName: "Owner Mel AI",
      authorUsername: "mel",
      category: "update",
      title: "Pembaruan Mel AI v2",
      message: "Tampilan fluid kaca bening dan notifikasi baru sudah tersedia.",
      createdAt: now,
    })
  );

  // Signed-in user can read
  await assertSucceeds(alice.collection("ownerBroadcasts").get());

  // Non-DEV cannot delete
  await assertFails(alice.collection("ownerBroadcasts").doc("b_1").delete());

  // DEV can delete
  await assertSucceeds(dev.collection("ownerBroadcasts").doc("b_1").delete());
});

test("Follows list is readable by signed-in users for public follower counts", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).set({
      followerId: ALICE_UID,
      targetId: BOB_UID,
      createdAt: now,
    })
  );

  // Third party signed-in user can query Bob's follower count
  const carol = testEnv.authenticatedContext("carol_789").firestore();
  await assertSucceeds(
    carol.collection("follows").where("targetId", "==", BOB_UID).get()
  );

  // Carol cannot delete Alice's follow edge
  await assertFails(
    carol.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).delete()
  );
});

test("PublicProfiles and OwnerBroadcasts accept bounded custom avatarData and bannerData", async () => {
  const dev = testEnv.authenticatedContext("dev_uid", { email: "hezelltech@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);
  const sampleB64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==";

  await assertSucceeds(
    dev.collection("publicProfiles").doc("dev_uid").set({
      userId: "dev_uid",
      displayName: "Owner Mel AI",
      username: "mel",
      bio: "Creator",
      avatarData: sampleB64,
      bannerData: sampleB64,
      isDev: true,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    dev.collection("ownerBroadcasts").doc("b_custom").set({
      authorUid: "dev_uid",
      authorName: "Owner Mel AI",
      authorUsername: "mel",
      authorAvatarData: sampleB64,
      category: "server",
      title: "Status Server",
      message: "Semua layanan normal.",
      createdAt: now,
    })
  );
});
