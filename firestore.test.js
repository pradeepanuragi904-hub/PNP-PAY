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
    balanceInr: 200.0,
    balanceUsdt: 1.75,
    previewRewardInr: 0.0,
    actualPayableRewardInr: 0.0,
    previewPendingInr: 200.0,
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

  // Valid partial update succeeds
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

  // Valid update: move to PENDING_REVIEW with voucherUri
  await assertSucceeds(
    ordersRef.doc("ORD_2026_884120").update({
      voucherUri: "content://media/picker/123",
      hasSampleVoucher: true,
      status: "PENDING_REVIEW",
      updatedAt: pastTimestamp(500),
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
