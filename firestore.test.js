const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const EVE_UID = "eve_uid_789";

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("user_directory").where("discoverable", "==", true).get());
  await assertFails(unauth.collection("calls").where("participantUids", "array-contains", ALICE_UID).get());
});

test("User profile and private PII settings enforce strict owner isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Silva",
      username: "alice_silva",
      usernameLower: "alice_silva",
      bio: "Conectada no Mensagem",
      online: true,
      themePreset: "dark_cyan",
      accentColorHex: "#16B8F4",
      wallpaperId: "network_glow",
      textScale: 1.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      phone: "+5511999999999",
      pinLockEnabled: false,
      biometricEnabled: false,
      blockedUids: [],
      connectedDevices: ["Pixel 9 Pro"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's profile or private PII
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("private").doc("account").get());

  // Shadow update with ghost field must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Public directory allows discoverable listing without exposing PII", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("user_directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_silva",
      usernameLower: "alice_silva",
      displayName: "Alice Silva",
      bio: "Disponivel",
      online: true,
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bob.collection("user_directory").where("discoverable", "==", true).get()
  );
  // Unfiltered directory listing must fail
  await assertFails(bob.collection("user_directory").get());
  // Bob cannot overwrite Alice's directory entry
  await assertFails(
    bob.collection("user_directory").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Conversations and messages restrict access strictly to participants", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const convId = "conv_alice_bob";

  await assertSucceeds(
    alice.collection("conversations").doc(convId).set({
      participantUids: [ALICE_UID, BOB_UID],
      type: "direct",
      title: "Alice & Bob",
      adminUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Olá!",
      lastMessageSenderId: ALICE_UID,
      lastMessageType: "text",
      lastMessageStatus: "sent",
      lastMessageAt: now,
      pinnedByUids: [],
      favoriteByUids: [],
      unreadCounts: { [BOB_UID]: 1 },
      allowMemberMessages: true,
      allowMemberInvites: false,
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice and Bob can query their conversations
  await assertSucceeds(alice.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get());
  await assertSucceeds(bob.collection("conversations").where("participantUids", "array-contains", BOB_UID).get());

  // Eve cannot read, list unfiltered, or access Alice & Bob's conversation
  await assertFails(eve.collection("conversations").doc(convId).get());
  await assertFails(eve.collection("conversations").get());
  await assertFails(
    eve.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Alice sends a message
  const msgId = "msg_1";
  await assertSucceeds(
    alice.collection("conversations").doc(convId).collection("messages").doc(msgId).set({
      conversationId: convId,
      senderId: ALICE_UID,
      senderName: "Alice Silva",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Olá Bob, tudo bem?",
      messageType: "text",
      deliveredToUids: [ALICE_UID],
      readByUids: [ALICE_UID],
      edited: false,
      deleted: false,
      pinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read messages and mark as read / react, but CANNOT edit Alice's text
  await assertSucceeds(
    bob.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bob.collection("conversations").doc(convId).collection("messages").doc(msgId).update({
      readByUids: [ALICE_UID, BOB_UID],
      reactions: { [BOB_UID]: "💙" },
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bob.collection("conversations").doc(convId).collection("messages").doc(msgId).update({
      text: "Edited by Bob",
      edited: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Eve cannot read or inject messages into Alice & Bob's conversation
  await assertFails(eve.collection("conversations").doc(convId).collection("messages").doc(msgId).get());
  await assertFails(
    eve.collection("conversations").doc(convId).collection("messages").doc("msg_eve").set({
      conversationId: convId,
      senderId: EVE_UID,
      senderName: "Eve",
      participantUids: [ALICE_UID, BOB_UID, EVE_UID],
      text: "Intruder",
      messageType: "text",
      deliveredToUids: [EVE_UID],
      readByUids: [EVE_UID],
      edited: false,
      deleted: false,
      pinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("WebRTC call signaling and ICE candidates restrict access to call participants", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const callId = "call_1";

  await assertSucceeds(
    alice.collection("calls").doc(callId).set({
      callerId: ALICE_UID,
      callerName: "Alice",
      calleeId: BOB_UID,
      calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "video",
      status: "ringing",
      sdpOffer: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      durationSeconds: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bob.collection("calls").doc(callId).update({
      status: "connected",
      sdpAnswer: "v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    alice.collection("calls").doc(callId).collection("candidates").doc("cand_1").set({
      callId,
      senderId: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.168.1.2 50000 typ host",
      createdAt: now,
    })
  );

  await assertFails(eve.collection("calls").doc(callId).get());
  await assertFails(eve.collection("calls").doc(callId).collection("candidates").doc("cand_1").get());
});
