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

function baseTournament(ownerId, visibility = "PUBLIC") {
  const now = new Date(Date.now() - 2000);
  return {
    ownerId,
    memberUids: [ownerId],
    adminRoles: { [ownerId]: "TOURNAMENT_OWNER" },
    name: "SG Champions Cup",
    shortCode: "SGCC",
    description: "Annual club tournament",
    country: "International",
    location: "London",
    season: "2026/27",
    startDate: "2027-01-15",
    endDate: "2027-05-20",
    registrationDeadline: "2027-01-10",
    format: "WORLD_CUP",
    status: "PUBLISHED",
    visibility,
    registrationMode: "AUTOMATIC",
    maxTeams: 16,
    groupCount: 4,
    winPoints: 3,
    drawPoints: 1,
    lossPoints: 0,
    matchDurationMinutes: 90,
    doubleRoundRobin: false,
    rulesText: "FIFA Laws",
    sponsorName: "SG Sports",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write users or tournaments", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("tournaments").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("tournaments").doc("t1").set(baseTournament(ALICE_UID)));
});

test("User profile: owner can create/update; cross-user denied; immutable fields protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice FC",
      photoUrl: "",
      language: "en",
      themeMode: "DARK",
      favoriteTeams: ["rm"],
      favoriteLeagues: ["ucl"],
      favoritePlayers: [],
      reminderMatchIds: [],
      notifyGoals: true,
      notifyKickoff: true,
      notifyCards: true,
      notifyNews: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Coach Alice",
      language: "ar",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or edit Alice
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 1000) }));

  // Immutable createdAt cannot be mutated
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "TimeTraveler",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Tournaments: public query succeeds, private hidden from non-members, unfiltered query denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("tournaments").doc("pub_cup").set(baseTournament(ALICE_UID, "PUBLIC")));
  await assertSucceeds(aliceDb.collection("tournaments").doc("priv_cup").set(baseTournament(ALICE_UID, "PRIVATE")));

  // Bob can query PUBLIC tournaments and read pub_cup
  await assertSucceeds(bobDb.collection("tournaments").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(bobDb.collection("tournaments").doc("pub_cup").get());

  // Bob cannot read or modify priv_cup or pub_cup
  await assertFails(bobDb.collection("tournaments").doc("priv_cup").get());
  await assertFails(bobDb.collection("tournaments").doc("pub_cup").update({ name: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("tournaments").doc("pub_cup").delete());

  // Unfiltered list query fails
  await assertFails(bobDb.collection("tournaments").get());

  // Alice can query her own via memberUids
  await assertSucceeds(aliceDb.collection("tournaments").where("memberUids", "array-contains", ALICE_UID).get());
});

test("Tournament subcollections: teams, matches, audit logs enforce member authorization", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(aliceDb.collection("tournaments").doc("cup1").set(baseTournament(ALICE_UID, "PUBLIC")));

  // Alice adds a team
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("cup1").collection("teams").doc("team1").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visibility: "PUBLIC",
      name: "SG Lions",
      shortName: "SGL",
      country: "England",
      groupName: "A",
      coachName: "Alice",
      stadium: "SG Arena",
      primaryColorHex: "#00A8FF",
      secondaryColorHex: "#FFFFFF",
      seed: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read PUBLIC team list with filter, cannot write
  await assertSucceeds(
    bobDb.collection("tournaments").doc("cup1").collection("teams").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    bobDb.collection("tournaments").doc("cup1").collection("teams").doc("team2").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visibility: "PUBLIC",
      name: "Fake Team",
      shortName: "FAK",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Audit logs are immutable & strictly private to managers
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("cup1").collection("auditLogs").doc("log1").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      actorUid: ALICE_UID,
      actorName: "Alice",
      action: "TEAM_ADDED",
      details: "Added SG Lions",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("tournaments").doc("cup1").collection("auditLogs").doc("log1").get());
  await assertFails(aliceDb.collection("tournaments").doc("cup1").collection("auditLogs").doc("log1").delete());
});

test("Notifications: scoped to userId, partial update only changes readFlag", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").set({
      userId: ALICE_UID,
      title: "Match Reminder",
      body: "Kickoff in 30m",
      category: "KICKOFF",
      readFlag: false,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").update({ readFlag: true })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").update({ title: "Tampered" })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
});

test("Super Admin RBAC: owner email manages adminProfiles; regular users cannot self-escalate", async () => {
  const OWNER_UID = "owner_sg_01";
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "surahatagumaneh50@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const unverifiedOwnerDb = testEnv.authenticatedContext("fake_owner", {
    email: "surahatagumaneh50@gmail.com",
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Regular user cannot self-register as SUPER_ADMIN or MATCH_OPERATOR
  await assertFails(
    aliceDb.collection("adminProfiles").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      assignedTournamentIds: [],
      permissions: ["ALL"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unverified email claim cannot impersonate owner
  await assertFails(
    unverifiedOwnerDb.collection("adminProfiles").doc("fake_owner").set({
      uid: "fake_owner",
      email: "surahatagumaneh50@gmail.com",
      displayName: "Fake",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified owner can create their SUPER_ADMIN profile & assign Alice as MATCH_OPERATOR
  await assertSucceeds(
    ownerDb.collection("adminProfiles").doc(OWNER_UID).set({
      uid: OWNER_UID,
      email: "surahatagumaneh50@gmail.com",
      displayName: "SG Owner",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      assignedTournamentIds: [],
      permissions: ["ALL"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ownerDb.collection("adminProfiles").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Operator",
      role: "MATCH_OPERATOR",
      status: "ACTIVE",
      assignedTournamentIds: ["cup1"],
      permissions: ["LIVE_CONTROL"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Match Operator CANNOT escalate themselves to SUPER_ADMIN
  await assertFails(
    aliceDb.collection("adminProfiles").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can manage API metadata & Platform Settings; Alice (non-Super-Admin) cannot
  await assertSucceeds(
    ownerDb.collection("platformSettings").doc("global").set({
      platformName: "SG Football",
      tagline: "Live. Score. Enjoy.",
      maintenanceMode: false,
      allowNewRegistrations: true,
      allowTournamentCreation: true,
      sessionTimeoutMinutes: 60,
      requireTwoFactorForAdmins: true,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("platformSettings").doc("global").update({
      maintenanceMode: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    ownerDb.collection("apiConfigurations").doc("primary").set({
      providerName: "Demo Adapter",
      connectionStatus: "DEMO_MODE",
      syncEnabled: false,
      dailyQuota: 1000,
      usedQuota: 0,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("apiConfigurations").doc("primary").update({
      connectionStatus: "CONNECTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Global audit logs are immutable (append-only)
  await assertSucceeds(
    ownerDb.collection("platformAuditLogs").doc("audit1").set({
      actorUid: OWNER_UID,
      actorEmail: "surahatagumaneh50@gmail.com",
      actorName: "SG Owner",
      action: "ADMIN_ROLE_UPDATED",
      entityType: "ADMIN",
      entityId: ALICE_UID,
      previousValue: "NONE",
      newValue: "MATCH_OPERATOR",
      reason: "Assigned match operator",
      createdAt: now,
    })
  );
  await assertFails(ownerDb.collection("platformAuditLogs").doc("audit1").update({ reason: "tampered" }));
  await assertFails(ownerDb.collection("platformAuditLogs").doc("audit1").delete());
});

test("Live Match Events & Penalty Attempts: owner/admin manage; non-members blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(aliceDb.collection("tournaments").doc("cup_live").set(baseTournament(ALICE_UID, "PUBLIC")));
  const matchRef = aliceDb.collection("tournaments").doc("cup_live").collection("matches").doc("m1");
  await assertSucceeds(
    matchRef.set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visibility: "PUBLIC",
      homeTeamId: "h1",
      homeTeamName: "Real SG",
      awayTeamId: "a1",
      awayTeamName: "Barca SG",
      homeScore: 0,
      awayScore: 0,
      roundName: "Final",
      roundOrder: 1,
      matchday: 1,
      status: "LIVE",
      matchPhase: "FIRST_HALF",
      minute: 12,
      pausedFlag: false,
      officialConfirmed: false,
      shootoutHomeScore: 0,
      shootoutAwayScore: 0,
      shootoutStatus: "NONE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice records a goal event & penalty shootout attempt
  await assertSucceeds(
    matchRef.collection("events").doc("ev1").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visibility: "PUBLIC",
      matchId: "m1",
      teamId: "h1",
      teamName: "Real SG",
      teamSide: "HOME",
      playerId: "p1",
      playerName: "Striker A",
      assistPlayerId: "",
      assistPlayerName: "",
      eventType: "GOAL",
      minute: 12,
      extraMinute: 0,
      description: "Clean finish",
      verificationStatus: "CONFIRMED",
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    matchRef.collection("penaltyAttempts").doc("pen1").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visibility: "PUBLIC",
      matchId: "m1",
      mode: "SHOOTOUT",
      teamSide: "HOME",
      teamId: "h1",
      teamName: "Real SG",
      shooterId: "p1",
      shooterName: "Striker A",
      goalkeeperName: "Keeper B",
      attemptNumber: 1,
      minute: 120,
      outcome: "SCORED",
      notes: "",
      createdBy: ALICE_UID,
      createdAt: now,
    })
  );

  // Bob can read PUBLIC events with filter, cannot forge events or penalties
  await assertSucceeds(bobDb.collection("tournaments").doc("cup_live").collection("matches").doc("m1").collection("events").where("visibility", "==", "PUBLIC").get());
  await assertFails(
    bobDb.collection("tournaments").doc("cup_live").collection("matches").doc("m1").collection("events").doc("ev_fake").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visibility: "PUBLIC",
      matchId: "m1",
      teamSide: "AWAY",
      eventType: "GOAL",
      minute: 90,
      verificationStatus: "CONFIRMED",
      createdBy: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("tournaments").doc("cup_live").collection("matches").doc("m1").collection("penaltyAttempts").doc("pen_fake").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visibility: "PUBLIC",
      matchId: "m1",
      mode: "SHOOTOUT",
      teamSide: "AWAY",
      shooterName: "Hacker",
      attemptNumber: 1,
      outcome: "SCORED",
      createdBy: BOB_UID,
      createdAt: now,
    })
  );
});

test("Connected Ecosystem: global teams/players reusable; Tournament A/B isolated; Super Admin full access", async () => {
  const OWNER_UID = "owner_sg_01";
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "surahatagumaneh50@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice creates a reusable global team & global player
  await assertSucceeds(
    aliceDb.collection("teams").doc("g_lions").set({
      ownerId: ALICE_UID,
      managerUid: ALICE_UID,
      managerName: "Alice",
      name: "SG Lions FC",
      shortName: "SGL",
      country: "England",
      city: "London",
      stadium: "Lions Park",
      primaryColorHex: "#00A8FF",
      secondaryColorHex: "#FFFFFF",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("players").doc("gp_striker").set({
      ownerId: ALICE_UID,
      teamId: "g_lions",
      teamName: "SG Lions FC",
      fullName: "Marcus Striker",
      nationality: "England",
      position: "FWD",
      shirtNumber: 9,
      age: 24,
      careerGoals: 12,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT edit or delete Alice's global team/player
  await assertFails(bobDb.collection("teams").doc("g_lions").update({ name: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("teams").doc("g_lions").delete());
  await assertFails(bobDb.collection("players").doc("gp_striker").delete());

  // Alice creates Tournament A; Bob creates Tournament B & links Alice's global team (reusing without duplicating)
  await assertSucceeds(aliceDb.collection("tournaments").doc("tourn_a").set({
    ...baseTournament(ALICE_UID, "PUBLIC"),
    adminPermissions: { [ALICE_UID]: ["MANAGE_TEAMS", "MANAGE_PLAYERS"] },
    requirePlayerApproval: true,
  }));
  await assertSucceeds(bobDb.collection("tournaments").doc("tourn_b").set(baseTournament(BOB_UID, "PUBLIC")));

  // Bob reads global team & links it into Tournament B
  await assertSucceeds(bobDb.collection("teams").doc("g_lions").get());
  await assertSucceeds(
    bobDb.collection("tournaments").doc("tourn_b").collection("teams").doc("reg_lions_b").set({
      ownerId: BOB_UID,
      memberUids: [BOB_UID],
      visibility: "PUBLIC",
      tournamentId: "tourn_b",
      globalTeamId: "g_lions",
      name: "SG Lions FC",
      shortName: "SGL",
      registrationStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice registers team & player in Tournament A
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tourn_a").collection("teams").doc("reg_lions_a").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visibility: "PUBLIC",
      tournamentId: "tourn_a",
      globalTeamId: "g_lions",
      name: "SG Lions FC",
      shortName: "SGL",
      registrationStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tourn_a").collection("players").doc("sq_p1").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visibility: "PUBLIC",
      tournamentId: "tourn_a",
      globalPlayerId: "gp_striker",
      globalTeamId: "g_lions",
      teamId: "reg_lions_a",
      teamName: "SG Lions FC",
      fullName: "Marcus Striker",
      position: "FWD",
      shirtNumber: 9,
      squadRole: "STARTING_XI",
      eligibilityStatus: "ELIGIBLE",
      registrationStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-tournament isolation: Alice CANNOT manage Tournament B; Bob CANNOT manage Tournament A
  await assertFails(
    aliceDb.collection("tournaments").doc("tourn_b").collection("teams").doc("reg_lions_b").update({
      groupName: "Z",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("tournaments").doc("tourn_a").collection("players").doc("sq_p1").update({
      squadRole: "RESERVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Granular permissions & requirePlayerApproval update works for owner
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tourn_a").update({
      requirePlayerApproval: false,
      adminPermissions: { [ALICE_UID]: ["MANAGE_TEAMS", "MANAGE_PLAYERS"], [BOB_UID]: ["MANAGE_FIXTURES"] },
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Removing team from Tournament B succeeds while leaving global /teams/g_lions intact
  await assertSucceeds(bobDb.collection("tournaments").doc("tourn_b").collection("teams").doc("reg_lions_b").delete());
  await assertSucceeds(aliceDb.collection("teams").doc("g_lions").get());

  // Verified Super Admin can manage any tournament
  await assertSucceeds(
    ownerDb.collection("tournaments").doc("tourn_a").update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Creator & Organization System: atomic signup, verification guard, follow isolation, expiring invites, and Super Admin governance", async () => {
  const OWNER_UID = "owner_sg_01";
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "surahatagumaneh50@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@sgfootball.test",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@sgfootball.test",
    email_verified: true,
  }).firestore();
  const carolDb = testEnv.authenticatedContext("carol_789", {
    email: "carol@sgfootball.test",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);
  const futureExpiry = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);
  const pastExpiry = new Date(Date.now() - 60000);

  // 1. Creator profile requires acceptedTerms == true and blocks self-suspension
  await assertFails(
    aliceDb.collection("creatorProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Creator",
      username: "alicecreator",
      acceptedTerms: false,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Atomic batch: creatorProfile + organization + ORG_OWNER member succeeds
  const batch = aliceDb.batch();
  const orgRef = aliceDb.collection("organizations").doc("org_sg_united");
  batch.set(aliceDb.collection("creatorProfiles").doc(ALICE_UID), {
    userId: ALICE_UID,
    fullName: "Alice Creator",
    username: "alicecreator",
    email: "alice@sgfootball.test",
    country: "England",
    city: "London",
    defaultOrganizationId: "org_sg_united",
    defaultLanguage: "en",
    defaultVisibility: "PUBLIC",
    acceptedTerms: true,
    status: "ACTIVE",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(orgRef, {
    ownerId: ALICE_UID,
    memberUids: [ALICE_UID],
    name: "SG United Org",
    username: "sg-united",
    orgType: "INDEPENDENT_ORGANIZER",
    country: "England",
    city: "London",
    publicProfileEnabled: true,
    showContactPublicly: true,
    defaultVisibility: "PUBLIC",
    defaultLanguage: "en",
    verificationStatus: "UNVERIFIED",
    status: "ACTIVE",
    followerUids: [],
    followerCount: 0,
    pageVisits: 0,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("organizationMembers").doc(`org_sg_united_${ALICE_UID}`), {
    organizationId: "org_sg_united",
    userId: ALICE_UID,
    displayName: "Alice Creator",
    email: "alice@sgfootball.test",
    role: "ORG_OWNER",
    invitationStatus: "ACCEPTED",
    joinedAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Cross-user creator profile read/update denied; creator cannot self-suspend
  await assertFails(bobDb.collection("creatorProfiles").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("creatorProfiles").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 3. Organization owner CANNOT self-approve VERIFIED, CAN request PENDING
  await assertFails(
    aliceDb.collection("organizations").doc("org_sg_united").update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("organizations").doc("org_sg_united").update({
      verificationStatus: "PENDING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 4. Non-member (Bob) can follow/unfollow public org ONLY via followerUids/followerCount
  await assertSucceeds(
    bobDb.collection("organizations").doc("org_sg_united").update({
      followerUids: [BOB_UID],
      followerCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("organizations").doc("org_sg_united").update({
      name: "Hijacked Org",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 5. Uninvited user CANNOT self-join organizationMembers
  await assertFails(
    carolDb.collection("organizationMembers").doc("org_sg_united_carol_789").set({
      organizationId: "org_sg_united",
      userId: "carol_789",
      displayName: "Carol Intruder",
      email: "carol@sgfootball.test",
      role: "ORG_ADMIN",
      invitationStatus: "ACCEPTED",
      joinedAt: now,
      updatedAt: now,
    })
  );

  // 6. Owner cannot invite directly as ORG_OWNER
  await assertFails(
    aliceDb.collection("organizationInvitations").doc("inv_owner_bad").set({
      organizationId: "org_sg_united",
      organizationName: "SG United Org",
      inviterUid: ALICE_UID,
      inviteeEmail: "bob@sgfootball.test",
      inviteeUid: "",
      role: "ORG_OWNER",
      status: "PENDING",
      expiresAt: futureExpiry,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 7. Expired invitation cannot be created or accepted
  await assertFails(
    aliceDb.collection("organizationInvitations").doc("inv_expired").set({
      organizationId: "org_sg_united",
      organizationName: "SG United Org",
      inviterUid: ALICE_UID,
      inviteeEmail: "bob@sgfootball.test",
      inviteeUid: "",
      role: "MATCH_OPERATOR",
      status: "PENDING",
      expiresAt: pastExpiry,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 8. Valid expiring invitation: Carol (third party) cannot accept; Bob atomically accepts & joins
  await assertSucceeds(
    aliceDb.collection("organizationInvitations").doc("inv_bob_1").set({
      organizationId: "org_sg_united",
      organizationName: "SG United Org",
      inviterUid: ALICE_UID,
      inviterName: "Alice Creator",
      inviteeEmail: "bob@sgfootball.test",
      inviteeUid: "",
      role: "TOURNAMENT_MANAGER",
      permissions: ["MANAGE_TEAMS"],
      assignedTournamentIds: [],
      inviteToken: "tok_abc123",
      status: "PENDING",
      expiresAt: futureExpiry,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    carolDb.collection("organizationInvitations").doc("inv_bob_1").update({
      status: "ACCEPTED",
      inviteeUid: "carol_789",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const acceptBatch = bobDb.batch();
  acceptBatch.update(bobDb.collection("organizationInvitations").doc("inv_bob_1"), {
    status: "ACCEPTED",
    inviteeUid: BOB_UID,
    updatedAt: new Date(Date.now() - 1000),
  });
  acceptBatch.set(bobDb.collection("organizationMembers").doc(`org_sg_united_${BOB_UID}`), {
    organizationId: "org_sg_united",
    userId: BOB_UID,
    displayName: "Bob Manager",
    email: "bob@sgfootball.test",
    role: "TOURNAMENT_MANAGER",
    permissions: ["MANAGE_TEAMS"],
    assignedTournamentIds: [],
    invitationStatus: "ACCEPTED",
    inviteId: "inv_bob_1",
    joinedAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  });
  acceptBatch.update(bobDb.collection("organizations").doc("org_sg_united"), {
    memberUids: [ALICE_UID, BOB_UID],
    lastAcceptedInviteId: "inv_bob_1",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(acceptBatch.commit());

  // Non-owner collaborator (Bob) CANNOT add third parties to memberUids
  await assertFails(
    bobDb.collection("organizations").doc("org_sg_united").update({
      memberUids: [ALICE_UID, BOB_UID, "carol_789"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 9. Super Admin can verify & suspend organization
  await assertSucceeds(
    ownerDb.collection("organizations").doc("org_sg_united").update({
      verificationStatus: "VERIFIED",
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    ownerDb.collection("creatorProfiles").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Match updates & Live Control Center batches stay under rule expression limit and keep validation intact", async () => {
  const OWNER_UID = "VwagAGKS6tOqGaWCNACkpD3I9Za2";
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "surahatagumaneh50@gmail.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(ownerDb.collection("tournaments").doc("t_match").set(baseTournament(OWNER_UID, "PUBLIC")));
  const mRef = ownerDb.collection("tournaments").doc("t_match").collection("matches").doc("m_full");
  await assertSucceeds(
    mRef.set({
      ownerId: OWNER_UID,
      memberUids: [OWNER_UID],
      visibility: "PUBLIC",
      homeTeamId: "tm1",
      homeTeamName: "SG Alpha",
      homeShort: "SGA",
      homeColorHex: "#00A8FF",
      awayTeamId: "tm2",
      awayTeamName: "SG Beta",
      awayShort: "SGB",
      awayColorHex: "#FF304F",
      homeScore: 0,
      awayScore: 0,
      halfTimeScore: "0-0",
      roundName: "Matchday 1",
      roundOrder: 1,
      matchday: 1,
      groupName: "A",
      bracketSlot: 0,
      nextMatchId: "",
      kickoffDate: "2027-01-10 (MD 1)",
      kickoffTime: "18:00",
      venue: "SG Arena",
      referee: "Ref A",
      assistantReferee1: "AR1",
      assistantReferee2: "AR2",
      fourthOfficial: "4th",
      matchCommissioner: "Comm",
      matchOperatorId: OWNER_UID,
      status: "SCHEDULED",
      matchPhase: "NOT_STARTED",
      minute: 0,
      stoppageTime: 0,
      pausedFlag: false,
      officialConfirmed: false,
      shootoutHomeScore: 0,
      shootoutAwayScore: 0,
      shootoutStatus: "NONE",
      shootoutWinner: "",
      tournamentId: "t_match",
      homeGlobalTeamId: "g1",
      awayGlobalTeamId: "g2",
      notes: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 1. Live Match Control START_MATCH atomic batch
  const startBatch = ownerDb.batch();
  startBatch.update(mRef, {
    status: "LIVE",
    matchPhase: "FIRST_HALF",
    minute: 1,
    pausedFlag: false,
    officialConfirmed: false,
    updatedAt: new Date(Date.now() - 1000),
  });
  startBatch.set(mRef.collection("events").doc("ev_ko"), {
    ownerId: OWNER_UID,
    memberUids: [OWNER_UID],
    visibility: "PUBLIC",
    matchId: "m_full",
    teamId: "",
    teamName: "",
    teamSide: "OFFICIAL",
    playerId: "",
    playerName: "",
    assistPlayerId: "",
    assistPlayerName: "",
    eventType: "KICKOFF",
    minute: 1,
    extraMinute: 0,
    description: "Kickoff! First half underway.",
    verificationStatus: "CONFIRMED",
    createdBy: OWNER_UID,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(startBatch.commit());

  // 2. Match officials & clock update
  await assertSucceeds(
    mRef.update({
      venue: "National Stadium",
      referee: "Ref B",
      assistantReferee1: "AR1 B",
      assistantReferee2: "AR2 B",
      fourthOfficial: "4th B",
      matchCommissioner: "Comm B",
      minute: 45,
      notes: "Solid first half",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 3. Match result update
  await assertSucceeds(
    mRef.update({
      homeScore: 2,
      awayScore: 1,
      status: "FINISHED",
      minute: 90,
      notes: "Final whistle",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // 4. Security guards still enforced: non-member, out-of-range score, invalid status, immutable ownerId/createdAt, extra key
  await assertFails(
    bobDb.collection("tournaments").doc("t_match").collection("matches").doc("m_full").update({
      homeScore: 9,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    mRef.update({ homeScore: 99, updatedAt: new Date(Date.now() - 100) })
  );
  await assertFails(
    mRef.update({ status: "INVALID", updatedAt: new Date(Date.now() - 100) })
  );
  await assertFails(
    mRef.update({ ownerId: BOB_UID, updatedAt: new Date(Date.now() - 100) })
  );
  await assertFails(
    mRef.update({ hackedField: "nope", updatedAt: new Date(Date.now() - 100) })
  );
});


