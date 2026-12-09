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
const ALICE_EMAIL = "alice@gmail.com";
const BOB_UID = "bob_456";
const BOB_EMAIL = "bob@gmail.com";
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "nasiruddinsifat40@gmail.com";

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

test("Unauthenticated user: cannot read accounts or subscriptions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("accounts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current").get());
  await assertFails(unauthDb.collection("activation_codes").get());
});

test("Authenticated user: can create their own account and profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      displayName: "Alice",
      currency: "BDT",
      language: "en",
      themeMode: "dark"
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("bkash_acc").set({
      name: "bKash Personal",
      type: "BKASH",
      balance: 1500,
      accountNumber: "01700000000"
    })
  );
});

test("Authenticated user: cannot read another user's accounts or subscription", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).collection("accounts").doc("secret_acc").set({
      name: "Alice Secret Bank",
      type: "BANK",
      balance: 50000
    });
    const now = new Date(Date.now() - 1000);
    await context.firestore().collection("users").doc(ALICE_UID).collection("subscription").doc("current").set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      planType: "FREE_TRIAL",
      status: "ACTIVE",
      trialUsed: true,
      durationDays: 7,
      trialStartedAt: now,
      expiresAt: new Date(Date.now() + 5 * 86400000),
      createdAt: now,
      updatedAt: now
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("accounts").doc("secret_acc").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current").get()
  );
});

test("Authenticated user: cannot write into another user's transactions", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("txn1").set({
      title: "Hacked Txn",
      amount: 100,
      type: "SPENT",
      category: "Food",
      accountId: "acc1",
      accountName: "Cash",
      date: "2026-10-23"
    })
  );
});

test("Subscription 7-day trial: initializes once, cannot reset expiration, cannot delete, cannot exceed 7 days", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);
  const sevenDaysLater = new Date(Date.now() + 7 * 86400000 - 5000);
  const subRef = aliceDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current");

  // 1. Forging 30-day trial fails
  await assertFails(
    subRef.set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      planType: "FREE_TRIAL",
      status: "ACTIVE",
      trialUsed: true,
      durationDays: 7,
      trialStartedAt: now,
      expiresAt: new Date(Date.now() + 30 * 86400000),
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Valid 7-day trial creation succeeds
  await assertSucceeds(
    subRef.set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      planType: "FREE_TRIAL",
      status: "ACTIVE",
      trialUsed: true,
      durationDays: 7,
      trialStartedAt: now,
      expiresAt: sevenDaysLater,
      lastSyncedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Heartbeat clock sync update succeeds
  await assertSucceeds(
    subRef.update({
      lastSyncedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 4. Attempting to reset trial expiration on login fails
  await assertFails(
    subRef.update({
      expiresAt: new Date(Date.now() + 7 * 86400000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 5. Attempting to self-upgrade without activation code fails
  await assertFails(
    subRef.update({
      planType: "PREMIUM_YEARLY",
      durationDays: 365,
      expiresAt: new Date(Date.now() + 365 * 86400000 - 5000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 6. Attempting to delete subscription to re-trigger trial fails
  await assertFails(subRef.delete());
});

test("Activation codes: admin only creation, Gmail-locked atomic one-time redemption, rejects reuse & wrong Gmail & unverified email", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceUnverifiedDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: false,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();

  const codeId = "MW-YR26-ALICE-9911";
  const now = new Date(Date.now() - 1000);

  // 1. Regular user cannot create an activation code
  await assertFails(
    aliceDb.collection("activation_codes").doc(codeId).set({
      code: codeId,
      allowedEmail: ALICE_EMAIL,
      planType: "PREMIUM_YEARLY",
      durationDays: 365,
      isUsed: false,
      createdAt: now,
    })
  );

  // 2. Spoofed unverified admin cannot create code
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofAdminDb.collection("activation_codes").doc(codeId).set({
      code: codeId,
      allowedEmail: ALICE_EMAIL,
      planType: "PREMIUM_YEARLY",
      durationDays: 365,
      isUsed: false,
      createdAt: now,
    })
  );

  // 3. Verified admin creates Gmail-locked code for Alice
  await assertSucceeds(
    adminDb.collection("activation_codes").doc(codeId).set({
      code: codeId,
      allowedEmail: ALICE_EMAIL,
      planType: "PREMIUM_YEARLY",
      durationDays: 365,
      isUsed: false,
      createdAt: now,
    })
  );

  // 4. Regular users cannot list activation codes
  await assertFails(aliceDb.collection("activation_codes").get());
  await assertFails(bobDb.collection("activation_codes").get());

  // 5. Initialize Alice's 7-day trial first
  const aliceSubRef = aliceDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current");
  await assertSucceeds(
    aliceSubRef.set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      planType: "FREE_TRIAL",
      status: "ACTIVE",
      trialUsed: true,
      durationDays: 7,
      trialStartedAt: now,
      expiresAt: new Date(Date.now() + 7 * 86400000 - 5000),
      lastSyncedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 6. Bob cannot read or redeem Alice's code
  await assertFails(bobDb.collection("activation_codes").doc(codeId).get());
  const bobBatch = bobDb.batch();
  bobBatch.update(bobDb.collection("activation_codes").doc(codeId), {
    isUsed: true,
    usedByUid: BOB_UID,
    usedByEmail: BOB_EMAIL,
    usedAt: now,
  });
  bobBatch.set(bobDb.collection("users").doc(BOB_UID).collection("subscription").doc("current"), {
    userId: BOB_UID,
    email: BOB_EMAIL,
    planType: "PREMIUM_YEARLY",
    status: "ACTIVE",
    trialUsed: true,
    durationDays: 365,
    activationCode: codeId,
    trialStartedAt: now,
    activatedAt: now,
    expiresAt: new Date(Date.now() + 365 * 86400000 - 5000),
    lastSyncedAt: now,
    createdAt: now,
    updatedAt: now,
  });
  await assertFails(bobBatch.commit());

  // 7. Unverified Alice cannot redeem
  const unverifiedBatch = aliceUnverifiedDb.batch();
  unverifiedBatch.update(aliceUnverifiedDb.collection("activation_codes").doc(codeId), {
    isUsed: true,
    usedByUid: ALICE_UID,
    usedByEmail: ALICE_EMAIL,
    usedAt: now,
  });
  unverifiedBatch.update(aliceUnverifiedDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current"), {
    planType: "PREMIUM_YEARLY",
    status: "ACTIVE",
    durationDays: 365,
    activationCode: codeId,
    activatedAt: now,
    expiresAt: new Date(Date.now() + 365 * 86400000 - 5000),
    email: ALICE_EMAIL,
    lastSyncedAt: now,
    updatedAt: now,
  });
  await assertFails(unverifiedBatch.commit());

  // 8. Verified Alice atomically redeems her Gmail-locked code -> succeeds!
  const aliceBatch = aliceDb.batch();
  aliceBatch.update(aliceDb.collection("activation_codes").doc(codeId), {
    isUsed: true,
    usedByUid: ALICE_UID,
    usedByEmail: ALICE_EMAIL,
    usedAt: now,
  });
  aliceBatch.update(aliceSubRef, {
    planType: "PREMIUM_YEARLY",
    status: "ACTIVE",
    durationDays: 365,
    activationCode: codeId,
    activatedAt: now,
    expiresAt: new Date(Date.now() + 365 * 86400000 - 5000),
    email: ALICE_EMAIL,
    lastSyncedAt: now,
    updatedAt: now,
  });
  await assertSucceeds(aliceBatch.commit());

  // 9. Reusing the same code fails!
  const reuseBatch = aliceDb.batch();
  reuseBatch.update(aliceDb.collection("activation_codes").doc(codeId), {
    isUsed: true,
    usedByUid: ALICE_UID,
    usedByEmail: ALICE_EMAIL,
    usedAt: now,
  });
  reuseBatch.update(aliceSubRef, {
    planType: "PREMIUM_YEARLY",
    status: "ACTIVE",
    durationDays: 365,
    activationCode: codeId,
    activatedAt: now,
    expiresAt: new Date(Date.now() + 365 * 86400000 - 5000),
    email: ALICE_EMAIL,
    lastSyncedAt: now,
    updatedAt: now,
  });
  await assertFails(reuseBatch.commit());
});
