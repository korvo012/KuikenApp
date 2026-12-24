const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const SAMPLE_HASH = "a".repeat(64);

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

test("Unauthenticated user cannot read or write users, map_pins, news_likes, or news_comments", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("map_pins")
      .where("schoolCode", "==", "kuiken_2010")
      .where("visibleOnMap", "==", true)
      .get()
  );
  await assertFails(
    unauthDb.collection("news_likes").where("schoolCode", "==", "kuiken_2010").get()
  );
  await assertFails(
    unauthDb.collection("news_comments").where("schoolCode", "==", "kuiken_2010").get()
  );
  await assertFails(
    unauthDb.collection("news_likes").doc(`post_1__${ALICE_UID}`).set({
      userId: ALICE_UID,
      newsId: "post_1",
      schoolCode: "kuiken_2010",
      authorName: "Арухан",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    unauthDb.collection("news_comments").doc("c_1").set({
      newsId: "post_1",
      userId: ALICE_UID,
      schoolCode: "kuiken_2010",
      authorName: "Арухан",
      authorRole: "Оқушы",
      text: "Керемет!",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update their private user registration and public map pin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Арухан Жұлаева",
      login: "arukhan_k",
      phone: "+77015554433",
      email: "arukhan@example.kz",
      passwordHash: SAMPLE_HASH,
      roleLabel: "Оқушы",
      areaName: "Шағырлы көшесі",
      latitude: 45.3195,
      longitude: 55.2041,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("map_pins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Арухан Жұлаева",
      login: "arukhan_k",
      roleLabel: "Оқушы",
      areaName: "Шағырлы көшесі",
      schoolCode: "kuiken_2010",
      visibleOnMap: true,
      latitude: 45.3195,
      longitude: 55.2041,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update on map pin
  await assertSucceeds(
    aliceDb.collection("map_pins").doc(ALICE_UID).update({
      areaName: "Бейнеу орталығы",
      latitude: 45.3201,
      longitude: 55.205,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable field change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user PII isolation and filtered map_pins query alignment", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const created = new Date(Date.now() - 10000);
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Боб Сейтов",
      login: "bob_s",
      phone: "+77770001122",
      email: "bob@example.kz",
      passwordHash: SAMPLE_HASH,
      roleLabel: "Ата-ана",
      areaName: "Бейнеу",
      latitude: 45.317,
      longitude: 55.201,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("map_pins").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Боб Сейтов",
      login: "bob_s",
      roleLabel: "Ата-ана",
      areaName: "Бейнеу",
      schoolCode: "kuiken_2010",
      visibleOnMap: true,
      latitude: 45.317,
      longitude: 55.201,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // PII isolated: Alice cannot read or modify Bob's /users doc
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ fullName: "Hack" }));

  // Filtered community map query succeeds
  await assertSucceeds(
    aliceDb
      .collection("map_pins")
      .where("schoolCode", "==", "kuiken_2010")
      .where("visibleOnMap", "==", true)
      .get()
  );

  // Unfiltered map_pins list query must be rejected
  await assertFails(aliceDb.collection("map_pins").get());

  // Alice cannot overwrite Bob's map pin
  await assertFails(aliceDb.collection("map_pins").doc(BOB_UID).update({ fullName: "Hack" }));
});

test("News likes: registered users can like/unlike own like, read school likes, and cannot spoof or delete others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const aliceLikeId = `fb_baseline_1__${ALICE_UID}`;

  // Valid create matching composite ID newsId__uid
  await assertSucceeds(
    aliceDb.collection("news_likes").doc(aliceLikeId).set({
      userId: ALICE_UID,
      newsId: "fb_baseline_1",
      schoolCode: "kuiken_2010",
      authorName: "Арухан Жұлаева",
      createdAt: now,
    })
  );

  // Mismatched doc ID rejected (prevents duplicate likes per user per post)
  await assertFails(
    aliceDb.collection("news_likes").doc("random_like_id").set({
      userId: ALICE_UID,
      newsId: "fb_baseline_1",
      schoolCode: "kuiken_2010",
      authorName: "Арухан Жұлаева",
      createdAt: now,
    })
  );

  // Ghost field (@DocumentId `id` or extra field) rejected
  await assertFails(
    aliceDb.collection("news_likes").doc(`fb_baseline_2__${ALICE_UID}`).set({
      id: `fb_baseline_2__${ALICE_UID}`,
      userId: ALICE_UID,
      newsId: "fb_baseline_2",
      schoolCode: "kuiken_2010",
      authorName: "Арухан Жұлаева",
      createdAt: now,
    })
  );

  // Bob can read filtered likes among registered users, unfiltered query rejected
  await assertSucceeds(
    bobDb.collection("news_likes").where("schoolCode", "==", "kuiken_2010").get()
  );
  await assertFails(bobDb.collection("news_likes").get());

  // Bob cannot update or delete Alice's like
  await assertFails(bobDb.collection("news_likes").doc(aliceLikeId).update({ authorName: "Hijack" }));
  await assertFails(bobDb.collection("news_likes").doc(aliceLikeId).delete());

  // Alice can unlike (delete her own like)
  await assertSucceeds(aliceDb.collection("news_likes").doc(aliceLikeId).delete());
});

test("News comments: registered users can post, read, edit/delete own comments, with strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 4000);

  // Alice posts a comment (no `id` field in map)
  await assertSucceeds(
    aliceDb.collection("news_comments").doc("comment_1").set({
      newsId: "fb_baseline_1",
      userId: ALICE_UID,
      schoolCode: "kuiken_2010",
      authorName: "Арухан Жұлаева",
      authorRole: "Оқушы",
      text: "Мектебімізге сәттілік тілеймін!",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject empty or >500-char comment text, spoofed userId, future timestamp, or ghost field
  await assertFails(
    aliceDb.collection("news_comments").doc("comment_bad_empty").set({
      newsId: "fb_baseline_1",
      userId: ALICE_UID,
      schoolCode: "kuiken_2010",
      authorName: "Арухан Жұлаева",
      authorRole: "Оқушы",
      text: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("news_comments").doc("comment_bad_long").set({
      newsId: "fb_baseline_1",
      userId: ALICE_UID,
      schoolCode: "kuiken_2010",
      authorName: "Арухан Жұлаева",
      authorRole: "Оқушы",
      text: "x".repeat(501),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("news_comments").doc("comment_bad_spoof").set({
      newsId: "fb_baseline_1",
      userId: BOB_UID,
      schoolCode: "kuiken_2010",
      authorName: "Боб",
      authorRole: "Ата-ана",
      text: "Spoof",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("news_comments").doc("comment_bad_future").set({
      newsId: "fb_baseline_1",
      userId: ALICE_UID,
      schoolCode: "kuiken_2010",
      authorName: "Арухан",
      authorRole: "Оқушы",
      text: "Future",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Bob can query school comments; unfiltered list fails
  await assertSucceeds(
    bobDb.collection("news_comments").where("schoolCode", "==", "kuiken_2010").get()
  );
  await assertFails(bobDb.collection("news_comments").get());

  // Bob cannot edit or delete Alice's comment
  await assertFails(
    bobDb.collection("news_comments").doc("comment_1").update({
      text: "Hacked comment",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("news_comments").doc("comment_1").delete());

  // Alice can edit her own comment text cleanly; immutable fields cannot be mutated
  await assertSucceeds(
    aliceDb.collection("news_comments").doc("comment_1").update({
      text: "Жаңартылған пікір: керемет жаңалық!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("news_comments").doc("comment_1").update({
      newsId: "fb_baseline_2",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can delete her own comment
  await assertSucceeds(aliceDb.collection("news_comments").doc("comment_1").delete());
});

test("User directory: strict owner & verified admin access, email spoof & password field rejection", async () => {
  const ADMIN_UID = "admin_uid_001";
  const ADMIN_EMAIL = "zhulaeva.arukhan@mangystauedu.kz";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.kz",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.kz",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const created = new Date(Date.now() - 5000);

  // Alice creates her password-free directory record with profile details
  await assertSucceeds(
    aliceDb.collection("user_directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Арухан Жұлаева",
      login: "arukhan_k",
      phone: "+77015554433",
      email: "arukhan@example.kz",
      roleLabel: "Оқушы",
      areaName: "Шағырлы көшесі",
      schoolCode: "kuiken_2010",
      authMethod: "google",
      birthDate: "15.03.2009",
      gender: "Әйел",
      schoolClass: "11 «А»",
      teachingSubject: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject oversized birthDate/gender/schoolClass or password field in user_directory
  await assertFails(
    bobDb.collection("user_directory").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Боб Сейтов",
      login: "bob_s",
      phone: "+77770001122",
      email: "bob@example.kz",
      roleLabel: "Мұғалім",
      areaName: "Бейнеу",
      schoolCode: "kuiken_2010",
      authMethod: "google",
      birthDate: "x".repeat(25),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("user_directory").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Боб Сейтов",
      login: "bob_s",
      phone: "+77770001122",
      email: "bob@example.kz",
      roleLabel: "Ата-ана",
      areaName: "Бейнеу",
      schoolCode: "kuiken_2010",
      authMethod: "google",
      password: "secret",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice can read & update her own directory entry including teacher IIN & experience
  await assertSucceeds(aliceDb.collection("user_directory").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("user_directory").doc(ALICE_UID).update({
      areaName: "Бейнеу орталығы",
      roleLabel: "Мұғалім",
      schoolClass: "",
      teachingSubject: "Математика",
      iin: "900101300112",
      experienceYears: "12",
      linkedTeacherId: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject oversized IIN (>12 chars)
  await assertFails(
    aliceDb.collection("user_directory").doc(ALICE_UID).update({
      iin: "90010130011299",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read, list, or modify Alice's directory entry
  await assertFails(bobDb.collection("user_directory").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("user_directory").where("schoolCode", "==", "kuiken_2010").get()
  );
  await assertFails(
    bobDb.collection("user_directory").doc(ALICE_UID).update({ fullName: "Hacked" })
  );

  // Unverified admin email spoof must be denied
  await assertFails(spoofedAdminDb.collection("user_directory").doc(ALICE_UID).get());
  await assertFails(
    spoofedAdminDb.collection("user_directory").where("schoolCode", "==", "kuiken_2010").get()
  );

  // Verified school admin can read and run filtered list query; unfiltered list still fails
  await assertSucceeds(verifiedAdminDb.collection("user_directory").doc(ALICE_UID).get());
  await assertSucceeds(
    verifiedAdminDb.collection("user_directory").where("schoolCode", "==", "kuiken_2010").get()
  );
  await assertFails(verifiedAdminDb.collection("user_directory").get());

  // Seed Alice's map pin so we can verify admin cleanup vs non-admin denial
  await assertSucceeds(
    aliceDb.collection("map_pins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Арухан Жұлаева",
      login: "arukhan_k",
      roleLabel: "Оқушы",
      areaName: "Шағырлы көшесі",
      schoolCode: "kuiken_2010",
      visibleOnMap: true,
      latitude: 45.3195,
      longitude: 55.2041,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob and unverified admin spoof cannot delete Alice's directory entry or map pin
  await assertFails(bobDb.collection("user_directory").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("map_pins").doc(ALICE_UID).delete());
  await assertFails(spoofedAdminDb.collection("map_pins").doc(ALICE_UID).delete());

  // Verified school admin can delete non-admin user directory entry and map pin
  await assertSucceeds(verifiedAdminDb.collection("user_directory").doc(ALICE_UID).delete());
  await assertSucceeds(verifiedAdminDb.collection("map_pins").doc(ALICE_UID).delete());
});

test("Registration claims: prevent duplicate phone/email claims while allowing owner and admin cleanup", async () => {
  const ADMIN_UID = "admin_uid_001";
  const ADMIN_EMAIL = "zhulaeva.arukhan@mangystauedu.kz";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const created = new Date(Date.now() - 5000);
  const phoneClaimId = `phone_${"1".repeat(64)}`;
  const emailClaimId = `email_${"2".repeat(64)}`;

  await assertSucceeds(
    aliceDb.collection("registration_claims").doc(phoneClaimId).set({
      userId: ALICE_UID,
      claimType: "phone",
      schoolCode: "kuiken_2010",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("registration_claims").doc(emailClaimId).set({
      userId: ALICE_UID,
      claimType: "email",
      schoolCode: "kuiken_2010",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob cannot claim Alice's existing phone or email claim ID, nor delete it
  await assertFails(
    bobDb.collection("registration_claims").doc(phoneClaimId).set({
      userId: BOB_UID,
      claimType: "phone",
      schoolCode: "kuiken_2010",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("registration_claims").doc(emailClaimId).delete());

  // Bob can check existence via get, but cannot list all claims
  await assertSucceeds(bobDb.collection("registration_claims").doc(phoneClaimId).get());
  await assertFails(
    bobDb.collection("registration_claims").where("schoolCode", "==", "kuiken_2010").get()
  );

  // Verified school admin can list and delete non-admin claims
  await assertSucceeds(
    verifiedAdminDb.collection("registration_claims").where("schoolCode", "==", "kuiken_2010").get()
  );
  await assertSucceeds(verifiedAdminDb.collection("registration_claims").doc(phoneClaimId).delete());
  await assertSucceeds(verifiedAdminDb.collection("registration_claims").doc(emailClaimId).delete());
});

test("QMZH submissions: teacher submits verified plan, cannot self-approve, Zavuch reviews, cross-user isolated", async () => {
  const ADMIN_UID = "zavuch_uid_001";
  const ADMIN_EMAIL = "zhulaeva.arukhan@mangystauedu.kz";
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const zavuchDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const created = new Date(Date.now() - 4000);
  const basePayload = {
    userId: ALICE_UID,
    schoolCode: "kuiken_2010",
    ownerName: "Айгүл Серікова",
    teacherName: "Серікова Айгүл Нұрланқызы",
    dateIso: "2026-12-22",
    className: "7 «А»",
    subject: "Алгебра",
    topic: "Көпмүшелерді көбейту",
    learningObjective: "7.2.1.8 көпмүшені көпмүшеге көбейтуді орындау",
    lessonObjective: "Оқушылар көпмүшелерді көбейту ережесін қолданады",
    fileName: "qmzh_7a.docx",
    mimeType: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    fileExtension: "docx",
    aiVerified: true,
    reviewStatus: "pending",
    zavuchComment: "",
    createdAt: created,
    updatedAt: created,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("qmzh_submissions").doc("qmzh_1").set(basePayload));

  // Teacher cannot self-approve on create
  await assertFails(
    aliceDb.collection("qmzh_submissions").doc("qmzh_self_ok").set({
      ...basePayload,
      reviewStatus: "approved",
    })
  );

  // Unverified AI submission rejected
  await assertFails(
    aliceDb.collection("qmzh_submissions").doc("qmzh_unverified").set({
      ...basePayload,
      aiVerified: false,
    })
  );

  // Valid teacher create succeeds
  await assertSucceeds(aliceDb.collection("qmzh_submissions").doc("qmzh_1").set(basePayload));

  // Teacher's scoped query succeeds; unfiltered list fails
  await assertSucceeds(
    aliceDb
      .collection("qmzh_submissions")
      .where("schoolCode", "==", "kuiken_2010")
      .where("userId", "==", ALICE_UID)
      .get()
  );
  await assertFails(aliceDb.collection("qmzh_submissions").get());

  // Cross-user read/update/delete denied
  await assertFails(bobDb.collection("qmzh_submissions").doc("qmzh_1").get());
  await assertFails(
    bobDb
      .collection("qmzh_submissions")
      .where("schoolCode", "==", "kuiken_2010")
      .where("userId", "==", ALICE_UID)
      .get()
  );
  await assertFails(
    aliceDb.collection("qmzh_submissions").doc("qmzh_1").update({
      reviewStatus: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("qmzh_submissions").doc("qmzh_1").delete());

  // Verified Zavuch can list school submissions and update reviewStatus/comment
  await assertSucceeds(
    zavuchDb.collection("qmzh_submissions").where("schoolCode", "==", "kuiken_2010").get()
  );
  await assertSucceeds(
    zavuchDb.collection("qmzh_submissions").doc("qmzh_1").update({
      reviewStatus: "approved",
      zavuchComment: "ҚМЖ талаптарға сай.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Teacher cannot tamper with reviewStatus even when moving to Trash
  await assertFails(
    aliceDb.collection("qmzh_submissions").doc("qmzh_1").update({
      trashed: true,
      trashedAt: new Date(Date.now() - 1000),
      trashedBy: "teacher",
      reviewStatus: "needs_revision",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user (Bob) cannot trash Alice's submission
  await assertFails(
    bobDb.collection("qmzh_submissions").doc("qmzh_1").update({
      trashed: true,
      trashedAt: new Date(Date.now() - 1000),
      trashedBy: "teacher",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Teacher can move own submission to Trash (soft-delete) and restore it
  await assertSucceeds(
    aliceDb.collection("qmzh_submissions").doc("qmzh_1").update({
      trashed: true,
      trashedAt: new Date(Date.now() - 1000),
      trashedBy: "teacher",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("qmzh_submissions").doc("qmzh_1").update({
      trashed: false,
      trashedAt: null,
      trashedBy: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Zavuch can move submission to Trash and restore it
  await assertSucceeds(
    zavuchDb.collection("qmzh_submissions").doc("qmzh_1").update({
      trashed: true,
      trashedAt: new Date(Date.now() - 400),
      trashedBy: "zavuch",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    zavuchDb.collection("qmzh_submissions").doc("qmzh_1").update({
      trashed: false,
      trashedAt: null,
      trashedBy: "",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Permanent deletion (empty trash) is prohibited for everyone
  await assertFails(aliceDb.collection("qmzh_submissions").doc("qmzh_1").delete());
  await assertFails(zavuchDb.collection("qmzh_submissions").doc("qmzh_1").delete());
  await assertFails(bobDb.collection("qmzh_submissions").doc("qmzh_1").delete());
});
