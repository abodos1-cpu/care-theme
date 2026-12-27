const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_001";
const ADMIN_EMAIL = "abo.d.o.s1@gmail.com";
const ALICE_UID = "alice_car_001";
const ALICE_EMAIL = "alice@gmail.com";
const BOB_UID = "bob_car_002";
const BOB_EMAIL = "bob@gmail.com";

const CODE_1 = "HV9-A1B2-C3D4-E5F6";
const DEVICE_A = "HV9-1111-2222-3333";
const DEVICE_B = "HV9-4444-5555-6666";
const CERT_PREFIX = "89:AC:1F:A7";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function adminCtx(emailVerified = true) {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: emailVerified,
  });
}

function makeUnusedCodePayload(createdByUid, now = new Date(Date.now() - 2000)) {
  return {
    status: "unused",
    batchTag: "H9-BATCH-1",
    createdByUid,
    createdAt: now,
    updatedAt: now,
  };
}

function makeLicensePayload({
  userId,
  ownerEmail,
  boundDeviceId,
  activationCodeId,
  now = new Date(Date.now() - 2000),
}) {
  return {
    userId,
    ownerEmail,
    boundDeviceId,
    boundCertPrefix: CERT_PREFIX,
    activationCodeId,
    status: "active",
    transferCount: 0,
    allowImmediateTransfer: false,
    boundAt: now,
    lastHeartbeatAt: now,
    lastTransferAt: now,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("licenses").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("activation_codes").doc(CODE_1).get());
  await assertFails(
    unauthDb.collection("licenses").doc(ALICE_UID).set(
      makeLicensePayload({
        userId: ALICE_UID,
        ownerEmail: ALICE_EMAIL,
        boundDeviceId: DEVICE_A,
        activationCodeId: CODE_1,
      })
    )
  );
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoofedDb = adminCtx(false).firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(
    spoofedDb.collection("activation_codes").doc(CODE_1).set(
      makeUnusedCodePayload(ADMIN_UID, now)
    )
  );
  await assertFails(spoofedDb.collection("licenses").get());
  await assertFails(spoofedDb.collection("activation_codes").get());
});

test("Verified admin can create and list activation codes; customers cannot create or scrape codes", async () => {
  const ownerDb = adminCtx(true).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    ownerDb.collection("activation_codes").doc(CODE_1).set(
      makeUnusedCodePayload(ADMIN_UID, now)
    )
  );
  await assertSucceeds(ownerDb.collection("activation_codes").get());

  // Customer cannot create codes or list codes
  await assertFails(
    aliceDb.collection("activation_codes").doc("HV9-FAKE-0000-1111").set(
      makeUnusedCodePayload(ALICE_UID, now)
    )
  );
  await assertFails(aliceDb.collection("activation_codes").get());
});

test("Atomic batch redemption binds one code to one device license and rejects reuse", async () => {
  const ownerDb = adminCtx(true).firestore();
  const t0 = new Date(Date.now() - 5000);
  await assertSucceeds(
    ownerDb.collection("activation_codes").doc(CODE_1).set(
      makeUnusedCodePayload(ADMIN_UID, t0)
    )
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();

  // Attempting to mark code redeemed WITHOUT creating license fails (atomicity guard)
  const t1 = new Date(Date.now() - 2000);
  await assertFails(
    aliceDb.collection("activation_codes").doc(CODE_1).update({
      status: "redeemed",
      redeemedByUid: ALICE_UID,
      redeemedDeviceId: DEVICE_A,
      redeemedAt: t1,
      updatedAt: t1,
    })
  );

  // Attempting to create license WITHOUT redeeming the code fails
  await assertFails(
    aliceDb.collection("licenses").doc(ALICE_UID).set(
      makeLicensePayload({
        userId: ALICE_UID,
        ownerEmail: ALICE_EMAIL,
        boundDeviceId: DEVICE_A,
        activationCodeId: CODE_1,
        now: t1,
      })
    )
  );

  // Atomic batch redemption succeeds
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("activation_codes").doc(CODE_1), {
    status: "redeemed",
    redeemedByUid: ALICE_UID,
    redeemedDeviceId: DEVICE_A,
    redeemedAt: t1,
    updatedAt: t1,
  });
  batch.set(
    aliceDb.collection("licenses").doc(ALICE_UID),
    makeLicensePayload({
      userId: ALICE_UID,
      ownerEmail: ALICE_EMAIL,
      boundDeviceId: DEVICE_A,
      activationCodeId: CODE_1,
      now: t1,
    })
  );
  await assertSucceeds(batch.commit());

  // Bob cannot reuse the already-redeemed code or read Alice's code/license
  await assertFails(bobDb.collection("activation_codes").doc(CODE_1).get());
  await assertFails(bobDb.collection("licenses").doc(ALICE_UID).get());
  const bobBatch = bobDb.batch();
  bobBatch.update(bobDb.collection("activation_codes").doc(CODE_1), {
    status: "redeemed",
    redeemedByUid: BOB_UID,
    redeemedDeviceId: DEVICE_B,
    redeemedAt: t1,
    updatedAt: t1,
  });
  bobBatch.set(
    bobDb.collection("licenses").doc(BOB_UID),
    makeLicensePayload({
      userId: BOB_UID,
      ownerEmail: BOB_EMAIL,
      boundDeviceId: DEVICE_B,
      activationCodeId: CODE_1,
      now: t1,
    })
  );
  await assertFails(bobBatch.commit());
});

test("Silent heartbeat works only for matching active device; 60-day transfer cooldown is strictly enforced", async () => {
  const daysMs = 24 * 60 * 60 * 1000;
  const fiftyNineDaysAgo = new Date(Date.now() - 59 * daysMs);
  const sixtyOneDaysAgo = new Date(Date.now() - 61 * daysMs);

  // Seed Alice's license bound 59 days ago
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("activation_codes").doc(CODE_1).set({
      status: "redeemed",
      batchTag: "H9",
      createdByUid: ADMIN_UID,
      redeemedByUid: ALICE_UID,
      redeemedDeviceId: DEVICE_A,
      redeemedAt: fiftyNineDaysAgo,
      createdAt: fiftyNineDaysAgo,
      updatedAt: fiftyNineDaysAgo,
    });
    await db.collection("licenses").doc(ALICE_UID).set(
      makeLicensePayload({
        userId: ALICE_UID,
        ownerEmail: ALICE_EMAIL,
        boundDeviceId: DEVICE_A,
        activationCodeId: CODE_1,
        now: fiftyNineDaysAgo,
      })
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const ownerDb = adminCtx(true).firestore();
  const now = new Date(Date.now() - 1000);

  // Silent heartbeat succeeds for matching boundDeviceId
  await assertSucceeds(
    aliceDb.collection("licenses").doc(ALICE_UID).update({
      lastHeartbeatAt: now,
      updatedAt: now,
    })
  );

  // Shadow field injection rejected on heartbeat
  await assertFails(
    aliceDb.collection("licenses").doc(ALICE_UID).update({
      lastHeartbeatAt: now,
      updatedAt: now,
      ghostAdmin: true,
    })
  );

  // Transfer BEFORE 60 days (59 days elapsed) MUST FAIL
  await assertFails(
    aliceDb.collection("licenses").doc(ALICE_UID).update({
      boundDeviceId: DEVICE_B,
      boundCertPrefix: CERT_PREFIX,
      lastTransferAt: now,
      lastHeartbeatAt: now,
      transferCount: 1,
      allowImmediateTransfer: false,
      updatedAt: now,
    })
  );

  // Admin can unlock immediate transfer override for broken screen replacement
  await assertSucceeds(
    ownerDb.collection("licenses").doc(ALICE_UID).update({
      allowImmediateTransfer: true,
      updatedAt: now,
    })
  );

  // Now Alice can transfer to DEVICE_B immediately and allowImmediateTransfer resets to false
  await assertSucceeds(
    aliceDb.collection("licenses").doc(ALICE_UID).update({
      boundDeviceId: DEVICE_B,
      boundCertPrefix: CERT_PREFIX,
      lastTransferAt: now,
      lastHeartbeatAt: now,
      transferCount: 1,
      allowImmediateTransfer: false,
      updatedAt: now,
    })
  );

  // Seed Bob at 61 days ago -> self-service transfer succeeds without admin override
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("licenses").doc(BOB_UID).set(
      makeLicensePayload({
        userId: BOB_UID,
        ownerEmail: BOB_EMAIL,
        boundDeviceId: DEVICE_A,
        activationCodeId: CODE_1,
        now: sixtyOneDaysAgo,
      })
    );
  });
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    bobDb.collection("licenses").doc(BOB_UID).update({
      boundDeviceId: DEVICE_B,
      boundCertPrefix: CERT_PREFIX,
      lastTransferAt: now,
      lastHeartbeatAt: now,
      transferCount: 1,
      allowImmediateTransfer: false,
      updatedAt: now,
    })
  );
});

test("Revoked license blocks heartbeats and transfers; future timestamps fail", async () => {
  const past = new Date(Date.now() - 10_000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("licenses").doc(ALICE_UID).set({
      ...makeLicensePayload({
        userId: ALICE_UID,
        ownerEmail: ALICE_EMAIL,
        boundDeviceId: DEVICE_A,
        activationCodeId: CODE_1,
        now: past,
      }),
      status: "revoked",
      allowImmediateTransfer: true,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    aliceDb.collection("licenses").doc(ALICE_UID).update({
      lastHeartbeatAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("licenses").doc(ALICE_UID).update({
      boundDeviceId: DEVICE_B,
      boundCertPrefix: CERT_PREFIX,
      lastTransferAt: now,
      lastHeartbeatAt: now,
      transferCount: 1,
      allowImmediateTransfer: false,
      updatedAt: now,
    })
  );
  // Tampered future timestamp rejected on users profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      createdAt: new Date(Date.now() + 60_000),
      updatedAt: now,
    })
  );
});

test("User profile create/update parity, OWNER_DIRECT admin license, and same-device transfer rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();
  const ownerDb = adminCtx(true).firestore();
  const t0 = new Date(Date.now() - 5000);
  const t1 = new Date(Date.now() - 2000);

  // Alice can create and update her profile (with optional displayName)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice H9",
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: ALICE_EMAIL,
      displayName: "Alice Updated",
      updatedAt: t1,
    })
  );

  // Cross-user read/write on users/{userId} is denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      email: BOB_EMAIL,
      updatedAt: t1,
    })
  );

  // Verified admin can claim OWNER_DIRECT license without an activation code; non-admin cannot
  await assertSucceeds(
    ownerDb.collection("licenses").doc(ADMIN_UID).set(
      makeLicensePayload({
        userId: ADMIN_UID,
        ownerEmail: ADMIN_EMAIL,
        boundDeviceId: DEVICE_A,
        activationCodeId: "OWNER_DIRECT",
        now: t0,
      })
    )
  );
  await assertFails(
    bobDb.collection("licenses").doc(BOB_UID).set(
      makeLicensePayload({
        userId: BOB_UID,
        ownerEmail: BOB_EMAIL,
        boundDeviceId: DEVICE_B,
        activationCodeId: "OWNER_DIRECT",
        now: t0,
      })
    )
  );

  // Even when allowImmediateTransfer=true, transferring to the exact same boundDeviceId is rejected
  await assertSucceeds(
    ownerDb.collection("licenses").doc(ADMIN_UID).update({
      allowImmediateTransfer: true,
      updatedAt: t1,
    })
  );
  await assertFails(
    ownerDb.collection("licenses").doc(ADMIN_UID).update({
      boundDeviceId: DEVICE_A,
      boundCertPrefix: CERT_PREFIX,
      lastTransferAt: t1,
      lastHeartbeatAt: t1,
      transferCount: 1,
      allowImmediateTransfer: false,
      updatedAt: t1,
    })
  );
});

test("Vehicle requests: customer create/list/delete isolation and admin fulfillment rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();
  const ownerDb = adminCtx(true).firestore();

  const t0 = new Date(Date.now() - 4000);
  const t1 = new Date(Date.now() - 1000);
  const reqId = "req_yaris_2008_001";

  const validRequestPayload = {
    userId: ALICE_UID,
    userEmail: ALICE_EMAIL,
    deviceId: DEVICE_A,
    vin: "JTDKW923181085908",
    makeEn: "Toyota",
    modelEn: "Yaris",
    year: "2008",
    colorId: "white",
    displayTitleAr: "تويوتا يارس 2008",
    status: "pending",
    createdAt: t0,
    updatedAt: t0,
  };

  // Unauthenticated cannot read or create
  await assertFails(unauthDb.collection("vehicle_requests").doc(reqId).set(validRequestPayload));
  await assertFails(unauthDb.collection("vehicle_requests").get());

  // Customer cannot self-fulfill or inject shadow keys
  await assertFails(
    aliceDb.collection("vehicle_requests").doc("req_bad_status").set({
      ...validRequestPayload,
      status: "fulfilled",
    })
  );
  await assertFails(
    aliceDb.collection("vehicle_requests").doc("req_bad_ghost").set({
      ...validRequestPayload,
      isPriority: true,
    })
  );

  // Customer can create valid pending request
  await assertSucceeds(
    aliceDb.collection("vehicle_requests").doc(reqId).set(validRequestPayload)
  );

  // Owner filtered query succeeds; unfiltered list fails for customer
  await assertSucceeds(
    aliceDb.collection("vehicle_requests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("vehicle_requests").get());

  // Cross-user read/update/delete denied for Bob
  await assertFails(bobDb.collection("vehicle_requests").doc(reqId).get());
  await assertFails(
    bobDb.collection("vehicle_requests").doc(reqId).update({
      status: "fulfilled",
      updatedAt: t1,
    })
  );
  await assertFails(bobDb.collection("vehicle_requests").doc(reqId).delete());

  // Customer cannot self-update status to fulfilled
  await assertFails(
    aliceDb.collection("vehicle_requests").doc(reqId).update({
      status: "fulfilled",
      assignedModelId: "toyota_yaris_2008",
      updatedAt: t1,
    })
  );

  // Admin can list all requests and mark request fulfilled
  await assertSucceeds(ownerDb.collection("vehicle_requests").get());
  await assertSucceeds(
    ownerDb.collection("vehicle_requests").doc(reqId).update({
      status: "fulfilled",
      assignedModelId: "toyota_yaris_2008",
      adminNote: "تمت الإضافة للمستودع وتخصيصها لشاشتك",
      updatedAt: t1,
    })
  );

  // Once fulfilled, customer cannot delete the fulfilled audit record; admin can
  await assertFails(aliceDb.collection("vehicle_requests").doc(reqId).delete());
  await assertSucceeds(ownerDb.collection("vehicle_requests").doc(reqId).delete());
});

test("Support & maintenance requests: customer isolation and admin AI triage rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();
  const ownerDb = adminCtx(true).firestore();

  const t0 = new Date(Date.now() - 4000);
  const t1 = new Date(Date.now() - 1000);
  const ticketId = "sup_maint_001";

  const validSupportPayload = {
    userId: ALICE_UID,
    userEmail: ALICE_EMAIL,
    deviceId: DEVICE_A,
    category: "maintenance",
    title: "تحديث خرائط GPS ومشكلة صوت",
    description: "أحتاج فحص تأخير الخريطة على شاشة السيارة أثناء القيادة السريعة.",
    vehicleContext: "تويوتا كامري 2025 (أبيض)",
    appVersion: "4.0",
    status: "pending",
    createdAt: t0,
    updatedAt: t0,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("support_requests").doc(ticketId).set(validSupportPayload));
  await assertFails(unauthDb.collection("support_requests").get());

  // Customer cannot set aiPriority or self-resolve on create
  await assertFails(
    aliceDb.collection("support_requests").doc("sup_bad_priority").set({
      ...validSupportPayload,
      aiPriority: "urgent",
    })
  );
  await assertFails(
    aliceDb.collection("support_requests").doc("sup_bad_status").set({
      ...validSupportPayload,
      status: "resolved",
    })
  );

  // Valid customer ticket succeeds
  await assertSucceeds(
    aliceDb.collection("support_requests").doc(ticketId).set(validSupportPayload)
  );

  // Scoped customer query succeeds; unfiltered list fails
  await assertSucceeds(
    aliceDb.collection("support_requests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("support_requests").get());

  // Cross-user Bob denied
  await assertFails(bobDb.collection("support_requests").doc(ticketId).get());
  await assertFails(bobDb.collection("support_requests").doc(ticketId).delete());

  // Customer cannot self-update priority or status
  await assertFails(
    aliceDb.collection("support_requests").doc(ticketId).update({
      status: "resolved",
      updatedAt: t1,
    })
  );

  // Owner admin can list all tickets and triage status + aiPriority + adminNote
  await assertSucceeds(ownerDb.collection("support_requests").get());
  await assertSucceeds(
    ownerDb.collection("support_requests").doc(ticketId).update({
      status: "resolved",
      aiPriority: "urgent",
      adminNote: "تمت معالجة المشكلة في التحديث القادم",
      updatedAt: t1,
    })
  );

  // Once resolved, customer cannot delete; admin can
  await assertFails(aliceDb.collection("support_requests").doc(ticketId).delete());
  await assertSucceeds(ownerDb.collection("support_requests").doc(ticketId).delete());
});

test("App config owner_alerts: owner-only write, HTTPS webhook validation, signed-in read-only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const ownerDb = adminCtx(true).firestore();
  const now = new Date(Date.now() - 1000);

  const validConfig = {
    autoEmailEnabled: true,
    ownerEmail: "abo.d.o.s1@gmail.com",
    webhookUrl: "https://alerts.example.workers.dev/car-theme",
    updatedAt: now,
  };

  // Unauthenticated and non-admin customer cannot write or inject secrets
  await assertFails(unauthDb.collection("app_config").doc("owner_alerts").set(validConfig));
  await assertFails(aliceDb.collection("app_config").doc("owner_alerts").set(validConfig));

  // Admin cannot write non-HTTPS webhook or extra secret fields
  await assertFails(
    ownerDb.collection("app_config").doc("owner_alerts").set({
      ...validConfig,
      webhookUrl: "http://insecure.example.com/hook",
    })
  );
  await assertFails(
    ownerDb.collection("app_config").doc("owner_alerts").set({
      ...validConfig,
      telegramBotToken: "123456:SHOULD_NEVER_BE_IN_FIRESTORE",
    })
  );

  // Admin valid write succeeds
  await assertSucceeds(ownerDb.collection("app_config").doc("owner_alerts").set(validConfig));

  // Signed-in customer can get owner_alerts, cannot list collection, unauthenticated denied
  await assertSucceeds(aliceDb.collection("app_config").doc("owner_alerts").get());
  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(unauthDb.collection("app_config").doc("owner_alerts").get());
});



