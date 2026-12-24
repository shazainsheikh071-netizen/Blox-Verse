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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function buildProfilePayload(uid, name, friendCode) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: name,
    friendCode,
    avatarBodyColor: "#38BDF8",
    avatarShirtColor: "#FF477E",
    avatarHat: "NONE",
    avatarFace: "HAPPY",
    meepName: "Puff",
    meepColor: "#F472B6",
    meepAccessory: "NONE",
    coins: 150,
    wins: 0,
    gamesPlayed: 0,
    statusText: "Ready to play",
    activeRoomId: "",
    createdAt: now,
    updatedAt: now,
  };
}

function buildRoomPayload(hostUid, hostName, roomCode, visibility = "PUBLIC") {
  const now = new Date(Date.now() - 1000);
  return {
    hostUid,
    hostName,
    roomCode,
    gameId: "MM2",
    title: `${hostName}'s Murder Mystery 2`,
    visibility,
    roomStatus: "OPEN",
    phase: "LOBBY",
    maxPlayers: 10,
    memberUids: [hostUid],
    roundNumber: 0,
    winnerTeam: "",
    murdererUid: "",
    sheriffUid: "",
    gunDropped: false,
    gunX: 0.5,
    gunY: 0.5,
    targetColor: "CYAN",
    roundSeed: 1234,
    playerStates: {
      [hostUid]: {
        uid: hostUid,
        displayName: hostName,
        avatarBodyColor: "#38BDF8",
        avatarShirtColor: "#FF477E",
        avatarHat: "NONE",
        avatarFace: "HAPPY",
        meepName: "Puff",
        meepColor: "#F472B6",
        x: 0.5,
        y: 0.5,
        alive: true,
        coinsCollected: 0,
        obbyProgress: 0,
        emote: "",
        houseTheme: "SUNNY",
      },
    },
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write users or rooms", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("rooms").where("visibility", "==", "PUBLIC").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, "Alice", "BX1111"))
  );
});

test("Authenticated owner can create and update own profile, cross-user update fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, "Alice", "BX1111"))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarHat: "CROWN",
      meepName: "Sparky",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Multiplayer room creation, joining by friend, chat, and terminal close lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const roomRef = aliceDb.collection("rooms").doc("room_mm2_1");
  await assertSucceeds(roomRef.set(buildRoomPayload(ALICE_UID, "Alice", "MM299A", "PRIVATE")));

  // Bob joins private room
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_mm2_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      [`playerStates.${BOB_UID}`]: {
        uid: BOB_UID,
        displayName: "Bob",
        avatarBodyColor: "#34D399",
        avatarShirtColor: "#00E5FF",
        avatarHat: "CAP",
        avatarFace: "COOL",
        meepName: "Bloop",
        meepColor: "#38BDF8",
        x: 0.4,
        y: 0.6,
        alive: true,
        coinsCollected: 0,
        obbyProgress: 0,
        emote: "",
        houseTheme: "SUNNY",
      },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice and Bob can query messages scoped to memberUids
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_mm2_1").collection("messages").doc("msg_1").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      text: "Ready!",
      emote: "",
      roomVisibility: "PRIVATE",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_mm2_1").collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Non-member Charlie cannot list private rooms or private messages
  await assertFails(charlieDb.collection("rooms").get());
  await assertFails(
    charlieDb.collection("rooms").doc("room_mm2_1").collection("messages").get()
  );

  // Host closes room -> terminal lock rejects further updates
  await assertSucceeds(
    roomRef.update({
      roomStatus: "CLOSED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    roomRef.update({
      phase: "PLAYING",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
