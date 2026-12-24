const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "host_alice";
const FRIEND_UID = "friend_bob";
const OUTSIDER_UID = "outsider_eve";
const ROOM_CODE = "SMASH7";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(msAgo = 1000) {
  return new Date(Date.now() - msAgo);
}

function validRoomPayload(hostUid = HOST_UID, code = ROOM_CODE) {
  const ts = nowPast(5000);
  return {
    code,
    hostUid,
    status: "LOBBY",
    arenaWidth: 1160,
    arenaHeight: 760,
    maxPlayers: 16,
    memberUids: [hostUid],
    botFillEnabled: false,
    roundNumber: 1,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPlayerPayload(ownerUid, name = "Alice", botPlayer = false) {
  const ts = nowPast(4000);
  return {
    ownerUid,
    displayName: name,
    colorIndex: 0,
    botPlayer,
    x: 200,
    y: 200,
    vx: 0,
    vy: 0,
    facingAngle: 0,
    lives: 6,
    heldColorIndex: 0,
    swingSeq: 0,
    stunnedUntilMs: 0,
    eliminated: false,
    eliminatedAtMs: 0,
    bonksDealt: 0,
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or create rooms", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("rooms").doc(ROOM_CODE).get());
  await assertFails(unauth.collection("rooms").doc(ROOM_CODE).set(validRoomPayload()));
});

test("Host creates room, friend joins, outsider cannot list or spoof", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const friendDb = testEnv.authenticatedContext(FRIEND_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  // Host creates valid room (no @DocumentId `id` field)
  await assertSucceeds(hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload()));

  // Extra ghost field rejected
  await assertFails(
    hostDb.collection("rooms").doc("BADRM1").set({
      ...validRoomPayload(HOST_UID, "BADRM1"),
      isAdmin: true,
    })
  );

  // Friend fetches room by exact code and joins
  await assertSucceeds(friendDb.collection("rooms").doc(ROOM_CODE).get());
  await assertSucceeds(
    friendDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [HOST_UID, FRIEND_UID],
      arenaWidth: 1160,
      arenaHeight: 760,
      updatedAt: nowPast(1000),
    })
  );

  // Filtered memberUids query succeeds for friend; unfiltered query fails
  await assertSucceeds(
    friendDb.collection("rooms").where("memberUids", "array-contains", FRIEND_UID).get()
  );
  await assertFails(outsiderDb.collection("rooms").get());

  // Outsider cannot read players or start the room
  await assertFails(
    outsiderDb.collection("rooms").doc(ROOM_CODE).update({
      status: "PLAYING",
      updatedAt: nowPast(500),
    })
  );
  await assertFails(outsiderDb.collection("rooms").doc(ROOM_CODE).collection("players").get());
});

test("Player state updates, bonk decrement, letters, and immutable hit events", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const friendDb = testEnv.authenticatedContext(FRIEND_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  await assertSucceeds(hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload()));
  await assertSucceeds(
    friendDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [HOST_UID, FRIEND_UID],
      updatedAt: nowPast(1000),
    })
  );

  // Both players register their own player docs
  await assertSucceeds(
    hostDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(HOST_UID).set(validPlayerPayload(HOST_UID, "Alice"))
  );
  await assertSucceeds(
    friendDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(FRIEND_UID).set(validPlayerPayload(FRIEND_UID, "Bob"))
  );

  // Host spawns a giant letter W
  const ts = nowPast(1000);
  await assertSucceeds(
    hostDb.collection("rooms").doc(ROOM_CODE).collection("letters").doc("ltr_1").set({
      char: "W",
      colorIndex: 1,
      x: 400,
      y: 300,
      rotationDeg: 10,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Friend picks up letter W
  await assertSucceeds(
    friendDb.collection("rooms").doc(ROOM_CODE).collection("letters").doc("ltr_1").update({
      heldByUid: FRIEND_UID,
      updatedAt: nowPast(500),
    })
  );

  // Friend bonks Host (decrements lives 6 -> 5)
  await assertSucceeds(
    friendDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(HOST_UID).update({
      lives: 5,
      vx: 300,
      vy: 0,
      stunnedUntilMs: 1200,
      updatedAt: nowPast(300),
    })
  );

  // Friend cannot heal Host or change Host displayName
  await assertFails(
    friendDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(HOST_UID).update({
      lives: 6,
      updatedAt: nowPast(200),
    })
  );
  await assertFails(
    friendDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(HOST_UID).update({
      displayName: "Hacked",
      updatedAt: nowPast(200),
    })
  );

  // Friend logs immutable comic hit event
  await assertSucceeds(
    friendDb.collection("rooms").doc(ROOM_CODE).collection("hits").doc("hit_1").set({
      attackerUid: FRIEND_UID,
      targetId: HOST_UID,
      letterChar: "W",
      word: "WHAM!",
      colorIndex: 1,
      x: 200,
      y: 200,
      createdAt: nowPast(200),
    })
  );
  await assertFails(
    friendDb.collection("rooms").doc(ROOM_CODE).collection("hits").doc("hit_1").update({ word: "FAKE" })
  );
  // Outsider cannot read letters or hits
  await assertFails(outsiderDb.collection("rooms").doc(ROOM_CODE).collection("letters").get());
  await assertFails(outsiderDb.collection("rooms").doc(ROOM_CODE).collection("hits").get());
});
