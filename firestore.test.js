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
const ADMIN_EMAIL = "maazwali35@gmail.com";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("announcements").where("active", "==", true).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      title: "Test",
      notes: "",
      category: "PERSONAL",
      priority: "MEDIUM",
      dueDate: "2026-12-10",
      completed: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile create, self-upgrade block, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid FREE profile create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      uiLanguage: "ENGLISH",
      aiLanguage: "AUTO",
      themeMode: "SYSTEM",
      planTier: "FREE",
      dailyAiCount: 0,
      dailyResetDate: "2026-12-10",
      totalAiCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-upgrading planTier
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "PREMIUM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read or listing
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Tasks, Reminders, Conversations, Messages & Library ownership rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Create task
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task1").set({
      userId: ALICE_UID,
      title: "Pay utility bill",
      notes: "Before 5 PM",
      category: "BILLS",
      priority: "HIGH",
      dueDate: "2026-12-10",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserves createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task2").set({
      id: "task2",
      userId: ALICE_UID,
      title: "Invalid ID field",
      notes: "",
      category: "PERSONAL",
      priority: "LOW",
      dueDate: "2026-12-10",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user task denial
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  // Conversation + message parent existence check
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv1").set({
      userId: ALICE_UID,
      title: "Bill help",
      lastMessage: "Hello",
      language: "AUTO",
      bookmarked: false,
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv1").collection("messages").doc("m1").set({
      userId: ALICE_UID,
      conversationId: "conv1",
      role: "USER",
      text: "Hello SamajhAI",
      createdAt: now,
    })
  );
});

test("Admin email spoofing with unverified email is rejected; verified admin succeeds", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  const realAdminDb = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 2000);

  await assertFails(
    spoofedAdminDb.collection("app_settings").doc("plan_limits").set({
      freeDailyLimit: 20,
      proDailyLimit: 150,
      premiumDailyLimit: 700,
      maxFileSizeMb: 15,
      updatedBy: "spoof_1",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    realAdminDb.collection("app_settings").doc("plan_limits").set({
      freeDailyLimit: 20,
      proDailyLimit: 150,
      premiumDailyLimit: 700,
      maxFileSizeMb: 15,
      updatedBy: "admin_1",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    realAdminDb.collection("announcements").doc("ann1").set({
      title: "Welcome",
      body: "SamajhAI is live",
      active: true,
      createdBy: "admin_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user can list active announcements, but cannot list unfiltered or write
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("announcements").where("active", "==", true).get());
  await assertFails(aliceDb.collection("announcements").get());
});

test("Reminders, Library, UsageRecords, Feedback & Cross-User Update Rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Reminder create & toggle
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem1").set({
      userId: ALICE_UID,
      title: "Pay electricity bill",
      notes: "Due tonight",
      category: "BILL",
      triggerAtMillis: Date.now() + 60000,
      notificationId: 101,
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem1").update({
      completed: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Library create & bookmark
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("lib1").set({
      userId: ALICE_UID,
      itemType: "PDF",
      title: "Rental Agreement Summary",
      summary: "Monthly rent 45,000 PKR",
      content: "Full summary text...",
      language: "ENGLISH",
      bookmarked: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("lib1").update({
      bookmarked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // UsageRecord create & count increment
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usageRecords").doc("2026-12-10_CHAT").set({
      userId: ALICE_UID,
      feature: "CHAT",
      dateKey: "2026-12-10",
      count: 1,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usageRecords").doc("2026-12-10_CHAT").update({
      count: 2,
    })
  );

  // Feedback create by owner, triage by admin only
  await assertSucceeds(
    aliceDb.collection("feedback").doc("fb1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      category: "GENERAL",
      message: "Love Urdu mode!",
      rating: 5,
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("feedback").doc("fb1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("feedback").doc("fb1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Only verified master admin can grant or revoke delegated admins
  await assertFails(
    aliceDb.collection("admins").doc(BOB_UID).set({
      email: "bob@example.com",
      addedBy: ALICE_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("admins").doc(BOB_UID).set({
      email: "bob@example.com",
      addedBy: "admin_1",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("app_settings").doc("plan_limits").set({
      freeDailyLimit: 25,
      proDailyLimit: 180,
      premiumDailyLimit: 800,
      maxFileSizeMb: 15,
      updatedBy: BOB_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(adminDb.collection("admins").doc(BOB_UID).delete());

  // Payment / Upgrade Request tests (Easypaisa / JazzCash / Receipt Image / Rejection Reason)
  await assertSucceeds(
    aliceDb.collection("upgrade_requests").doc("req1").set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      requestedPlan: "PRO",
      paymentMethod: "EASYPAISA",
      amountPkr: 1490,
      senderAccount: "Alice",
      transactionRef: "",
      receiptImageBase64: "data_base64_receipt_sample_payload_0123456789",
      notes: "Paid to Javed Iqbal 03703540363",
      status: "PENDING",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Owner cannot self-approve
  await assertFails(
    aliceDb.collection("upgrade_requests").doc("req1").update({
      status: "APPROVED",
      adminNote: "Self approved",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Cross-user read rejected
  await assertFails(bobDb.collection("upgrade_requests").doc("req1").get());
  // Admin rejecting WITHOUT a reason is blocked
  await assertFails(
    adminDb.collection("upgrade_requests").doc("req1").update({
      status: "REJECTED",
      adminNote: "",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Admin rejecting WITH a typed reason succeeds
  await assertSucceeds(
    adminDb.collection("upgrade_requests").doc("req1").update({
      status: "REJECTED",
      adminNote: "TID image blurry, please re-upload clear Easypaisa receipt.",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Admin approves request with message
  await assertSucceeds(
    adminDb.collection("upgrade_requests").doc("req1").update({
      status: "APPROVED",
      adminNote: "Receipt verified! Pro plan is now active.",
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("Diamond economy, 72h cooldown, share daily cap, atomic coupons, and QUIZ/CODE usage", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject FREE profile create above 60 starter Diamonds
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      uiLanguage: "ENGLISH",
      aiLanguage: "AUTO",
      themeMode: "SYSTEM",
      planTier: "FREE",
      dailyAiCount: 0,
      dailyResetDate: "2026-12-10",
      totalAiCount: 0,
      diamondBalance: 100,
      last72hBonusAtMillis: 0,
      shareRewardCount: 0,
      lastShareDate: "",
      lastCouponCode: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create profile with starter 60 Diamonds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      uiLanguage: "ENGLISH",
      aiLanguage: "AUTO",
      themeMode: "SYSTEM",
      planTier: "FREE",
      dailyAiCount: 0,
      dailyResetDate: "2026-12-10",
      totalAiCount: 0,
      diamondBalance: 60,
      last72hBonusAtMillis: 0,
      shareRewardCount: 0,
      lastShareDate: "",
      lastCouponCode: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner cannot arbitrarily inflate Diamonds on normal profile update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      diamondBalance: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can deduct Diamonds for AI usage + record QUIZ/CODE usage (60 -> 55)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyAiCount: 1,
      totalAiCount: 1,
      diamondBalance: 55,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usageRecords").doc("2026-12-10_QUIZ").set({
      userId: ALICE_UID,
      feature: "QUIZ",
      dateKey: "2026-12-10",
      count: 1,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usageRecords").doc("2026-12-10_CODE").set({
      userId: ALICE_UID,
      feature: "CODE",
      dateKey: "2026-12-10",
      count: 1,
      createdAt: now,
    })
  );

  // First 72-hour free chest claim succeeds (55 + 25 = 80)
  const claimNow = Date.now();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      diamondBalance: 80,
      last72hBonusAtMillis: claimNow,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Immediate second claim inside 72-hour cooldown is blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      diamondBalance: 105,
      last72hBonusAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Daily Share reward succeeds once per day, blocked on same day repeat (80 + 15 = 95)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      diamondBalance: 95,
      shareRewardCount: 1,
      lastShareDate: "2026-12-10",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      diamondBalance: 110,
      shareRewardCount: 2,
      lastShareDate: "2026-12-10",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Admin creates coupon XYZ50 (50 Diamonds, max 5 uses) & updates maxUses to 10; non-admin cannot create or edit coupon
  await assertFails(
    aliceDb.collection("coupons").doc("HACK50").set({
      code: "HACK50",
      diamondReward: 50,
      maxUses: 10,
      usedCount: 0,
      active: true,
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("coupons").doc("XYZ50").set({
      code: "XYZ50",
      diamondReward: 50,
      maxUses: 5,
      usedCount: 0,
      active: true,
      createdBy: "admin_1",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("coupons").doc("XYZ50").update({
      diamondReward: 50,
      maxUses: 10,
      active: true,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Alice atomically redeems XYZ50 once (95 + 50 = 145)
  const batchTs = new Date(Date.now() - 200);
  const batch1 = aliceDb.batch();
  batch1.set(aliceDb.collection("users").doc(ALICE_UID).collection("couponRedemptions").doc("XYZ50"), {
    userId: ALICE_UID,
    code: "XYZ50",
    diamondReward: 50,
    redeemedAt: batchTs,
  });
  batch1.update(aliceDb.collection("users").doc(ALICE_UID), {
    diamondBalance: 145,
    lastCouponCode: "XYZ50",
    updatedAt: batchTs,
  });
  batch1.update(aliceDb.collection("coupons").doc("XYZ50"), {
    usedCount: 1,
    updatedAt: batchTs,
  });
  await assertSucceeds(batch1.commit());

  // Re-redeeming XYZ50 by Alice fails
  const batch2 = aliceDb.batch();
  batch2.set(aliceDb.collection("users").doc(ALICE_UID).collection("couponRedemptions").doc("XYZ50"), {
    userId: ALICE_UID,
    code: "XYZ50",
    diamondReward: 50,
    redeemedAt: new Date(Date.now() - 100),
  });
  batch2.update(aliceDb.collection("users").doc(ALICE_UID), {
    diamondBalance: 195,
    lastCouponCode: "XYZ50",
    updatedAt: new Date(Date.now() - 100),
  });
  batch2.update(aliceDb.collection("coupons").doc("XYZ50"), {
    usedCount: 2,
    updatedAt: new Date(Date.now() - 100),
  });
  await assertFails(batch2.commit());
});

