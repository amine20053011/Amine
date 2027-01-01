const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_amine";
const ADMIN_EMAIL = "amine20050311@gmail.com";
const FOLLOWER_UID = "follower_123";
const VIP_UID = "vip_member_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function unverifiedAdminSpoofContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function validPublicPrediction(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    league: "دوري أبطال أوروبا",
    homeTeam: "ريال مدريد",
    awayTeam: "مانشستر سيتي",
    matchTime: "2027-01-02 21:00",
    matchDate: "2027-01-02",
    pick: "فوز ريال مدريد أو تعادل",
    odds: 1.85,
    confidence: 4,
    category: "FREE",
    status: "PENDING",
    visibility: "PUBLIC",
    analysis: "تفوق واضح على أرضية البرنابيو في المباريات الكبرى.",
    authorId: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validVipPrediction(overrides = {}) {
  return validPublicPrediction({
    category: "VIP",
    visibility: "VIP",
    odds: 2.15,
    confidence: 5,
    ...overrides,
  });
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("predictions").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("vip_predictions").where("visibility", "==", "VIP").get());
  await assertFails(unauth.collection("users").doc(FOLLOWER_UID).get());
  await assertFails(unauth.collection("settings").doc("app_config").get());
});

test("Email spoofing (unverified admin email) is strictly rejected", async () => {
  const spoofDb = unverifiedAdminSpoofContext().firestore();
  await assertFails(spoofDb.collection("predictions").doc("p1").set(validPublicPrediction({ authorId: "spoof_uid" })));
  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection("vip_predictions").where("visibility", "==", "VIP").get());
});

test("Admin can create, partially update status, and delete public predictions; follower can only read filtered", async () => {
  const adminDb = adminContext().firestore();
  const followerDb = testEnv.authenticatedContext(FOLLOWER_UID).firestore();

  await assertSucceeds(adminDb.collection("predictions").doc("tip_1").set(validPublicPrediction()));

  // Follower cannot write, update, delete, or run unfiltered list query
  await assertFails(followerDb.collection("predictions").doc("tip_2").set(validPublicPrediction({ authorId: FOLLOWER_UID })));
  await assertFails(followerDb.collection("predictions").doc("tip_1").update({ status: "WON", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(followerDb.collection("predictions").doc("tip_1").delete());
  await assertFails(followerDb.collection("predictions").get());

  // Follower CAN read filtered query matching Kotlin repository
  await assertSucceeds(followerDb.collection("predictions").where("visibility", "==", "PUBLIC").get());

  // Admin can update status and updatedAt without touching createdAt
  await assertSucceeds(
    adminDb.collection("predictions").doc("tip_1").update({
      status: "WON",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin cannot mutate immutable createdAt or inject shadow field or invalid odds
  await assertFails(
    adminDb.collection("predictions").doc("tip_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("predictions").doc("tip_shadow").set(validPublicPrediction({ extraField: true }))
  );
  await assertFails(
    adminDb.collection("predictions").doc("tip_bad_id").set(validPublicPrediction({ id: "tip_bad_id" }))
  );
  await assertFails(
    adminDb.collection("predictions").doc("tip_future").set(validPublicPrediction({ createdAt: new Date(Date.now() + 60000) }))
  );
  await assertFails(
    adminDb.collection("predictions").doc("tip_bad_odds").set(validPublicPrediction({ odds: 0.5 }))
  );

  await assertSucceeds(adminDb.collection("predictions").doc("tip_1").delete());
});

test("VIP predictions are strictly isolated from non-VIP followers and open to VIP members + admin", async () => {
  const adminDb = adminContext().firestore();
  const nonVipDb = testEnv.authenticatedContext(FOLLOWER_UID).firestore();
  const vipDb = testEnv.authenticatedContext(VIP_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(FOLLOWER_UID).set({
      userId: FOLLOWER_UID,
      displayName: "Follower One",
      email: "f1@example.com",
      vipEnabled: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(VIP_UID).set({
      userId: VIP_UID,
      displayName: "VIP Member",
      email: "vip@example.com",
      vipEnabled: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  await assertSucceeds(adminDb.collection("vip_predictions").doc("vip_1").set(validVipPrediction()));

  // Non-VIP follower is denied both get and list
  await assertFails(nonVipDb.collection("vip_predictions").doc("vip_1").get());
  await assertFails(nonVipDb.collection("vip_predictions").where("visibility", "==", "VIP").get());

  // VIP member can read filtered query matching Kotlin repository, cannot write
  await assertSucceeds(vipDb.collection("vip_predictions").doc("vip_1").get());
  await assertSucceeds(vipDb.collection("vip_predictions").where("visibility", "==", "VIP").get());
  await assertFails(vipDb.collection("vip_predictions").doc("vip_1").update({ status: "WON", updatedAt: new Date(Date.now() - 1000) }));
});

test("Users cannot self-escalate to VIP or list other users; admin manages VIP toggle", async () => {
  const followerDb = testEnv.authenticatedContext(FOLLOWER_UID).firestore();
  const otherDb = testEnv.authenticatedContext("other_user").firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 5000);

  // Self-create with vipEnabled: true MUST fail
  await assertFails(
    followerDb.collection("users").doc(FOLLOWER_UID).set({
      userId: FOLLOWER_UID,
      displayName: "Cheater",
      vipEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid self-create with vipEnabled: false succeeds
  await assertSucceeds(
    followerDb.collection("users").doc(FOLLOWER_UID).set({
      userId: FOLLOWER_UID,
      displayName: "Follower",
      email: "follower@example.com",
      vipEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self cannot escalate vipEnabled
  await assertFails(
    followerDb.collection("users").doc(FOLLOWER_UID).update({
      vipEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Self can update displayName only
  await assertSucceeds(
    followerDb.collection("users").doc(FOLLOWER_UID).update({
      displayName: "Updated Name",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // PII isolation: other user cannot get or list
  await assertFails(otherDb.collection("users").doc(FOLLOWER_UID).get());
  await assertFails(otherDb.collection("users").get());

  // Admin can list users and toggle vipEnabled
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(FOLLOWER_UID).update({
      vipEnabled: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Settings readable by signed-in followers, writable only by admin", async () => {
  const adminDb = adminContext().firestore();
  const followerDb = testEnv.authenticatedContext(FOLLOWER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("settings").doc("app_config").set({
      visibility: "PUBLIC",
      contactUrl: "https://t.me/tipsbyamine",
      contactLabel: "تواصل مع أمين لتفعيل VIP",
      vipMessage: "احصل على توقعات النخبة اليومية والكوبونات الخاصة.",
      dailyBannerText: "توقعات أمين اليومية جاهزة الآن",
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );

  await assertSucceeds(followerDb.collection("settings").doc("app_config").get());
  await assertFails(
    followerDb.collection("settings").doc("app_config").update({
      contactUrl: "https://evil.example.com",
      updatedBy: FOLLOWER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
