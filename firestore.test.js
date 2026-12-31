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
const ADMIN_UID = "admin_owner";
const DEVICE_HASH = "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("adminConfig").doc("payout").get());
  await assertFails(unauth.collection("deviceLocks").doc(DEVICE_HASH).get());
});

test("Device lock binds one phone to one account and blocks hijack", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("deviceLocks").doc(DEVICE_HASH).set({
      deviceHash: DEVICE_HASH,
      ownerUid: ALICE_UID,
      createdAt: now,
    })
  );

  // Second account cannot overwrite or reassign device lock
  await assertFails(
    bobDb.collection("deviceLocks").doc(DEVICE_HASH).set({
      deviceHash: DEVICE_HASH,
      ownerUid: BOB_UID,
      createdAt: now,
    })
  );
});

test("User cannot watch same video twice to claim repeat rewards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchedVideos").doc("vid_gaana_1").set({
      userId: ALICE_UID,
      videoId: "vid_gaana_1",
      coinsEarned: 150,
      watchedAt: now,
    })
  );

  // Repeat claim on same videoId must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchedVideos").doc("vid_gaana_1").set({
      userId: ALICE_UID,
      videoId: "vid_gaana_1",
      coinsEarned: 150,
      watchedAt: now,
    })
  );

  // Update & delete denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchedVideos").doc("vid_gaana_1").update({
      coinsEarned: 200,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchedVideos").doc("vid_gaana_1").delete()
  );
});

test("Fake coin injection and unblocking are rejected by server rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Cannot seed huge balance on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      deviceHash: DEVICE_HASH,
      userCoins: 50000,
      videosWatchedCount: 0,
      adsWatchedCount: 0,
      blocked: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      deviceHash: DEVICE_HASH,
      userCoins: 0,
      videosWatchedCount: 0,
      adsWatchedCount: 0,
      blocked: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid bounded increment (+150)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userCoins: 150,
      videosWatchedCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Fake jump (+10000 coins) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userCoins: 10150,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Self-block marks terminal state
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      blocked: true,
      blockReason: "Fake coin attempt",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Blocked user cannot unblock or earn coins
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      blocked: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userCoins: 200,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("User withdrawal enforces 100 Coin = ₹1 (1000 Coin = ₹10) rate, PAN, matching name, no Aadhaar, and Owner approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const PAN_HASH = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

  // Reject inflated ₹100 for 1000 coins (since 100 Coin = ₹1)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("wd_bad").set({
      userId: ALICE_UID,
      coinsSpent: 1000,
      amountRupees: 100,
      upiId: "alice@upi",
      panHash: PAN_HASH,
      maskedPan: "AB*****34F",
      panHolderName: "Alice Kumar",
      bankAccountHolderName: "Alice Kumar",
      status: "PENDING_OWNER_APPROVAL",
      createdAt: now,
    })
  );

  // Reject mismatched PAN vs Bank/UPI names
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("wd_mismatch").set({
      userId: ALICE_UID,
      coinsSpent: 1000,
      amountRupees: 10,
      upiId: "alice@upi",
      panHash: PAN_HASH,
      maskedPan: "AB*****34F",
      panHolderName: "Alice Kumar",
      bankAccountHolderName: "Ramesh Verma",
      status: "PENDING_OWNER_APPROVAL",
      createdAt: now,
    })
  );

  // Reject any Aadhaar field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("wd_aadhaar").set({
      userId: ALICE_UID,
      coinsSpent: 1000,
      amountRupees: 10,
      upiId: "alice@upi",
      panHash: PAN_HASH,
      maskedPan: "AB*****34F",
      panHolderName: "Alice Kumar",
      bankAccountHolderName: "Alice Kumar",
      aadhaarNumber: "123456789012",
      status: "PENDING_OWNER_APPROVAL",
      createdAt: now,
    })
  );

  // Claim PAN in global panRegistry for Alice (1 PAN = 1 ID)
  await assertSucceeds(
    aliceDb.collection("panRegistry").doc(PAN_HASH).set({
      panHash: PAN_HASH,
      ownerUid: ALICE_UID,
      maskedPan: "AB*****34F",
      createdAt: now,
    })
  );

  // Second user Bob CANNOT claim the same PAN
  await assertFails(
    bobDb.collection("panRegistry").doc(PAN_HASH).set({
      panHash: PAN_HASH,
      ownerUid: BOB_UID,
      maskedPan: "AB*****34F",
      createdAt: now,
    })
  );

  // Valid ₹10 for 1000 coins with matching name & PAN (must start as PENDING_OWNER_APPROVAL)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("wd_ok").set({
      userId: ALICE_UID,
      coinsSpent: 1000,
      amountRupees: 10,
      upiId: "alice@upi",
      panHash: PAN_HASH,
      maskedPan: "AB*****34F",
      panHolderName: "Alice Kumar",
      bankAccountHolderName: "alice kumar",
      status: "PENDING_OWNER_APPROVAL",
      createdAt: now,
    })
  );

  // User creates request in owner approval queue
  await assertSucceeds(
    aliceDb.collection("withdrawalRequests").doc("wd_ok").set({
      userId: ALICE_UID,
      coinsSpent: 1000,
      amountRupees: 10,
      upiId: "alice@upi",
      panHash: PAN_HASH,
      maskedPan: "AB*****34F",
      panHolderName: "Alice Kumar",
      bankAccountHolderName: "alice kumar",
      status: "PENDING_OWNER_APPROVAL",
      createdAt: now,
    })
  );

  // User CANNOT self-approve their own request
  await assertFails(
    aliceDb.collection("withdrawalRequests").doc("wd_ok").update({
      status: "APPROVED",
      reviewedAt: now,
    })
  );

  // Verified Owner (+918791502271) CAN approve (YES)
  const ownerPhoneDb = testEnv.authenticatedContext(ADMIN_UID, {
    phone_number: "+918791502271",
    firebase: { sign_in_provider: "phone" },
  }).firestore();
  await assertSucceeds(
    ownerPhoneDb.collection("withdrawalRequests").doc("wd_ok").update({
      status: "APPROVED",
      reviewedAt: now,
    })
  );

  // UPI-only withdrawal (no PAN or holder names) succeeds for user & owner approval
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("wd_upi_only").set({
      userId: ALICE_UID,
      coinsSpent: 1000,
      amountRupees: 10,
      upiId: "alice@upi",
      status: "PENDING_OWNER_APPROVAL",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("withdrawalRequests").doc("wd_upi_only").set({
      userId: ALICE_UID,
      coinsSpent: 1000,
      amountRupees: 10,
      upiId: "alice@upi",
      status: "PENDING_OWNER_APPROVAL",
      createdAt: now,
    })
  );
  // Rate and Aadhaar guards still apply to UPI-only withdrawals
  await assertFails(
    aliceDb.collection("withdrawalRequests").doc("wd_upi_bad_rate").set({
      userId: ALICE_UID,
      coinsSpent: 1000,
      amountRupees: 50,
      upiId: "alice@upi",
      status: "PENDING_OWNER_APPROVAL",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("withdrawalRequests").doc("wd_upi_aadhaar").set({
      userId: ALICE_UID,
      coinsSpent: 1000,
      amountRupees: 10,
      upiId: "alice@upi",
      aadhaarNumber: "123456789012",
      status: "PENDING_OWNER_APPROVAL",
      createdAt: now,
    })
  );
  // Non-owner cannot self-approve UPI-only withdrawal; verified owner can approve
  await assertFails(
    aliceDb.collection("withdrawalRequests").doc("wd_upi_only").update({
      status: "APPROVED",
      reviewedAt: now,
    })
  );
  await assertSucceeds(
    ownerPhoneDb.collection("withdrawalRequests").doc("wd_upi_only").update({
      status: "APPROVED",
      reviewedAt: now,
    })
  );
});

test("Admin config & withdrawals strictly restricted to verified owner email; no minimum limit", async () => {
  const spoofAdminDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Unverified spoof denied
  await assertFails(spoofAdminDb.collection("adminConfig").doc("payout").get());

  // Real verified admin saves payout settings & 70/30 revenue totals & withdraws ₹100 or ₹10000 with no minimum limit
  await assertSucceeds(
    realAdminDb.collection("adminConfig").doc("payout").set({
      ownerName: "Malik",
      bankAccountNumber: "1234567890",
      ifscCode: "SBIN0001234",
      upiOrPhonePe: "8791502271@axl",
      todayAppOpens: 10,
      todayAdsWatched: 25,
      todayEarningRupees: 700,
      totalEarningRupees: 7000,
      availableBalanceRupees: 7000,
      companyAdGrossRupees: 1000,
      companyAdMalik70Rupees: 700,
      companyAdCustomer30Rupees: 300,
      videoGrossRupees: 9000,
      videoMalik70Rupees: 6300,
      videoCustomer30Rupees: 2700,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    realAdminDb.collection("adminWithdrawals").doc("adm_wd_1").set({
      ownerUid: ADMIN_UID,
      amountRupees: 100,
      destination: "PhonePe • 8791502271",
      status: "PENDING_24H",
      createdAt: now,
    })
  );

  await assertSucceeds(
    realAdminDb.collection("adminWithdrawals").doc("adm_wd_2").set({
      ownerUid: ADMIN_UID,
      amountRupees: 10000,
      destination: "PhonePe • 8791502271",
      status: "PENDING_24H",
      createdAt: now,
    })
  );
});

test("Referral bonus ledger allows one-time 50-coin claim and blocks duplicates or inflation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid 50-coin referral claim
  await assertSucceeds(
    aliceDb.collection("referrals").doc("VDPK1234_device1").set({
      referredUid: ALICE_UID,
      referrerCode: "VDPK1234",
      rewardCoins: 50,
      createdAt: now,
    })
  );

  // Duplicate claim denied
  await assertFails(
    aliceDb.collection("referrals").doc("VDPK1234_device1").set({
      referredUid: ALICE_UID,
      referrerCode: "VDPK1234",
      rewardCoins: 50,
      createdAt: now,
    })
  );

  // Inflated coin reward denied
  await assertFails(
    aliceDb.collection("referrals").doc("VDPK1234_device2").set({
      referredUid: ALICE_UID,
      referrerCode: "VDPK1234",
      rewardCoins: 500,
      createdAt: now,
    })
  );
});

test("Real videos & company ads are publicly readable and strictly Malik-only writable", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Regular user CANNOT add a video or company ad
  await assertFails(
    aliceDb.collection("realVideos").doc("vid_1").set({
      title: "Fake Upload",
      artistOrHero: "Alice",
      category: "COMEDY",
      videoUrl: "https://youtube.com/watch?v=123",
      viewCount: 0,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("companyAds").doc("ad_1").set({
      companyName: "Spoof Co",
      tagline: "Free",
      contactOrUrl: "9999999999",
      planLabel: "1 Din ka Ad - ₹499",
      durationSec: 30,
      rewardCoinsPerView: 10,
      active: true,
      createdAt: now,
    })
  );

  // Verified Malik CAN publish both
  await assertSucceeds(
    realAdminDb.collection("realVideos").doc("vid_1").set({
      title: "Asli Gaana Live",
      artistOrHero: "Local Singer",
      category: "GAANE",
      videoUrl: "https://youtube.com/watch?v=real1",
      viewCount: 0,
      createdAt: now,
    })
  );
  await assertSucceeds(
    realAdminDb.collection("companyAds").doc("ad_1").set({
      companyName: "Bharat Tea",
      tagline: "Taaza Chai Har Subah",
      contactOrUrl: "8791502271",
      planLabel: "1 Din ka Ad - ₹499",
      durationSec: 30,
      rewardCoinsPerView: 10,
      active: true,
      createdAt: now,
    })
  );

  // Unauthenticated visitor CAN read both real catalogs
  await assertSucceeds(unauthDb.collection("realVideos").doc("vid_1").get());
  await assertSucceeds(unauthDb.collection("companyAds").doc("ad_1").get());

  // Signed-in user can increment viewCount by exactly +1, not +100
  await assertSucceeds(aliceDb.collection("realVideos").doc("vid_1").update({ viewCount: 1 }));
  await assertFails(aliceDb.collection("realVideos").doc("vid_1").update({ viewCount: 101 }));

  // Non-admin CANNOT delete video or ad
  await assertFails(aliceDb.collection("realVideos").doc("vid_1").delete());
  await assertFails(aliceDb.collection("companyAds").doc("ad_1").delete());

  // Public stats live counter
  await assertSucceeds(
    realAdminDb.collection("publicStats").doc("live").set({
      totalVideoViews: 0,
      totalAdViews: 0,
      updatedAt: now,
    })
  );
  await assertSucceeds(unauthDb.collection("publicStats").doc("live").get());
  await assertSucceeds(
    aliceDb.collection("publicStats").doc("live").update({
      totalVideoViews: 1,
      totalAdViews: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("publicStats").doc("live").update({
      totalVideoViews: 999,
      totalAdViews: 0,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("YouTube-style video likes (+1/-1 bounded) and comments follow zero-trust rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    realAdminDb.collection("realVideos").doc("yt_vid_1").set({
      title: "Mast Comedy Video",
      artistOrHero: "Raju",
      category: "COMEDY",
      videoUrl: "https://youtube.com/watch?v=comedy1",
      viewCount: 0,
      createdAt: now,
    })
  );

  // Like +1 allowed, +50 blocked
  await assertSucceeds(aliceDb.collection("realVideos").doc("yt_vid_1").update({ likeCount: 1 }));
  await assertFails(aliceDb.collection("realVideos").doc("yt_vid_1").update({ likeCount: 51 }));

  // Comment create by signed-in user allowed, unauth blocked
  await assertFails(
    unauthDb.collection("realVideos").doc("yt_vid_1").collection("comments").doc("c_unauth").set({
      authorUid: "anon",
      authorName: "Guest",
      text: "Hello",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("realVideos").doc("yt_vid_1").collection("comments").doc("c_1").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      text: "Bahut badhiya video!",
      createdAt: now,
    })
  );

  // Public can read comment
  await assertSucceeds(unauthDb.collection("realVideos").doc("yt_vid_1").collection("comments").doc("c_1").get());

  // Bob cannot delete Alice's comment; Malik can delete or Alice can delete her own
  await assertFails(bobDb.collection("realVideos").doc("yt_vid_1").collection("comments").doc("c_1").delete());
  await assertSucceeds(aliceDb.collection("realVideos").doc("yt_vid_1").collection("comments").doc("c_1").delete());
});

test("Pending video & ad submissions require Malik YES approval", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Unauth cannot submit video
  await assertFails(
    unauthDb.collection("videoSubmissions").doc("vs_unauth").set({
      submitterUid: "anon",
      title: "Anon Video",
      submitterName: "Guest",
      submitterPhone: "9999999999",
      category: "COMEDY",
      videoUrl: "",
      status: "PENDING",
      createdAt: now,
    })
  );

  // Alice submits PENDING video & PENDING ad
  await assertSucceeds(
    aliceDb.collection("videoSubmissions").doc("vs_1").set({
      submitterUid: ALICE_UID,
      title: "Naya Comedy Clip",
      submitterName: "Alice",
      submitterPhone: "9876543210",
      category: "COMEDY",
      videoUrl: "https://youtube.com/watch?v=clip1",
      status: "PENDING",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("adSubmissions").doc("as_1").set({
      submitterUid: ALICE_UID,
      companyName: "Desi Chai",
      contactNumber: "9876543210",
      planLabel: "7 Din - ₹1999",
      tagline: "Taaza Chai",
      status: "PENDING",
      createdAt: now,
    })
  );

  // Alice cannot self-approve her own video or ad
  await assertFails(aliceDb.collection("videoSubmissions").doc("vs_1").update({ status: "APPROVED" }));
  await assertFails(aliceDb.collection("adSubmissions").doc("as_1").update({ status: "APPROVED" }));

  // Bob cannot read Alice's pending submissions
  await assertFails(bobDb.collection("videoSubmissions").doc("vs_1").get());
  await assertFails(bobDb.collection("adSubmissions").doc("as_1").get());

  // Verified Malik CAN approve/reject
  await assertSucceeds(realAdminDb.collection("videoSubmissions").doc("vs_1").update({ status: "APPROVED" }));
  await assertSucceeds(realAdminDb.collection("adSubmissions").doc("as_1").update({ status: "APPROVED" }));
});

test("Dual account on same phone triggers irreversible fraudBlocked lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("deviceLocks").doc(DEVICE_HASH).set({
      deviceHash: DEVICE_HASH,
      ownerUid: ALICE_UID,
      createdAt: now,
    })
  );

  // Second account cannot hijack ownerUid, but CAN flag dual-account fraud irreversibly
  await assertSucceeds(
    bobDb.collection("deviceLocks").doc(DEVICE_HASH).update({
      fraudBlocked: true,
      secondUid: BOB_UID,
      blockedAt: now,
    })
  );

  // Neither Alice nor Bob can ever clear fraudBlocked back to false or delete the lock
  await assertFails(
    aliceDb.collection("deviceLocks").doc(DEVICE_HASH).update({
      fraudBlocked: false,
      secondUid: "",
      blockedAt: now,
    })
  );
  await assertFails(aliceDb.collection("deviceLocks").doc(DEVICE_HASH).delete());
});

test("Used UTRs prevent duplicate UTR ad submissions and Malik can block fake UTR", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("usedUtrs").doc("431982765432").set({
      utrNumber: "431982765432",
      submitterUid: ALICE_UID,
      companyName: "Desi Chai",
      createdAt: now,
    })
  );

  // Duplicate UTR rejected
  await assertFails(
    bobDb.collection("usedUtrs").doc("431982765432").set({
      utrNumber: "431982765432",
      submitterUid: BOB_UID,
      companyName: "Fake Shop",
      createdAt: now,
    })
  );

  // Ad submission with UTR + mediaSummary can be rejected or blocked by Malik, and submitter can read status
  await assertSucceeds(
    aliceDb.collection("adSubmissions").doc("as_utr_1").set({
      submitterUid: ALICE_UID,
      companyName: "Desi Chai",
      contactNumber: "9876543210",
      planLabel: "7 Din - ₹1999",
      tagline: "Taaza Chai",
      utrNumber: "431982765432",
      mediaSummary: "Ad Photo Chuna Gaya",
      status: "PENDING",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("adSubmissions").doc("as_utr_1").get());
  await assertFails(bobDb.collection("adSubmissions").doc("as_utr_1").get());

  // Malik can reject ("Paisa nahi aaya, Ad mat chalao") and Alice can read REJECTED status
  await assertSucceeds(
    realAdminDb.collection("adSubmissions").doc("as_utr_1").update({
      status: "REJECTED",
    })
  );
  await assertSucceeds(aliceDb.collection("adSubmissions").doc("as_utr_1").get());

  // Malik can also block fake UTR
  await assertSucceeds(
    realAdminDb.collection("adSubmissions").doc("as_utr_1").update({
      status: "BLOCKED_FAKE_UTR",
    })
  );
});

test("Phone OTP user (no email claim) can bind device, create profile, earn coins, and stays blocked from admin collections", async () => {
  const PHONE_UID = "phone_user_919999999999";
  const PHONE_DEVICE = "f1e2d3c4b5a6f1e2d3c4b5a6f1e2d3c4";
  const phoneDb = testEnv.authenticatedContext(PHONE_UID, {
    phone_number: "+919999999999",
    firebase: { sign_in_provider: "phone" },
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    phoneDb.collection("deviceLocks").doc(PHONE_DEVICE).set({
      deviceHash: PHONE_DEVICE,
      ownerUid: PHONE_UID,
      createdAt: now,
    })
  );

  await assertSucceeds(
    phoneDb.collection("users").doc(PHONE_UID).set({
      userId: PHONE_UID,
      deviceHash: PHONE_DEVICE,
      userCoins: 0,
      videosWatchedCount: 0,
      adsWatchedCount: 0,
      blocked: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    phoneDb.collection("users").doc(PHONE_UID).update({
      userCoins: 30,
      videosWatchedCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Phone user still strictly denied admin collections
  await assertFails(phoneDb.collection("adminConfig").doc("payout").get());
  await assertFails(phoneDb.collection("adminWithdrawals").get());
});

test("Global app_settings/config allows public get and admin-only toggle of app_enabled", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Admin can initialize and turn off app_enabled
  await assertSucceeds(
    realAdminDb.collection("app_settings").doc("config").set({
      app_enabled: false,
      updatedAt: now,
    })
  );

  // Public (even unauthenticated) can read app_settings/config so launch kill-switch works immediately
  await assertSucceeds(unauthDb.collection("app_settings").doc("config").get());
  await assertSucceeds(aliceDb.collection("app_settings").doc("config").get());

  // Listing app_settings or writing non-config docs or toggling as non-admin must fail
  await assertFails(aliceDb.collection("app_settings").get());
  await assertFails(
    aliceDb.collection("app_settings").doc("config").set({
      app_enabled: true,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("app_settings").doc("config").delete());

  // Admin can re-enable the app and set min_version_code
  await assertSucceeds(
    realAdminDb.collection("app_settings").doc("config").set({
      app_enabled: true,
      min_version_code: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Regular user still cannot bump min_version_code; invalid version code is rejected
  await assertFails(
    aliceDb.collection("app_settings").doc("config").set({
      app_enabled: true,
      min_version_code: 2,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    realAdminDb.collection("app_settings").doc("config").set({
      app_enabled: true,
      min_version_code: 0,
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("phoneLocks enforces 1 mobile number = 1 immutable ID", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const PHONE_HASH = "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210";

  await assertSucceeds(
    aliceDb.collection("phoneLocks").doc(PHONE_HASH).set({
      phoneHash: PHONE_HASH,
      ownerUid: ALICE_UID,
      createdAt: now,
    })
  );

  // Second user cannot overwrite or delete the phone lock
  await assertFails(
    bobDb.collection("phoneLocks").doc(PHONE_HASH).set({
      phoneHash: PHONE_HASH,
      ownerUid: BOB_UID,
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("phoneLocks").doc(PHONE_HASH).delete());
});

test("ownerCoinEvents allows signed-in user to create unsettled event and strictly Owner to read/settle once", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Unauthenticated cannot create
  await assertFails(
    unauthDb.collection("ownerCoinEvents").doc("evt_unauth").set({
      sourceUid: ALICE_UID,
      ownerCoins: 14,
      userCoins: 6,
      sourceType: "AD",
      settled: false,
      createdAt: now,
    })
  );

  // Signed-in user can create unsettled event for their own UID
  await assertSucceeds(
    aliceDb.collection("ownerCoinEvents").doc("evt_1").set({
      sourceUid: ALICE_UID,
      ownerCoins: 14,
      userCoins: 6,
      sourceType: "AD",
      settled: false,
      createdAt: now,
    })
  );

  // Non-admin cannot forge settled=true or spoof another user's UID or inflated coins
  await assertFails(
    aliceDb.collection("ownerCoinEvents").doc("evt_spoof_settled").set({
      sourceUid: ALICE_UID,
      ownerCoins: 14,
      userCoins: 6,
      sourceType: "AD",
      settled: true,
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("ownerCoinEvents").doc("evt_spoof_uid").set({
      sourceUid: ALICE_UID,
      ownerCoins: 14,
      userCoins: 6,
      sourceType: "AD",
      settled: false,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("ownerCoinEvents").doc("evt_inflated").set({
      sourceUid: ALICE_UID,
      ownerCoins: 500,
      userCoins: 6,
      sourceType: "AD",
      settled: false,
      createdAt: now,
    })
  );

  // Regular users cannot read, list, update, or delete ownerCoinEvents
  await assertFails(aliceDb.collection("ownerCoinEvents").doc("evt_1").get());
  await assertFails(aliceDb.collection("ownerCoinEvents").where("settled", "==", false).get());
  await assertFails(
    aliceDb.collection("ownerCoinEvents").doc("evt_1").update({
      settled: true,
      settledAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("ownerCoinEvents").doc("evt_1").delete());

  // Verified Owner can list unsettled events and atomically settle once
  await assertSucceeds(realAdminDb.collection("ownerCoinEvents").where("settled", "==", false).get());
  await assertSucceeds(
    realAdminDb.collection("ownerCoinEvents").doc("evt_1").update({
      settled: true,
      settledAt: new Date(Date.now() - 500),
    })
  );

  // Second settle or mutation by Owner is denied (prevents double counting)
  await assertFails(
    realAdminDb.collection("ownerCoinEvents").doc("evt_1").update({
      settled: true,
      settledAt: new Date(Date.now() - 200),
    })
  );
});

test("5-step ad approval flow blocks upfront bypass and enforces Owner review before payment unlock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Step 1: Alice submits ad request with NO upfront payment/UTR
  await assertSucceeds(
    aliceDb.collection("adSubmissions").doc("as_step_1").set({
      submitterUid: ALICE_UID,
      submitterName: "Alice Kumar",
      companyName: "Alice Sweets",
      contactNumber: "9876543210",
      adType: "Diwali Sweet Box Video",
      messageText: "Hamara brand ad chalana hai",
      planLabel: "Review Pending",
      tagline: "Diwali Sweet Box Video",
      mediaSummary: "Video Chuna Gaya",
      status: "PENDING_REVIEW",
      createdAt: now,
    })
  );

  // Alice CANNOT skip content review or self-approve
  await assertFails(
    aliceDb.collection("adSubmissions").doc("as_step_1").update({
      status: "AWAITING_PAYMENT",
    })
  );
  await assertFails(
    aliceDb.collection("adSubmissions").doc("as_step_1").update({
      status: "PAYMENT_SUBMITTED",
      planLabel: "1 Din - ₹499",
      utrNumber: "431982765439",
      paymentSubmittedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("adSubmissions").doc("as_step_1").update({
      status: "APPROVED",
    })
  );

  // Step 3: Owner approves content -> unlocks payment (AWAITING_PAYMENT)
  await assertSucceeds(
    realAdminDb.collection("adSubmissions").doc("as_step_1").update({
      status: "AWAITING_PAYMENT",
      reviewedAt: now,
    })
  );

  // Bob CANNOT submit payment for Alice's approved request
  await assertFails(
    bobDb.collection("adSubmissions").doc("as_step_1").update({
      status: "PAYMENT_SUBMITTED",
      planLabel: "1 Din - ₹499",
      utrNumber: "431982765439",
      paymentSubmittedAt: now,
    })
  );

  // Step 5: Alice submits plan + valid UTR after Owner approval
  await assertSucceeds(
    aliceDb.collection("adSubmissions").doc("as_step_1").update({
      status: "PAYMENT_SUBMITTED",
      planLabel: "7 Din - ₹1999",
      utrNumber: "431982765439",
      paymentSubmittedAt: now,
    })
  );

  // Alice CANNOT self-approve after payment submit
  await assertFails(
    aliceDb.collection("adSubmissions").doc("as_step_1").update({
      status: "APPROVED",
    })
  );

  // Owner final-approves after verifying payment & UTR
  await assertSucceeds(
    realAdminDb.collection("adSubmissions").doc("as_step_1").update({
      status: "APPROVED",
      reviewedAt: new Date(Date.now() - 500),
    })
  );
});

test("companyAds supports placement, mediaUrl, durationDays (1/7/30), and expiresAtEpochMs strictly for Owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);
  const expiresAt = Date.now() + 7 * 86400000;

  await assertSucceeds(
    realAdminDb.collection("companyAds").doc("ad_live_7d").set({
      companyName: "Alice Sweets",
      tagline: "Taaza Mithai Offer",
      contactOrUrl: "9876543210",
      planLabel: "7 Din - ₹1999",
      durationSec: 30,
      rewardCoinsPerView: 20,
      active: true,
      mediaUrl: "https://example.com/ad.mp4",
      placement: "HOME_SHORTS",
      durationDays: 7,
      expiresAtEpochMs: expiresAt,
      createdAt: now,
    })
  );

  // Invalid placement or invalid durationDays rejected even for admin
  await assertFails(
    realAdminDb.collection("companyAds").doc("ad_bad_placement").set({
      companyName: "Alice Sweets",
      tagline: "Bad Placement",
      contactOrUrl: "9876543210",
      planLabel: "7 Din - ₹1999",
      durationSec: 30,
      rewardCoinsPerView: 20,
      active: true,
      placement: "UNKNOWN_SLOT",
      durationDays: 7,
      expiresAtEpochMs: expiresAt,
      createdAt: now,
    })
  );
  await assertFails(
    realAdminDb.collection("companyAds").doc("ad_bad_days").set({
      companyName: "Alice Sweets",
      tagline: "Bad Days",
      contactOrUrl: "9876543210",
      planLabel: "15 Din",
      durationSec: 30,
      rewardCoinsPerView: 20,
      active: true,
      placement: "ALL",
      durationDays: 15,
      expiresAtEpochMs: expiresAt,
      createdAt: now,
    })
  );

  // Ordinary users cannot create, toggle, or delete companyAds
  await assertFails(
    aliceDb.collection("companyAds").doc("ad_user_hack").set({
      companyName: "Fake Co",
      tagline: "Hack",
      contactOrUrl: "9999999999",
      planLabel: "1 Din - ₹499",
      durationSec: 30,
      rewardCoinsPerView: 20,
      active: true,
      placement: "ALL",
      durationDays: 1,
      expiresAtEpochMs: expiresAt,
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("companyAds").doc("ad_live_7d").update({ active: false }));
  await assertFails(aliceDb.collection("companyAds").doc("ad_live_7d").delete());
});

test("userPresence allows signed-in users to update only own presence and read live list", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const nowMs = Date.now() - 1000;

  // Unauthenticated denied
  await assertFails(unauthDb.collection("userPresence").get());
  await assertFails(unauthDb.collection("userPresence").doc(ALICE_UID).set({
    userId: ALICE_UID,
    online: true,
    lastSeenMs: nowMs,
    updatedAt: now,
  }));

  // Owner writes own presence
  await assertSucceeds(aliceDb.collection("userPresence").doc(ALICE_UID).set({
    userId: ALICE_UID,
    online: true,
    lastSeenMs: nowMs,
    updatedAt: now,
  }));

  // Owner updates own presence to offline
  await assertSucceeds(aliceDb.collection("userPresence").doc(ALICE_UID).set({
    userId: ALICE_UID,
    online: false,
    lastSeenMs: nowMs,
    updatedAt: now,
  }));

  // Cross-user spoof, extra PII key, and delete denied
  await assertFails(bobDb.collection("userPresence").doc(ALICE_UID).set({
    userId: ALICE_UID,
    online: false,
    lastSeenMs: nowMs,
    updatedAt: now,
  }));
  await assertFails(aliceDb.collection("userPresence").doc(ALICE_UID).set({
    userId: ALICE_UID,
    online: true,
    lastSeenMs: nowMs,
    email: "alice@example.com",
    updatedAt: now,
  }));
  await assertFails(aliceDb.collection("userPresence").doc(ALICE_UID).delete());

  // Future timestamp denied
  await assertFails(aliceDb.collection("userPresence").doc(ALICE_UID).set({
    userId: ALICE_UID,
    online: true,
    lastSeenMs: nowMs,
    updatedAt: new Date(Date.now() + 60000),
  }));

  // Signed-in user can list presence docs for live Online User / Total User counts
  await assertSucceeds(bobDb.collection("userPresence").get());
});

test("userStats/live is readable by signed-in users and writable strictly by verified Owner", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "naushadtwo@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Unauthenticated denied
  await assertFails(unauthDb.collection("userStats").doc("live").get());

  // Ordinary user cannot write or list
  await assertFails(aliceDb.collection("userStats").doc("live").set({
    totalUsers: 999,
    updatedAt: now,
  }));
  await assertFails(aliceDb.collection("userStats").get());

  // Admin writes real count
  await assertSucceeds(realAdminDb.collection("userStats").doc("live").set({
    totalUsers: 12,
    updatedAt: now,
  }));

  // Negative count rejected
  await assertFails(realAdminDb.collection("userStats").doc("live").set({
    totalUsers: -1,
    updatedAt: now,
  }));

  // Signed-in user can read live count
  await assertSucceeds(aliceDb.collection("userStats").doc("live").get());
});
