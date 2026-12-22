const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ember_123";
const BOB_UID = "bob_arcane_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validEntry(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Pity Timer Escalation Tuning",
    phase: "ENDGAME",
    category: "GRIND",
    status: "DRAFT",
    iterationVersion: 1,
    promptText: "How should pity scaling protect against dry streaks in 2.5D ARPG mapping?",
    content: "Apply escalating soft-pity after 1.5x expected runs so long dry streaks feel fair without breaking chase economy.",
    inspirationTags: ["Torchlight", "PoE"],
    sourceType: "MANUAL",
    createdAt: past,
    updatedAt: past,
    ...overrides,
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

test("Unauthenticated user cannot read, list, or write entries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("entries").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("entries").doc("e1").set(validEntry(ALICE_UID))
  );
});

test("Authenticated owner can create, list, get, update, and delete valid entries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const entriesRef = aliceDb.collection("users").doc(ALICE_UID).collection("entries");

  // Empty list query succeeds without undefined property error
  await assertSucceeds(entriesRef.orderBy("updatedAt", "desc").get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(entriesRef.doc("entry_1").set(validEntry(ALICE_UID)));

  // Get & list
  await assertSucceeds(entriesRef.doc("entry_1").get());
  await assertSucceeds(entriesRef.orderBy("updatedAt", "desc").get());

  // Partial update preserving immutable userId & createdAt
  await assertSucceeds(
    entriesRef.doc("entry_1").update({
      title: "Pity Timer v2",
      iterationVersion: 2,
      status: "TESTING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete
  await assertSucceeds(entriesRef.doc("entry_1").delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("entries").doc("bob_1").set(validEntry(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobEntries = aliceDb.collection("users").doc(BOB_UID).collection("entries");

  await assertFails(bobEntries.get());
  await assertFails(bobEntries.doc("bob_1").get());
  await assertFails(bobEntries.doc("bob_1").update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobEntries.doc("bob_1").delete());
  await assertFails(bobEntries.doc("alice_inject").set(validEntry(ALICE_UID)));
});

test("Invalid schemas, extra keys, bad enums, future timestamps, and immutable mutations are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const entriesRef = aliceDb.collection("users").doc(ALICE_UID).collection("entries");

  // Extra @DocumentId `id` field rejected
  await assertFails(entriesRef.doc("bad_id").set({ ...validEntry(ALICE_UID), id: "bad_id" }));

  // Ghost field rejected
  await assertFails(entriesRef.doc("ghost").set({ ...validEntry(ALICE_UID), isAdmin: true }));

  // Bad enum rejected
  await assertFails(entriesRef.doc("bad_enum").set(validEntry(ALICE_UID, { phase: "ALPHA" })));

  // Spoofed userId rejected
  await assertFails(entriesRef.doc("spoof").set(validEntry(BOB_UID)));

  // Future timestamp rejected
  await assertFails(
    entriesRef.doc("future").set(validEntry(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Oversized tags array rejected
  await assertFails(
    entriesRef.doc("many_tags").set(validEntry(ALICE_UID, { inspirationTags: ["a", "b", "c", "d", "e", "f", "g", "h", "i"] }))
  );

  // Valid create followed by immutable createdAt mutation rejected
  await assertSucceeds(entriesRef.doc("imm_1").set(validEntry(ALICE_UID)));
  await assertFails(
    entriesRef.doc("imm_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Revision snapshots support owner create/list/delete and block updates and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const revRef = aliceDb.collection("users").doc(ALICE_UID).collection("entries").doc("entry_rev").collection("revisions");
  const past = new Date(Date.now() - 2000);

  const validRev = {
    userId: ALICE_UID,
    entryId: "entry_rev",
    versionNumber: 1,
    title: "Pity Timer v1",
    phase: "ENDGAME",
    category: "GRIND",
    status: "DRAFT",
    changeNote: "Initial draft",
    promptText: "How should pity work?",
    content: "Soft pity starts at 1.5x.",
    inspirationTags: ["PoE"],
    createdAt: past,
  };

  await assertSucceeds(revRef.doc("rev_1").set(validRev));
  await assertSucceeds(revRef.orderBy("versionNumber", "desc").get());
  await assertFails(revRef.doc("rev_1").update({ changeNote: "Tampered" }));
  await assertFails(revRef.doc("rev_bad").set({ ...validRev, entryId: "other_entry" }));
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("entries").doc("entry_rev").collection("revisions").get()
  );
  await assertSucceeds(revRef.doc("rev_1").delete());
});
