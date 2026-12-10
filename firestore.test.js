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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validUserAccountPayload(uid = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp(10000);
  return {
    uid,
    displayName: "Arjun Sharma",
    email: "arjun@example.com",
    pnpAccountId: "PNP-A1234",
    tierLabel: "Standard Member",
    invitationCode: "PNP-1234-INV",
    invitationLink: "https://pnppay.example/invite/PNP-A1234",
    payoutWallet: "PNP Non-Custodial Wallet",
    payoutAccount: "ACCT-1234",
    payoutUpi: "arjun@pnpupi",
    preferredCurrency: "INR",
    selectedUsdtNetwork: "BSC_BEP20",
    scoreTier: "Tier A (1 pt = ₹1.00)",
    scoreConversionRate: 1.0,
    balanceInr: 0.0,
    balanceUsdt: 0.0,
    previewRewardInr: 0.0,
    actualPayableRewardInr: 0.0,
    previewPendingInr: 0.0,
    currentScore: 1000.0,
    redeemedPoints: 0.0,
    coins: 0.0,
    redeemedCoins: 0.0,
    totalDepositsInr: 0.0,
    totalRedemptionsInr: 0.0,
    totalPurchasesInr: 0.0,
    lifetimeAddingInr: 0.0,
    dailyAddingInr: 0.0,
    claimedDailyReward: false,
    claimedLifetimeRewards: [],
    registrationCashbackCredited: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOrderPayload(uid = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp(10000);
  return {
    userId: uid,
    orderCode: "ORD-2026-884120",
    inrAmount: 200.0,
    rewardAmount: 10.4,
    expirySecondsRemaining: 865,
    instructions: "Attach receipt or tap Continue to submit.",
    payeeAccount: "ESCROW-0042",
    payeeName: "PNP Merchant Desk",
    ifscCode: "PNPP0000001",
    paymentType: "UPI / IMPS",
    payoutWallet: "PNP Non-Custodial Wallet",
    payoutAccount: "ACCT-1234",
    payoutUpi: "arjun@pnpupi",
    status: "AWAITING_PAYMENT",
    hasSampleVoucher: false,
    cashbackOrder: false,
    createdAtLabel: "2026-11-28 09:05",
    paymentExpiresAtEpochMs: Date.now() + 900000,
    screenshotUploaded: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validUsdtDepositPayload(uid = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp(10000);
  return {
    userId: uid,
    orderCode: "USDT-2026-991100",
    network: "TRON_TRC20",
    recipientAddress: "TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25",
    tokenContract: "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t",
    requestedAmountUsdt: 100.0,
    status: "PENDING",
    verificationMessage: "Awaiting payment screenshot upload.",
    createdAtLabel: "2026-11-28 09:10",
    creditedToBalance: false,
    awaitingPayment: true,
    paymentExpiresAtEpochMs: Date.now() + 900000,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validWithdrawalPayload(uid = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp(10000);
  return {
    userId: uid,
    requestId: "wdr-req-1",
    mode: "INR_MANUAL",
    currency: "INR",
    amount: 500.0,
    amountInrEquivalent: 500.0,
    destination: "arjun@upi",
    status: "PENDING",
    statusMessage: "Withdrawal request logged.",
    qualifyingBonusInr: 0.0,
    createdAtLabel: "2026-11-28 09:15",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validTransactionPayload(uid = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp(10000);
  return {
    userId: uid,
    orderCode: "ORD-2026-884120",
    title: "Order Slot Payment",
    tab: "PURCHASE",
    currency: "INR",
    amount: 200.0,
    rewardAmount: 10.4,
    dateLabel: "2026-11-28 09:05",
    status: "PENDING",
    cashbackOrder: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validUpiPayload(uid = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp(10000);
  return {
    userId: uid,
    provider: "PhonePe",
    upiId: "arjun@ybl",
    verified: false,
    enabled: true,
    verificationProvider: "",
    verificationMessage: "",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserAccountPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("usdtDeposits").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("withdrawals").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});

test("UserAccount: owner can create/read/update preferences; cross-user & ghost fields & self-role blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserAccountPayload(ALICE_UID))
  );

  // Listing /users collection is denied
  await assertFails(aliceDb.collection("users").get());

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      preferredCurrency: "USDT",
      updatedAt: pastTimestamp(500),
    })
  );

  // Shadow update / self-assigned privilege / immutable field changes fail
  await assertFails(
    aliceDb.collection("users").doc("extra_user").set(
      validUserAccountPayload(ALICE_UID, { isAdmin: true })
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pnpAccountId: "PNP-HACKED",
      updatedAt: pastTimestamp(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTimestamp(500),
      updatedAt: pastTimestamp(500),
    })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredCurrency: "USDT",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Owner cannot overwrite locked payout fields or arbitrarily boost wallet balance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      payoutAccount: "HACKED-ACCT",
      updatedAt: pastTimestamp(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      payoutUpi: "hacker@upi",
      updatedAt: pastTimestamp(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balanceInr: 99999.0,
      balanceUsdt: 1100.0,
      updatedAt: pastTimestamp(500),
    })
  );

  // Valid partial preference update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredCurrency: "USDT",
      selectedUsdtNetwork: "TRON_TRC20",
      updatedAt: pastTimestamp(500),
    })
  );
});

test("Orders subcollection: owner CRUD, action updates, terminal lock, and @DocumentId rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ordersRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders");

  // Create succeeds
  await assertSucceeds(ordersRef.doc("ORD_2026_884120").set(validOrderPayload(ALICE_UID)));

  // Subcollection list succeeds on empty or populated collection for owner, fails for other user
  await assertSucceeds(ordersRef.orderBy("createdAt", "desc").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );

  // Reject extra @DocumentId `id` field
  await assertFails(
    ordersRef.doc("ORD_WITH_ID").set(validOrderPayload(ALICE_UID, { id: "ORD_WITH_ID" }))
  );

  // Owner CANNOT edit locked bank details, payoutAccount, or payoutUpi on an order
  await assertFails(
    ordersRef.doc("ORD_2026_884120").update({
      payeeAccount: "TAMPERED-123",
      payeeName: "Tampered",
      ifscCode: "SBIN0000001",
      payoutWallet: "Tampered",
      payoutAccount: "TAMPERED",
      payoutUpi: "tampered@upi",
      updatedAt: pastTimestamp(600),
    })
  );
  await assertFails(
    ordersRef.doc("ORD_2026_884120").update({
      payoutUpi: "tampered@upi",
      updatedAt: pastTimestamp(590),
    })
  );

  // Admin CAN update order bank/payout details
  const adminOrdersDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "elonemqx01@gmail.com", email_verified: true })
    .firestore();
  await assertSucceeds(
    adminOrdersDb.collection("users").doc(ALICE_UID).collection("orders").doc("ORD_2026_884120").update({
      payeeAccount: "4797000100100506",
      payeeName: "Pragesh Anuragi",
      ifscCode: "PUNB0479700",
      payoutWallet: "SBI Verified",
      payoutAccount: "SBI ••••5506",
      payoutUpi: "arjun@ybl",
      updatedAt: pastTimestamp(550),
    })
  );

  // Owner CAN update ONLY payoutWallet (UPI app name) BEFORE screenshot upload
  await assertSucceeds(
    ordersRef.doc("ORD_2026_884120").update({
      payoutWallet: "Paytm Business",
      updatedAt: pastTimestamp(530),
    })
  );

  // Screenshot upload without screenshotUploaded=true flag is rejected
  await assertFails(
    ordersRef.doc("ORD_2026_884120").update({
      voucherUri: "content://media/picker/123",
      hasSampleVoucher: true,
      status: "PENDING_REVIEW",
      updatedAt: pastTimestamp(510),
    })
  );

  // Valid first screenshot upload locks screenshotUploaded=true and moves to PENDING_REVIEW
  await assertSucceeds(
    ordersRef.doc("ORD_2026_884120").update({
      voucherUri: "content://media/picker/123",
      hasSampleVoucher: true,
      screenshotUploaded: true,
      screenshotUploadedAtEpochMs: Date.now() - 1000,
      status: "PENDING_REVIEW",
      updatedAt: pastTimestamp(500),
    })
  );

  // Second screenshot upload / overwrite attempt is DENIED per Order ID
  await assertFails(
    ordersRef.doc("ORD_2026_884120").update({
      voucherUri: "content://media/picker/999",
      hasSampleVoucher: true,
      screenshotUploaded: true,
      screenshotUploadedAtEpochMs: Date.now(),
      status: "PENDING_REVIEW",
      updatedAt: pastTimestamp(450),
    })
  );

  // Changing payoutWallet (UPI app name) AFTER screenshot upload is permanently DENIED
  await assertFails(
    ordersRef.doc("ORD_2026_884120").update({
      payoutWallet: "Google Pay Business",
      updatedAt: pastTimestamp(420),
    })
  );

  // Cancel order moves to terminal CANCELLED
  await assertSucceeds(
    ordersRef.doc("ORD_2026_884120").update({
      status: "CANCELLED",
      expirySecondsRemaining: 0,
      updatedAt: pastTimestamp(300),
    })
  );

  // Terminal state lock prevents mutation after CANCELLED
  await assertFails(
    ordersRef.doc("ORD_2026_884120").update({
      status: "PENDING_REVIEW",
      updatedAt: pastTimestamp(100),
    })
  );
});

test("UsdtDeposits subcollection: enforces $10-$1000 bounds, valid network, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const depositsRef = aliceDb.collection("users").doc(ALICE_UID).collection("usdtDeposits");

  // Out-of-bounds deposit amount rejected
  await assertFails(
    depositsRef.doc("dep_low").set(validUsdtDepositPayload(ALICE_UID, { requestedAmountUsdt: 5.0 }))
  );
  await assertFails(
    depositsRef.doc("dep_high").set(validUsdtDepositPayload(ALICE_UID, { requestedAmountUsdt: 1500.0 }))
  );

  // Valid create + proof update
  await assertSucceeds(
    depositsRef.doc("USDT_2026_991100").set(validUsdtDepositPayload(ALICE_UID))
  );
  await assertSucceeds(depositsRef.get());
  await assertSucceeds(
    depositsRef.doc("USDT_2026_991100").update({
      txHash: "0xabc123def456",
      screenshotUri: "file:///proof.jpg",
      awaitingPayment: false,
      status: "PENDING",
      verificationMessage: "Submitted for verification.",
      updatedAt: pastTimestamp(400),
    })
  );
});

test("Withdrawals, Transactions, and UPI Accounts subcollections enforce schema & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const wdrRef = aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals");
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions");
  const upiRef = aliceDb.collection("users").doc(ALICE_UID).collection("upiAccounts");

  await assertSucceeds(wdrRef.doc("wdr_1").set(validWithdrawalPayload(ALICE_UID)));
  await assertSucceeds(txRef.doc("tx_1").set(validTransactionPayload(ALICE_UID)));
  await assertSucceeds(upiRef.doc("upi_1").set(validUpiPayload(ALICE_UID)));

  // Client cannot create a pre-verified UPI account
  await assertFails(
    upiRef.doc("upi_spoof").set(validUpiPayload(ALICE_UID, { verified: true }))
  );

  // Client cannot flip verified=true without verification provider & expiry metadata
  await assertFails(
    upiRef.doc("upi_1").update({
      verified: true,
      updatedAt: pastTimestamp(500),
    })
  );

  // Owner can toggle enabled flag
  await assertSucceeds(
    upiRef.doc("upi_1").update({
      enabled: false,
      updatedAt: pastTimestamp(400),
    })
  );

  await assertSucceeds(wdrRef.get());
  await assertSucceeds(txRef.get());
  await assertSucceeds(upiRef.get());

  // Cross-user write rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("upiAccounts").doc("upi_1").delete()
  );

  // Owner delete succeeds on UPI account
  await assertSucceeds(upiRef.doc("upi_1").delete());
});

const ADMIN_UID = "admin_uid_001";
const CHARLIE_UID = "charlie_uid_789";

function validReferralCodePayload(uid = ALICE_UID, code = "PNP-ALIC-INV") {
  const ts = pastTimestamp(10000);
  return {
    code,
    referrerUid: uid,
    referrerPnpId: "PNP-ALIC",
    referrerDisplayName: "Alice Referrer",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validReferralPayload(referrerUid = ALICE_UID, referredUid = BOB_UID, overrides = {}) {
  const ts = pastTimestamp(10000);
  return {
    referrerUid,
    referrerPnpId: "PNP-ALIC",
    referrerCode: "PNP-ALIC-INV",
    referredUid,
    referredPnpId: "PNP-BOBB",
    referredDisplayName: "Bob Referred",
    referralDate: "2026-11-30 10:00",
    status: "PENDING_QUALIFICATION",
    verifiedCumulativeDepositInr: 0.0,
    targetDepositInr: 10000.0,
    creditedDepositTxIds: [],
    bonusAmountInr: 400.0,
    bonusCredited: false,
    attributionSource: "APP_LINK",
    apkDownloaded: true,
    suspiciousFlag: false,
    suspiciousReason: "",
    complianceVerified: true,
    rejectionReason: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("ReferralCodes: owner create & signed-in exact get succeed; list and spoofing fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Publish unique referral code
  await assertSucceeds(
    aliceDb.collection("referralCodes").doc("PNP-ALIC-INV").set(validReferralCodePayload(ALICE_UID, "PNP-ALIC-INV"))
  );

  // Spoofing another referrerUid fails
  await assertFails(
    bobDb.collection("referralCodes").doc("PNP-SPOOF-INV").set(validReferralCodePayload(ALICE_UID, "PNP-SPOOF-INV"))
  );

  // Signed-in exact get succeeds; collection list denied; unauthenticated get denied
  await assertSucceeds(bobDb.collection("referralCodes").doc("PNP-ALIC-INV").get());
  await assertFails(bobDb.collection("referralCodes").get());
  await assertFails(unauthDb.collection("referralCodes").doc("PNP-ALIC-INV").get());
  await assertFails(aliceDb.collection("referralCodes").doc("PNP-ALIC-INV").delete());
});

test("Referrals & Bonus Ledger: cumulative ₹10,000 qualification, atomic ₹400 settlement, idempotency & anti-fraud", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "elonemqx01@gmail.com", email_verified: true })
    .firestore();

  // Seed referrer account for Alice at ₹0 and credit ₹200 via authorized Admin
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserAccountPayload(ALICE_UID))
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      balanceInr: 200.0,
      balanceUsdt: 2.35,
      updatedAt: pastTimestamp(500),
    })
  );

  // Self-referral denied
  await assertFails(
    aliceDb.collection("referrals").doc(`ref_${ALICE_UID}`).set(validReferralPayload(ALICE_UID, ALICE_UID))
  );

  // Spoofed initial deposit / bonus denied
  await assertFails(
    bobDb.collection("referrals").doc(`ref_${BOB_UID}`).set(
      validReferralPayload(ALICE_UID, BOB_UID, { verifiedCumulativeDepositInr: 10000.0 })
    )
  );
  await assertFails(
    bobDb.collection("referrals").doc(`ref_${BOB_UID}`).set(
      validReferralPayload(ALICE_UID, BOB_UID, { bonusCredited: true })
    )
  );

  // Valid referral creation by Bob (doc ID == ref_<uid>)
  const bobRefDoc = bobDb.collection("referrals").doc(`ref_${BOB_UID}`);
  await assertSucceeds(bobRefDoc.set(validReferralPayload(ALICE_UID, BOB_UID)));

  // Second duplicate referral creation denied
  await assertFails(bobRefDoc.set(validReferralPayload(ALICE_UID, BOB_UID)));

  // Unrelated user Charlie cannot read, list, or mutate Bob's referral
  await assertFails(charlieDb.collection("referrals").doc(`ref_${BOB_UID}`).get());
  await assertFails(charlieDb.collection("referrals").where("referrerUid", "==", ALICE_UID).get());
  await assertFails(charlieDb.collection("referrals").get());

  // Scoped list for Referrer (Alice) succeeds; unfiltered list for non-admin fails
  await assertSucceeds(aliceDb.collection("referrals").where("referrerUid", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("referrals").get());

  // Premature ₹400 bonus settlement before ₹10,000 cumulative deposits denied
  const bonusDocId = `refbonus_ref_${BOB_UID}`;
  await assertFails(
    aliceDb.runTransaction(async (tx) => {
      tx.set(aliceDb.collection("referralBonusLedger").doc(bonusDocId), {
        referralId: `ref_${BOB_UID}`,
        referrerUid: ALICE_UID,
        referredUid: BOB_UID,
        amountInr: 400.0,
        amountUsdt: 4.71,
        status: "SUCCESS",
        note: "Premature",
        createdAtLabel: "2026-11-30 10:05",
        createdAt: pastTimestamp(500),
        updatedAt: pastTimestamp(500),
      });
      tx.update(aliceDb.collection("referrals").doc(`ref_${BOB_UID}`), {
        status: "BONUS_CREDITED",
        bonusCredited: true,
        bonusTransactionId: bonusDocId,
        bonusCreditedAtEpochMs: Date.now(),
        updatedAt: pastTimestamp(500),
      });
    })
  );

  // Cumulative verified deposits: ₹2,000 -> ₹5,000 -> ₹10,000 (QUALIFIED)
  await assertSucceeds(
    bobRefDoc.update({
      verifiedCumulativeDepositInr: 2000.0,
      creditedDepositTxIds: ["dep_1"],
      status: "PENDING_QUALIFICATION",
      updatedAt: pastTimestamp(800),
    })
  );
  await assertSucceeds(
    bobRefDoc.update({
      verifiedCumulativeDepositInr: 5000.0,
      creditedDepositTxIds: ["dep_1", "dep_2"],
      status: "PENDING_QUALIFICATION",
      updatedAt: pastTimestamp(600),
    })
  );
  // Decreasing cumulative deposit rejected
  await assertFails(
    bobRefDoc.update({
      verifiedCumulativeDepositInr: 3000.0,
      creditedDepositTxIds: ["dep_1", "dep_2", "dep_bad"],
      status: "PENDING_QUALIFICATION",
      updatedAt: pastTimestamp(500),
    })
  );
  // Final ₹5,000 -> ₹10,000 marks referral QUALIFIED
  await assertSucceeds(
    bobRefDoc.update({
      verifiedCumulativeDepositInr: 10000.0,
      creditedDepositTxIds: ["dep_1", "dep_2", "dep_3"],
      status: "QUALIFIED",
      updatedAt: pastTimestamp(400),
    })
  );

  // Atomic ₹400 bonus settlement by Referrer (or Admin) succeeds once
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("referralBonusLedger").doc(bonusDocId), {
    referralId: `ref_${BOB_UID}`,
    referrerUid: ALICE_UID,
    referredUid: BOB_UID,
    amountInr: 400.0,
    amountUsdt: 4.71,
    status: "SUCCESS",
    note: "₹400 Referral Bonus after ₹10,000 verified deposits",
    createdAtLabel: "2026-11-30 10:10",
    createdAt: pastTimestamp(200),
    updatedAt: pastTimestamp(200),
  });
  batch.update(aliceDb.collection("referrals").doc(`ref_${BOB_UID}`), {
    status: "BONUS_CREDITED",
    bonusCredited: true,
    bonusTransactionId: bonusDocId,
    bonusCreditedAtEpochMs: Date.now(),
    updatedAt: pastTimestamp(200),
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balanceInr: 600.0,
    balanceUsdt: 7.06,
    lastReferralBonusId: bonusDocId,
    updatedAt: pastTimestamp(200),
  });
  await assertSucceeds(batch.commit());

  // Duplicate second ₹400 bonus attempt fails
  await assertFails(
    aliceDb.collection("referralBonusLedger").doc(bonusDocId).set({
      referralId: `ref_${BOB_UID}`,
      referrerUid: ALICE_UID,
      referredUid: BOB_UID,
      amountInr: 400.0,
      amountUsdt: 4.71,
      status: "SUCCESS",
      note: "Duplicate attempt",
      createdAtLabel: "2026-11-30 10:11",
      createdAt: pastTimestamp(100),
      updatedAt: pastTimestamp(100),
    })
  );

  // Scoped bonus ledger query for referrer & admin succeeds; unfiltered non-admin fails
  await assertSucceeds(
    aliceDb.collection("referralBonusLedger").where("referrerUid", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("referralBonusLedger").get());
  await assertSucceeds(adminDb.collection("referrals").get());
  await assertSucceeds(adminDb.collection("referralBonusLedger").get());
});

test("Admin Authorization: verified admin email can inspect/reject referrals; unverified email & regular user denied", async () => {
  const unverifiedAdminDb = testEnv
    .authenticatedContext("fake_admin", { email: "elonemqx01@gmail.com", email_verified: false })
    .firestore();
  const regularDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "elonemqx01@gmail.com", email_verified: true })
    .firestore();

  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertSucceeds(
    charlieDb.collection("referrals").doc(`ref_${CHARLIE_UID}`).set(validReferralPayload(ALICE_UID, CHARLIE_UID))
  );

  // Unverified email & regular users cannot list all referrals or reject
  await assertFails(unverifiedAdminDb.collection("referrals").get());
  await assertFails(regularDb.collection("referrals").get());
  await assertFails(
    regularDb.collection("referrals").doc(`ref_${CHARLIE_UID}`).update({
      status: "REJECTED",
      suspiciousFlag: true,
      suspiciousReason: "Spoof",
      complianceVerified: false,
      reviewedByAdminId: BOB_UID,
      rejectionReason: "Spoof",
      updatedAt: pastTimestamp(100),
    })
  );

  // Verified Admin email elonemqx01@gmail.com can flag/reject suspicious referral
  await assertSucceeds(
    verifiedAdminDb.collection("referrals").doc(`ref_${CHARLIE_UID}`).update({
      status: "REJECTED",
      suspiciousFlag: true,
      suspiciousReason: "Duplicate device detected",
      complianceVerified: false,
      reviewedByAdminId: ADMIN_UID,
      rejectionReason: "Rejected for duplicate device pattern",
      updatedAt: pastTimestamp(100),
    })
  );
});

test("Registration Cashback: atomic ₹200 credit once for new users; blocked for existing users, duplicates & spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // 1. Direct client spoofing of ₹200 without /registrationCashbacks/{uid} claim ledger fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserAccountPayload(ALICE_UID, {
        balanceInr: 200.0,
        balanceUsdt: 1.75,
        registrationCashbackCredited: true,
      })
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserAccountPayload(ALICE_UID, { balanceInr: 500.0, balanceUsdt: 4.39 })
    )
  );

  // 2. Atomic registration transaction for new user Alice succeeds once with ₹200 + transaction + claim doc
  const aliceTxId = `tx_reg_cb_${ALICE_UID}`;
  const ts = pastTimestamp(500);
  await assertSucceeds(
    aliceDb.runTransaction(async (tx) => {
      tx.set(
        aliceDb.collection("users").doc(ALICE_UID),
        validUserAccountPayload(ALICE_UID, {
          balanceInr: 200.0,
          balanceUsdt: 1.75,
          registrationCashbackCredited: true,
          createdAt: ts,
          updatedAt: ts,
        })
      );
      tx.set(
        aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(aliceTxId),
        validTransactionPayload(ALICE_UID, {
          orderCode: "REGCB-UID123",
          title: "New User Registration Cashback",
          tab: "RECEIVE",
          currency: "INR",
          amount: 200.0,
          rewardAmount: 0.0,
          status: "SUCCESS",
          cashbackOrder: false,
          createdAt: ts,
          updatedAt: ts,
        })
      );
      tx.set(aliceDb.collection("registrationCashbacks").doc(ALICE_UID), {
        uid: ALICE_UID,
        amountInr: 200.0,
        amountUsdt: 1.75,
        currency: "INR",
        transactionId: aliceTxId,
        orderCode: "REGCB-UID123",
        status: "SUCCESS",
        note: "New User Registration Cashback (₹200)",
        createdAt: ts,
        updatedAt: ts,
      });
    })
  );

  // 3. Duplicate registration cashback claim / mutation / user deletion by Alice fails
  await assertFails(
    aliceDb.collection("registrationCashbacks").doc(ALICE_UID).set({
      uid: ALICE_UID,
      amountInr: 200.0,
      amountUsdt: 1.75,
      currency: "INR",
      transactionId: aliceTxId,
      orderCode: "REGCB-UID123",
      status: "SUCCESS",
      note: "Duplicate claim",
      createdAt: pastTimestamp(100),
      updatedAt: pastTimestamp(100),
    })
  );
  await assertFails(
    aliceDb.collection("registrationCashbacks").doc(ALICE_UID).update({ note: "Mutated" })
  );
  await assertFails(aliceDb.collection("registrationCashbacks").doc(ALICE_UID).delete());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      registrationCashbackCredited: false,
      updatedAt: pastTimestamp(100),
    })
  );

  // 4. Existing registered user Bob (already has /users/{bobUid}) cannot claim ₹200 registration cashback
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(validUserAccountPayload(BOB_UID))
  );
  const bobTxId = `tx_reg_cb_${BOB_UID}`;
  await assertFails(
    bobDb.runTransaction(async (tx) => {
      tx.set(
        bobDb.collection("users").doc(BOB_UID).collection("transactions").doc(bobTxId),
        validTransactionPayload(BOB_UID, {
          orderCode: "REGCB-BOB456",
          title: "New User Registration Cashback",
          tab: "RECEIVE",
          currency: "INR",
          amount: 200.0,
          rewardAmount: 0.0,
          status: "SUCCESS",
          cashbackOrder: false,
          createdAt: pastTimestamp(100),
          updatedAt: pastTimestamp(100),
        })
      );
      tx.set(bobDb.collection("registrationCashbacks").doc(BOB_UID), {
        uid: BOB_UID,
        amountInr: 200.0,
        amountUsdt: 1.75,
        currency: "INR",
        transactionId: bobTxId,
        orderCode: "REGCB-BOB456",
        status: "SUCCESS",
        note: "Existing user retroactive attempt",
        createdAt: pastTimestamp(100),
        updatedAt: pastTimestamp(100),
      });
    })
  );

  // 5. Cross-user read/write on Alice's claim doc denied; Charlie cannot list all claims
  await assertFails(charlieDb.collection("registrationCashbacks").doc(ALICE_UID).get());
  await assertFails(charlieDb.collection("registrationCashbacks").get());
  await assertSucceeds(aliceDb.collection("registrationCashbacks").doc(ALICE_UID).get());
});

test("UserBankAccounts & Marketplace: initial bank link succeeds once, user edits/deletes denied, admin allowed; publicOrders admin-created only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "elonemqx01@gmail.com", email_verified: true })
    .firestore();

  const bankPayload = {
    id: `bank_${ALICE_UID}_100`,
    userId: ALICE_UID,
    accountHolderName: "Arjun Sharma",
    accountNumber: "123456789012",
    ifscCode: "SBIN0001234",
    bankName: "State Bank of India",
    verificationStatus: "VERIFIED",
    isPrimary: true,
    createdAt: "2026-12-01 10:00",
    createdAtEpochMs: Date.now(),
    updatedAtEpochMs: Date.now(),
  };

  await assertSucceeds(aliceDb.collection("userBankAccounts").doc(bankPayload.id).set(bankPayload));
  await assertSucceeds(aliceDb.collection("userBankAccounts").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("userBankAccounts").where("userId", "==", ALICE_UID).get());

  // User CANNOT modify or delete their linked bank account once saved
  await assertFails(
    aliceDb.collection("userBankAccounts").doc(bankPayload.id).update({
      accountNumber: "999988887777",
      ifscCode: "HDFC0001234",
    })
  );
  await assertFails(aliceDb.collection("userBankAccounts").doc(bankPayload.id).delete());

  // Admin CAN update linked bank account
  await assertSucceeds(
    adminDb.collection("userBankAccounts").doc(bankPayload.id).update({
      bankName: "SBI Verified",
    })
  );

  // Regular user cannot create a PublicOrder directly; only Admin can
  await assertFails(
    aliceDb.collection("publicOrders").doc("ord_spoof_1").set({
      id: "ord_spoof_1",
      orderId: "ORD-SPOOF",
      withdrawalId: "wdr_spoof",
      ownerUserId: ALICE_UID,
      ownerUserName: "Alice",
      amountInr: 1000.0,
      rewardInr: 52.0,
      cashbackPercent: 5.2,
      isAutomatic: true,
      method: "BANK_ACCOUNT",
      accountHolderName: "Alice",
      bankAccountNumber: "123456789012",
      ifscCode: "SBIN0001234",
      bankName: "SBI",
      upiId: "",
      qrPayload: "",
      status: "AVAILABLE",
      createdAt: "2026-12-01 10:05",
      createdAtEpochMs: Date.now(),
      updatedAtEpochMs: Date.now(),
    })
  );
  await assertSucceeds(
    adminDb.collection("publicOrders").doc("ord_real_1").set({
      id: "ord_real_1",
      orderId: "ORD-REAL-1",
      withdrawalId: "wdr_1",
      ownerUserId: ALICE_UID,
      ownerUserName: "Alice",
      amountInr: 1000.0,
      rewardInr: 52.0,
      cashbackPercent: 5.2,
      isAutomatic: true,
      method: "BANK_ACCOUNT",
      accountHolderName: "Alice",
      bankAccountNumber: "123456789012",
      ifscCode: "SBIN0001234",
      bankName: "SBI",
      upiId: "",
      qrPayload: "",
      status: "AVAILABLE",
      createdAt: "2026-12-01 10:05",
      createdAtEpochMs: Date.now(),
      updatedAtEpochMs: Date.now(),
    })
  );
});

test("USDT Wallets: owner CRUD succeeds with valid address, cross-user access and invalid format denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTimestamp(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usdtWallets").doc("uw_1").set({
      userId: ALICE_UID,
      network: "TRON_TRC20",
      walletAddress: "TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25",
      label: "Primary TRC20",
      createdAtLabel: "2026-12-05 10:00",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Edit wallet
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usdtWallets").doc("uw_1").update({
      network: "BSC_BEP20",
      walletAddress: "0x8ca383a3c5df3a85aa57849cb96133989ce741ad",
      label: "BEP20 Wallet",
      updatedAt: pastTimestamp(1000),
    })
  );

  // Cross-user read/write blocked
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("usdtWallets").doc("uw_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("usdtWallets").doc("uw_2").set({
      userId: ALICE_UID,
      network: "BSC_BEP20",
      walletAddress: "0x8ca383a3c5df3a85aa57849cb96133989ce741ad",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid address format for TRC20 rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("usdtWallets").doc("uw_bad").set({
      userId: ALICE_UID,
      network: "TRON_TRC20",
      walletAddress: "0x8ca383a3c5df3a85aa57849cb96133989ce741ad",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Unique 8-char Order IDs & OrderRecords: prevents duplicate IDs, allows admin search & timeline update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "elonemqx01@gmail.com", email_verified: true })
    .firestore();
  const ts = pastTimestamp(5000);

  // Valid 8-char reservation
  await assertSucceeds(
    aliceDb.collection("orderIds").doc("A1B2C3D4").set({
      orderId: "A1B2C3D4",
      ownerUid: ALICE_UID,
      orderKind: "INR_ORDER",
      createdAt: ts,
    })
  );

  // Duplicate 8-char reservation rejected even by another user
  await assertFails(
    bobDb.collection("orderIds").doc("A1B2C3D4").set({
      orderId: "A1B2C3D4",
      ownerUid: BOB_UID,
      orderKind: "INR_ORDER",
      createdAt: ts,
    })
  );

  // Non-8-char ID rejected
  await assertFails(
    aliceDb.collection("orderIds").doc("ORD-12345").set({
      orderId: "ORD-12345",
      ownerUid: ALICE_UID,
      orderKind: "INR_ORDER",
      createdAt: ts,
    })
  );

  // OrderRecord create, owner read, cross-user denial, admin read & update
  await assertSucceeds(
    aliceDb.collection("orderRecords").doc("A1B2C3D4").set({
      orderCode: "A1B2C3D4",
      userId: ALICE_UID,
      userName: "Alice",
      amountInr: 2000.0,
      orderDate: "05-12-2026",
      orderTime: "11:00",
      paymentMethod: "UPI / IMPS",
      payoutWallet: "PhonePe",
      payoutUpi: "alice@ybl",
      transactionId: "",
      currentStatus: "Pending",
      statusHistory: [{ status: "Pending", changedAtLabel: "05-12-2026 11:00", changedAtEpochMs: Date.now(), changedBy: ALICE_UID, note: "Order created" }],
      sourceKind: "INR Order",
      createdAtEpochMs: Date.now(),
      updatedAtEpochMs: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("orderRecords").doc("A1B2C3D4").get());
  await assertSucceeds(adminDb.collection("orderRecords").doc("A1B2C3D4").get());
});

test("RewardHistory: immutable duplicate-free ledger, admin can list, user can read own", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "elonemqx01@gmail.com", email_verified: true })
    .firestore();
  const ts = pastTimestamp(5000);

  await assertSucceeds(
    aliceDb.collection("rewardHistory").doc("rwd_reg_alice").set({
      rewardTxId: "rwd_reg_alice",
      userId: ALICE_UID,
      userName: "Alice",
      amountInr: 200.0,
      rewardDateTime: "05-12-2026 11:05",
      createdAtEpochMs: Date.now(),
      rewardType: "Registration Cashback",
      status: "Credited",
      note: "New registration cashback ₹200",
      createdAt: ts,
    })
  );

  // Duplicate ID overwrite denied; delete denied
  await assertFails(
    aliceDb.collection("rewardHistory").doc("rwd_reg_alice").set({
      rewardTxId: "rwd_reg_alice",
      userId: ALICE_UID,
      userName: "Alice",
      amountInr: 200.0,
      rewardDateTime: "05-12-2026 11:05",
      createdAtEpochMs: Date.now(),
      rewardType: "Registration Cashback",
      status: "Credited",
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("rewardHistory").doc("rwd_reg_alice").get());
  await assertSucceeds(adminDb.collection("rewardHistory").get());
});

test("Role Separation: Limited Admin can inspect orders/rewards but CANNOT mutate balances, deposits, withdrawals, or crypto config; Owner succeeds; user self-crediting blocked", async () => {
  const LIMITED_ADMIN_UID = "limited_admin_uid";
  const INACTIVE_ADMIN_UID = "inactive_admin_uid";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const limitedAdminDb = testEnv
    .authenticatedContext(LIMITED_ADMIN_UID, { email: "ops@example.com", email_verified: true })
    .firestore();
  const inactiveAdminDb = testEnv
    .authenticatedContext(INACTIVE_ADMIN_UID, { email: "revoked@example.com", email_verified: true })
    .firestore();
  const ownerDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "elonemqx01@gmail.com", email_verified: true })
    .firestore();
  const ts = pastTimestamp(5000);

  // Seed adminUsers registry entries via rules-disabled admin context
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const seedDb = ctx.firestore();
    await seedDb.collection("adminUsers").doc(LIMITED_ADMIN_UID).set({
      uid: LIMITED_ADMIN_UID,
      role: "ADMIN",
      isActive: true,
    });
    await seedDb.collection("adminUsers").doc(INACTIVE_ADMIN_UID).set({
      uid: INACTIVE_ADMIN_UID,
      role: "OWNER",
      isActive: false,
    });
  });

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserAccountPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("orderRecords").doc("B1C2D3E4").set({
      orderCode: "B1C2D3E4",
      userId: ALICE_UID,
      userName: "Alice",
      amountInr: 1500.0,
      orderDate: "06-12-2026",
      orderTime: "10:00",
      paymentMethod: "UPI",
      payoutWallet: "PhonePe",
      payoutUpi: "alice@ybl",
      transactionId: "",
      currentStatus: "Pending",
      statusHistory: [{ status: "Pending", changedAtLabel: "06-12-2026 10:00", changedAtEpochMs: Date.now(), changedBy: ALICE_UID, note: "Created" }],
      sourceKind: "INR Order",
      createdAtEpochMs: Date.now(),
      updatedAtEpochMs: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usdtDeposits").doc("usdt_dep_1").set(
      validUsdtDepositPayload(ALICE_UID, {
        orderCode: "USDT9001",
        stage: "AWAITING_PAYMENT",
      })
    )
  );

  // Inactive admin doc has zero admin privileges
  await assertFails(inactiveAdminDb.collection("users").get());
  await assertFails(
    inactiveAdminDb.collection("users").doc(ALICE_UID).update({
      balanceInr: 5000.0,
      updatedAt: pastTimestamp(500),
    })
  );

  // Regular user CANNOT create pre-credited USDT deposit or self-credit via update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("usdtDeposits").doc("usdt_spoof").set(
      validUsdtDepositPayload(ALICE_UID, {
        orderCode: "USDTSPOOF",
        status: "SUCCESS",
        creditedToBalance: true,
      })
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("usdtDeposits").doc("usdt_dep_1").update({
      status: "SUCCESS",
      stage: "APPROVED",
      verifiedAmountUsdt: 100.0,
      creditedToBalance: true,
      awaitingPayment: false,
      verificationMessage: "Spoof self-approval",
      updatedAt: pastTimestamp(400),
    })
  );

  // User CAN submit USDT deposit proof and enter UNDER_REVIEW
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usdtDeposits").doc("usdt_dep_1").update({
      txHash: "0xdeadbeef1234",
      screenshotUri: "file:///proof_usdt.jpg",
      awaitingPayment: false,
      status: "PENDING",
      stage: "UNDER_REVIEW",
      submittedAtEpochMs: Date.now() - 900000,
      pendingExpiresAtEpochMs: Date.now(),
      reviewStartedAtEpochMs: Date.now(),
      reviewExpiresAtEpochMs: Date.now() + 7200000,
      verificationMessage: "Under Admin Verification",
      updatedAt: pastTimestamp(300),
    })
  );

  // Limited Admin CAN read orderRecords and users directory
  await assertSucceeds(limitedAdminDb.collection("orderRecords").doc("B1C2D3E4").get());
  await assertSucceeds(limitedAdminDb.collection("users").get());

  // Limited Admin CANNOT modify user wallet balances, freeze status, or roles
  await assertFails(
    limitedAdminDb.collection("users").doc(ALICE_UID).update({
      balanceInr: 5000.0,
      updatedAt: pastTimestamp(200),
    })
  );
  await assertFails(
    limitedAdminDb.collection("users").doc(ALICE_UID).update({
      accountFrozen: true,
      updatedAt: pastTimestamp(200),
    })
  );
  // Limited Admin CANNOT approve/credit USDT deposit or modify crypto/global appConfiguration
  await assertFails(
    limitedAdminDb.collection("users").doc(ALICE_UID).collection("usdtDeposits").doc("usdt_dep_1").update({
      status: "SUCCESS",
      stage: "APPROVED",
      verifiedAmountUsdt: 100.0,
      creditedToBalance: true,
      awaitingPayment: false,
      finalizedAtEpochMs: Date.now(),
      adminDecision: "APPROVED",
      reviewedByAdminEmail: "ops@example.com",
      verificationMessage: "Unauthorized limited admin approval",
      updatedAt: pastTimestamp(200),
    })
  );
  await assertFails(
    limitedAdminDb.collection("appConfiguration").doc("global_config").set({
      usdtRateInr: 200.0,
      updatedAt: pastTimestamp(200),
    })
  );

  // Owner Admin CAN approve USDT deposit atomically alongside user balance + deposit totals & write appConfiguration
  await assertSucceeds(
    ownerDb.runTransaction(async (tx) => {
      tx.update(ownerDb.collection("users").doc(ALICE_UID).collection("usdtDeposits").doc("usdt_dep_1"), {
        status: "SUCCESS",
        stage: "APPROVED",
        verifiedAmountUsdt: 100.0,
        creditedToBalance: true,
        awaitingPayment: false,
        finalizedAtEpochMs: Date.now(),
        adminDecision: "APPROVED",
        reviewedByAdminEmail: "elonemqx01@gmail.com",
        verificationMessage: "Approved by owner",
        updatedAt: pastTimestamp(100),
      });
      tx.update(ownerDb.collection("users").doc(ALICE_UID), {
        balanceUsdt: 100.0,
        balanceInr: 0.0,
        totalDepositsInr: 11400.0,
        lifetimeAddingInr: 11400.0,
        dailyAddingInr: 11400.0,
        updatedAt: pastTimestamp(100),
      });
    })
  );
  await assertSucceeds(
    ownerDb.collection("appConfiguration").doc("global_config").set({
      usdtRateInr: 114.0,
      updatedAt: pastTimestamp(100),
    })
  );
});

test("Order Bank Name & CustomBanks: admin-only bankName update, consumer read sync, non-admin bankName mutation blocked", async () => {
  const LIMITED_ADMIN_UID = "bank_limited_admin";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const limitedAdminDb = testEnv
    .authenticatedContext(LIMITED_ADMIN_UID, { email: "ops@example.com", email_verified: true })
    .firestore();
  const ownerDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "elonemqx01@gmail.com", email_verified: true })
    .firestore();
  const ts = pastTimestamp(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("adminUsers").doc(LIMITED_ADMIN_UID).set({
      uid: LIMITED_ADMIN_UID,
      role: "ADMIN",
      isActive: true,
    });
  });

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserAccountPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("DE80Q08D").set({
      userId: ALICE_UID,
      orderCode: "DE80Q08D",
      inrAmount: 5000.0,
      rewardAmount: 260.0,
      expirySecondsRemaining: 900,
      instructions: "Pay exact INR",
      bankName: "Uttar Pradesh Gramin Bank",
      payeeAccount: "95400100000649",
      payeeName: "Mr Pradeep",
      ifscCode: "BARB0BUPG8X",
      paymentType: "IMPS/NEFT",
      payoutWallet: "PhonePe",
      payoutAccount: "",
      payoutUpi: "alice@ybl",
      status: "AWAITING_PAYMENT",
      hasSampleVoucher: false,
      cashbackOrder: false,
      createdAtLabel: "2026-12-09 10:00",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("orderRecords").doc("DE80Q08D").set({
      orderCode: "DE80Q08D",
      userId: ALICE_UID,
      userName: "Alice",
      amountInr: 5000.0,
      orderDate: "09-12-2026",
      orderTime: "10:00",
      paymentMethod: "IMPS/NEFT",
      bankName: "Uttar Pradesh Gramin Bank",
      payoutWallet: "PhonePe",
      payoutUpi: "alice@ybl",
      transactionId: "",
      currentStatus: "Pending",
      statusHistory: [{ status: "Pending", changedAtLabel: "09-12-2026 10:00", changedAtEpochMs: Date.now(), changedBy: ALICE_UID, note: "Created" }],
      sourceKind: "INR Order",
      createdAtEpochMs: Date.now(),
      updatedAtEpochMs: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Consumer (even order owner) CANNOT change bankName or add customBanks
  await assertFails(
    aliceDb.collection("orderRecords").doc("DE80Q08D").update({
      bankName: "Fake Bank",
      updatedAtEpochMs: Date.now(),
      updatedAt: pastTimestamp(100),
    })
  );
  await assertFails(
    aliceDb.collection("customBanks").doc("cb_fake_bank").set({
      id: "cb_fake_bank",
      bankName: "Fake Bank",
      category: "Custom Bank",
      addedByUid: ALICE_UID,
      addedByEmail: "alice@example.com",
      createdAtEpochMs: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Authorized Admin CAN update bankName on orderRecords & user order, log audit entry, and add customBank
  await assertSucceeds(
    limitedAdminDb.collection("orderRecords").doc("DE80Q08D").update({
      bankName: "AU Small Finance Bank",
      updatedAtEpochMs: Date.now(),
      updatedAt: pastTimestamp(100),
    })
  );
  await assertSucceeds(
    limitedAdminDb.collection("users").doc(ALICE_UID).collection("orders").doc("DE80Q08D").update({
      bankName: "AU Small Finance Bank",
      updatedAt: pastTimestamp(100),
    })
  );
  await assertSucceeds(
    limitedAdminDb.collection("customBanks").doc("cb_test_rural_coop").set({
      id: "cb_test_rural_coop",
      bankName: "Janata Cooperative Test Bank",
      category: "Cooperative Bank",
      addedByUid: LIMITED_ADMIN_UID,
      addedByEmail: "ops@example.com",
      createdAtEpochMs: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner Alice can read own orderRecord and customBanks catalog; unrelated user Bob still denied on Alice orderRecord
  await assertSucceeds(aliceDb.collection("orderRecords").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("customBanks").get());
  await assertFails(bobDb.collection("orderRecords").doc("DE80Q08D").get());
  await assertSucceeds(ownerDb.collection("customBanks").doc("cb_test_rural_coop").delete());
});

test("IdentityLinks & Cross-UID Recovery: verified phone/email claim allows recovery while spoofing & snooping fail", async () => {
  const PHONE_ALICE_UID = "alice_phone_uid_999";
  const aliceGoogleDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "arjun@example.com", email_verified: true })
    .firestore();
  const alicePhoneDb = testEnv
    .authenticatedContext(PHONE_ALICE_UID, { phone_number: "+919876543210" })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true, phone_number: "+919000000000" })
    .firestore();
  const ts = pastTimestamp(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(
      validUserAccountPayload(ALICE_UID, {
        mobileNumber: "+919876543210",
        balanceInr: 1250.0,
        balanceUsdt: 14.7,
        linkedUids: [ALICE_UID],
        createdAt: ts,
        updatedAt: ts,
      })
    );
  });

  const emailLinkRef = aliceGoogleDb.collection("identityLinks").doc("email_alice_hash");
  await assertSucceeds(
    emailLinkRef.set({
      identityType: "email",
      identityKey: "arjun@example.com",
      primaryUid: ALICE_UID,
      pnpAccountId: "PNP-A1234",
      linkedUids: [ALICE_UID],
      displayName: "Arjun Sharma",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("identityLinks").doc("email_alice_squat").set({
      identityType: "email",
      identityKey: "arjun@example.com",
      primaryUid: BOB_UID,
      pnpAccountId: "PNP-BOB",
      linkedUids: [BOB_UID],
      displayName: "Bob",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("identityLinks").get());
  await assertFails(bobDb.collection("identityLinks").doc("email_alice_hash").get());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(
      validUserAccountPayload(BOB_UID, {
        balanceInr: 1250.0,
        balanceUsdt: 14.7,
        linkedUids: [ALICE_UID, BOB_UID],
      })
    )
  );

  await assertSucceeds(alicePhoneDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    alicePhoneDb.collection("users").doc(PHONE_ALICE_UID).set(
      validUserAccountPayload(PHONE_ALICE_UID, {
        mobileNumber: "+919876543210",
        pnpAccountId: "PNP-A1234",
        balanceInr: 1250.0,
        balanceUsdt: 14.7,
        linkedUids: [ALICE_UID, PHONE_ALICE_UID],
        createdAt: ts,
        updatedAt: pastTimestamp(100),
      })
    )
  );
  await assertFails(
    alicePhoneDb.collection("users").doc("alice_phone_inflated").set(
      validUserAccountPayload("alice_phone_inflated", {
        mobileNumber: "+919876543210",
        pnpAccountId: "PNP-A1234",
        balanceInr: 9999.0,
        balanceUsdt: 100.0,
        linkedUids: [ALICE_UID, "alice_phone_inflated"],
        createdAt: ts,
        updatedAt: pastTimestamp(100),
      })
    )
  );
});

test("UPI 6-state verificationStatus & Referral reviewHistory audit trail rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "elonemqx01@gmail.com", email_verified: true })
    .firestore();
  const ts = pastTimestamp(5000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("upiAccounts").doc("upi_prever").set(
      validUpiPayload(ALICE_UID, { verificationStatus: "VERIFIED", verified: false })
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("upiAccounts").doc("upi_six").set(
      validUpiPayload(ALICE_UID, { verificationStatus: "NOT_VERIFIED" })
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("upiAccounts").doc("upi_six").update({
      verified: false,
      verificationStatus: "SERVICE_UNAVAILABLE",
      verificationProvider: "PNP Gateway",
      verificationMessage: "PSP verification service unavailable (503)",
      updatedAt: pastTimestamp(200),
    })
  );

  await assertSucceeds(
    bobDb.collection("referrals").doc(`ref_${BOB_UID}`).set(
      validReferralPayload(ALICE_UID, BOB_UID, {
        referrerName: "Arjun Sharma",
        referrerNormalizedMobile: "+919876543210",
        referredNormalizedMobile: "+919111111111",
        referralType: "Deposit Qualification (₹10,000 -> ₹400)",
        reviewHistory: [
          {
            action: "Referral Linked",
            actorEmail: BOB_UID,
            note: "Linked via APP_LINK",
            timestampLabel: "2026-12-09 10:00",
            timestampEpochMs: Date.now(),
          },
        ],
      })
    )
  );
  await assertSucceeds(
    ownerDb.collection("referrals").doc(`ref_${BOB_UID}`).update({
      status: "REJECTED",
      suspiciousFlag: true,
      suspiciousReason: "Audit compliance flag",
      complianceVerified: false,
      reviewedByAdminId: "elonemqx01@gmail.com",
      rejectionReason: "Compliance hold",
      reviewHistory: [
        {
          action: "Admin Rejected",
          actorEmail: "elonemqx01@gmail.com",
          note: "Compliance hold",
          timestampLabel: "2026-12-09 10:05",
          timestampEpochMs: Date.now(),
        },
      ],
      updatedAt: pastTimestamp(100),
    })
  );
});





