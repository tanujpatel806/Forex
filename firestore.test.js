const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_host_123";
const BOB_UID = "bob_guest_456";
const CHARLIE_UID = "charlie_outsider_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makePlayer(id, name, provider = "google") {
  return {
    id,
    name,
    avatarUrl: "",
    provider,
    bot: false,
    cards: [],
    peekDone: false,
    calledCameo: false,
  };
}

function makeCard(id, rank = "7", suit = "hearts", points = 7) {
  return {
    id,
    suit,
    rank,
    points,
    joker: false,
  };
}

function makeLobbyRoom(roomCode, hostUid, createdAt) {
  return {
    roomCode,
    hostId: hostUid,
    memberUids: [hostUid],
    maxPlayers: 6,
    status: "lobby",
    players: [makePlayer(hostUid, "Alice")],
    deck: [],
    discardPile: [],
    turnIndex: 0,
    turnStep: "draw",
    finalTurnsRemaining: 0,
    lastEvent: "Alice created the holiday room.",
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

// --- /users/{userId} SECURITY & PAYLOAD TESTS ---

test("Unauthenticated user: cannot read or write users or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      provider: "google",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("rooms").doc("SNOW42").get());
  await assertFails(
    unauthDb.collection("rooms").doc("SNOW42").set(makeLobbyRoom("SNOW42", ALICE_UID, now))
  );
});

test("UserProfile: owner valid Kotlin create and partial update succeed; tampering fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Mirror CameoRepository.upsertUserProfile create payload (no @DocumentId `id` key)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Clause",
      avatarUrl: "https://example.com/alice.png",
      provider: "google",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner can read own profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Mirror partial update payload when linking Discord profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "AliceOnDiscord",
      provider: "discord",
      discordId: "1323648757052608573",
      discordUsername: "alice_holiday",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt change must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "TimeTraveler",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Ghost field on create must fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      provider: "google",
      createdAt: created,
      updatedAt: created,
    })
  );
});

// --- /rooms/{roomCode} LIFECYCLE, MEMBERSHIP & QUERY TESTS ---

test("Rooms: host creates lobby, guest joins, filtered query succeeds, unfiltered query fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const code = "NOEL26";

  // Mirror CameoRepository.createRoom
  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).set(makeLobbyRoom(code, ALICE_UID, created))
  );

  // Guest can lookup an open lobby room by invite code
  await assertSucceeds(bobDb.collection("rooms").doc(code).get());

  // Mirror CameoRepository.joinRoom (Action 1)
  await assertSucceeds(
    bobDb.collection("rooms").doc(code).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [makePlayer(ALICE_UID, "Alice"), makePlayer(BOB_UID, "Bob", "discord")],
      lastEvent: "Bob joined the lobby!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mirror CameoRepository.observeMyRooms filtered query
  await assertSucceeds(
    aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("rooms").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Unfiltered rooms collection query must fail
  await assertFails(aliceDb.collection("rooms").get());
  await assertFails(bobDb.collection("rooms").get());
});

test("Rooms: only host can start game; active members can play; outsiders blocked once started", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 20000);
  const code = "SLEIGH";

  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).set(makeLobbyRoom(code, ALICE_UID, created))
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(code).update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [makePlayer(ALICE_UID, "Alice"), makePlayer(BOB_UID, "Bob")],
      lastEvent: "Bob joined the lobby!",
      updatedAt: new Date(Date.now() - 15000),
    })
  );

  const startedPayload = {
    players: [
      { ...makePlayer(ALICE_UID, "Alice"), cards: [makeCard("c1"), makeCard("c2")] },
      { ...makePlayer(BOB_UID, "Bob"), cards: [makeCard("c3"), makeCard("c4")] },
    ],
    status: "peek",
    deck: [makeCard("c5", "Q", "spades", 10)],
    discardPile: [makeCard("c6", "3", "diamonds", 3)],
    turnIndex: 0,
    turnStep: "draw",
    drawnCard: null,
    drawnFrom: null,
    activePower: null,
    cameoCallerId: null,
    finalTurnsRemaining: 0,
    lastEvent: "Cards dealt! Peek at 2 of your cards.",
    updatedAt: new Date(Date.now() - 10000),
  };

  // Non-host (Bob) cannot start the game
  await assertFails(bobDb.collection("rooms").doc(code).update(startedPayload));

  // Host (Alice) CAN start the game (Action 3)
  await assertSucceeds(aliceDb.collection("rooms").doc(code).update(startedPayload));

  // Outsider (Charlie) cannot read or modify an active game room
  await assertFails(charlieDb.collection("rooms").doc(code).get());
  await assertFails(
    charlieDb.collection("rooms").doc(code).update({
      lastEvent: "Charlie crashed the party",
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // Member (Bob) CAN update game state during peek -> playing (Action 4)
  await assertSucceeds(
    bobDb.collection("rooms").doc(code).update({
      ...startedPayload,
      status: "playing",
      turnStep: "action",
      drawnCard: makeCard("c5", "Q", "spades", 10),
      drawnFrom: "deck",
      lastEvent: "Alice drew from the deck.",
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Member cannot tamper with hostId or inject ghost fields
  await assertFails(
    bobDb.collection("rooms").doc(code).update({
      hostId: BOB_UID,
      updatedAt: new Date(Date.now() - 3000),
    })
  );
  await assertFails(
    bobDb.collection("rooms").doc(code).update({
      cheatMode: true,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Move to finished
  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).update({
      ...startedPayload,
      status: "finished",
      cameoCallerId: ALICE_UID,
      lastEvent: "Round finished!",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Non-host cannot reset a finished round; host CAN (Action 5)
  await assertFails(
    bobDb.collection("rooms").doc(code).update({
      ...startedPayload,
      status: "lobby",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).update({
      ...startedPayload,
      status: "lobby",
      lastEvent: "Host returned everyone to the lobby.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// --- /leaderboard/{userId} HOLIDAY TOURNAMENT LEADERBOARD TESTS ---

function makeStanding(userId, displayName, createdAt, overrides = {}) {
  return {
    userId,
    displayName,
    avatarUrl: "https://example.com/avatar.png",
    provider: "google",
    wins: 0,
    gamesPlayed: 0,
    tournamentPoints: 0,
    bestHandScore: 99,
    bestSingleRoundPoints: 0,
    winStreak: 0,
    createdAt,
    updatedAt: createdAt,
    ...overrides,
  };
}

test("Leaderboard: unauthenticated users cannot read or write standings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("leaderboard").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("leaderboard").orderBy("tournamentPoints", "desc").limit(50).get()
  );
  await assertFails(
    unauthDb.collection("leaderboard").doc(ALICE_UID).set(makeStanding(ALICE_UID, "Alice", now))
  );
});

test("Leaderboard: owner create, monotonic round update, bounded list query succeed; tampering & unbounded queries fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 15000);

  // Mirror CameoRepository.joinOrSyncLeaderboard create payload
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(makeStanding(ALICE_UID, "Alice Clause", created))
  );

  // Mirror CameoRepository.recordTournamentRoundResult monotonic update (win with handScore=4 => 180 pts)
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      displayName: "Alice Clause",
      provider: "google",
      wins: 1,
      gamesPlayed: 1,
      tournamentPoints: 180,
      bestHandScore: 4,
      bestSingleRoundPoints: 180,
      winStreak: 1,
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // Other signed-in player (Bob) CAN read Alice's public standing and run bounded leaderboard query
  await assertSucceeds(bobDb.collection("leaderboard").doc(ALICE_UID).get());
  await assertSucceeds(
    bobDb.collection("leaderboard").orderBy("tournamentPoints", "desc").limit(50).get()
  );

  // Unbounded list query or limit > 100 must fail
  await assertFails(bobDb.collection("leaderboard").get());
  await assertFails(
    bobDb.collection("leaderboard").orderBy("tournamentPoints", "desc").limit(150).get()
  );

  // Cross-user write must fail
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      wins: 99,
      gamesPlayed: 99,
      tournamentPoints: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Decreasing monotonic stats (wins or tournamentPoints) must fail
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      wins: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      tournamentPoints: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid invariants (wins > gamesPlayed, out-of-range bestSingleRoundPoints, immutable createdAt, ghost field) must fail
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      wins: 5,
      gamesPlayed: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      bestSingleRoundPoints: 999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      ...makeStanding(BOB_UID, "Bob", created),
      id: BOB_UID,
    })
  );
});

// --- /users/{userId}/devices/{deviceId} SECURITY & PAYLOAD TESTS ---

function makeDevice(deviceId, userId, createdAt) {
  return {
    deviceId,
    userId,
    deviceLabel: "Google Pixel 8",
    provider: "discord",
    discordId: "123456789012345678",
    discordUsername: "alice_holiday",
    appVersion: "1.0",
    createdAt,
    updatedAt: createdAt,
    lastSeenAt: createdAt,
  };
}

test("UserDevice: owner CRUD succeeds; cross-user, unauth, accessToken ghost field, and immutable createdAt fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const deviceId = "dev_1234567890abcdef";

  const aliceDeviceRef = aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc(deviceId);
  const bobDeviceRef = bobDb.collection("users").doc(ALICE_UID).collection("devices").doc(deviceId);
  const unauthDeviceRef = unauthDb.collection("users").doc(ALICE_UID).collection("devices").doc(deviceId);

  // Unauthenticated denied
  await assertFails(unauthDeviceRef.get());
  await assertFails(unauthDeviceRef.set(makeDevice(deviceId, ALICE_UID, created)));

  // Owner valid create & read/list
  await assertSucceeds(aliceDeviceRef.set(makeDevice(deviceId, ALICE_UID, created)));
  await assertSucceeds(aliceDeviceRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("devices").get());

  // Cross-user read/list/write/delete denied
  await assertFails(bobDeviceRef.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("devices").get());
  await assertFails(bobDeviceRef.update({ deviceLabel: "Hacked", updatedAt: new Date(Date.now() - 1000), lastSeenAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDeviceRef.delete());

  // Owner valid update
  await assertSucceeds(
    aliceDeviceRef.update({
      deviceLabel: "Google Pixel 8 Pro",
      provider: "discord",
      discordId: "123456789012345678",
      discordUsername: "alice_holiday",
      appVersion: "1.1",
      updatedAt: new Date(Date.now() - 2000),
      lastSeenAt: new Date(Date.now() - 2000),
    })
  );

  // Ghost secret field `accessToken` must be rejected on create and update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_secret_test_01").set({
      ...makeDevice("dev_secret_test_01", ALICE_UID, created),
      accessToken: "should_never_be_stored",
    })
  );
  await assertFails(
    aliceDeviceRef.update({
      accessToken: "should_never_be_stored",
      updatedAt: new Date(Date.now() - 1000),
      lastSeenAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt and future timestamp denied
  await assertFails(
    aliceDeviceRef.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
      lastSeenAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDeviceRef.update({
      lastSeenAt: new Date(Date.now() + 600000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner delete allowed
  await assertSucceeds(aliceDeviceRef.delete());
});

// --- /botLeaderboard/{botId} SECURITY & PAYLOAD TESTS ---

function makeBotStanding(botId, displayName, wonRound, handScore, winnerName, createdAt) {
  return {
    botId,
    displayName,
    wins: wonRound ? 1 : 0,
    losses: wonRound ? 0 : 1,
    gamesPlayed: 1,
    bestHandScore: handScore,
    lastOutcome: wonRound ? "won" : "lost",
    lastHandScore: handScore,
    lastWinnerName: winnerName,
    createdAt,
    updatedAt: createdAt,
  };
}

test("BotLeaderboard: unauth denied; signed-in create, monotonic update, bounded list succeed; tampering fails", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const botId = "dasherbot";

  // Unauthenticated denied
  await assertFails(unauthDb.collection("botLeaderboard").doc(botId).get());
  await assertFails(
    unauthDb.collection("botLeaderboard").orderBy("wins", "desc").limit(50).get()
  );
  await assertFails(
    unauthDb.collection("botLeaderboard").doc(botId).set(
      makeBotStanding(botId, "DasherBot", true, 3, "DasherBot", created)
    )
  );

  // Signed-in create with gamesPlayed == 1 succeeds
  await assertSucceeds(
    aliceDb.collection("botLeaderboard").doc(botId).set(
      makeBotStanding(botId, "DasherBot", true, 3, "DasherBot", created)
    )
  );

  // Another signed-in player can read, list (bounded), and monotonically update
  await assertSucceeds(bobDb.collection("botLeaderboard").doc(botId).get());
  await assertSucceeds(
    bobDb.collection("botLeaderboard").orderBy("wins", "desc").limit(50).get()
  );
  await assertSucceeds(
    bobDb.collection("botLeaderboard").doc(botId).update({
      displayName: "DasherBot",
      wins: 1,
      losses: 1,
      gamesPlayed: 2,
      bestHandScore: 3,
      lastOutcome: "lost",
      lastHandScore: 14,
      lastWinnerName: "Bob",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Unbounded list query or limit > 100 must fail
  await assertFails(bobDb.collection("botLeaderboard").get());
  await assertFails(
    bobDb.collection("botLeaderboard").orderBy("wins", "desc").limit(150).get()
  );

  // Decreasing wins/losses or mismatched gamesPlayed must fail
  await assertFails(
    aliceDb.collection("botLeaderboard").doc(botId).update({
      wins: 0,
      gamesPlayed: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("botLeaderboard").doc(botId).update({
      losses: 0,
      gamesPlayed: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("botLeaderboard").doc(botId).update({
      wins: 2,
      losses: 1,
      gamesPlayed: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid lastOutcome or delete denied
  await assertFails(
    aliceDb.collection("botLeaderboard").doc(botId).update({
      lastOutcome: "draw",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("botLeaderboard").doc(botId).delete());
});
