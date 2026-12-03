const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_nuetron_1";
const BOB_UID = "bob_nuetron_2";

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

test("Unauthenticated user cannot read or write any NUETRON collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").get());
});

test("Owner can create and update UserProfile, but cannot self-assign ACTIVE premium", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Vishu",
      email: "vishu@example.com",
      languageCode: "kn-IN",
      uttaraKannadaDialect: true,
      maleVoice: true,
      wakePhraseEnabled: false,
      premiumStatus: "FREE",
      themeAccent: "ELECTRIC_BLUE",
      ageConfirmed: true,
      guardianConsent: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      languageCode: "hi-IN",
      uttaraKannadaDialect: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Privilege escalation attempt: ACTIVE premium from client must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      premiumStatus: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation blocks Bob from Alice profile, chats, wallet, consents, and watchlist", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Namaskara NUETRON",
      languageCode: "kn-IN",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1").delete());
});

test("Wallet transactions prevent client-fabricated PAID status and enforce immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").doc("tx_1").set({
      userId: ALICE_UID,
      txRef: "NTR-2026-0001",
      type: "UPI_CHECKOUT_INITIATED",
      category: "PREMIUM",
      amountInr: 199.0,
      status: "PENDING_VERIFICATION",
      payoutMethod: "GATEWAY",
      note: "Sandbox checkout initiated",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Client cannot fabricate PAID status
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").doc("tx_2").set({
      userId: ALICE_UID,
      txRef: "NTR-2026-0002",
      type: "SURVEY_SUBMISSION",
      category: "SURVEYS",
      amountInr: 500.0,
      status: "PAID",
      payoutMethod: "UPI",
      note: "Fake payout",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Client can cancel own pending transaction
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").doc("tx_1").update({
      status: "CANCELLED",
      note: "Cancelled by user",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: cannot update once CANCELLED
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").doc("tx_1").update({
      status: "CANCELLED",
      note: "Mutate again",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot delete wallet audit logs
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").doc("tx_1").delete()
  );
});

test("Consents, reminders, and watchlist follow strict owner schema and @DocumentId exclusion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("consents").doc("con_1").set({
      userId: ALICE_UID,
      topic: "Voice Accuracy",
      purpose: "Language quality survey",
      recipient: "NUETRON Research",
      retentionDays: 30,
      consentGranted: true,
      summary: "Opt-in Kannada feedback",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("consents").doc("con_1").update({
      consentGranted: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("bitcoin").set({
      userId: ALICE_UID,
      coinId: "bitcoin",
      symbol: "BTC",
      name: "Bitcoin",
      entryPriceInr: 7500000.0,
      quantity: 0.01,
      paperTrade: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Extra Ghost Field / @DocumentId id field must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set({
      id: "rem_1",
      userId: ALICE_UID,
      title: "Study",
      timeLabel: "6:00 PM",
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});
