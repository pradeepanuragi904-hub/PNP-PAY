import test from 'node:test';
import assert from 'node:assert/strict';
import { createApp } from '../src/app.js';
import { loadConfig } from '../src/config.js';
import { createPaymentVerificationService } from '../src/services/paymentVerificationService.js';
import { UPI_STATUS } from '../src/services/upiVerificationService.js';

function cloneDoc(val) {
  return val === undefined ? undefined : JSON.parse(JSON.stringify(val));
}

function createInMemoryFirestore() {
  const store = new Map(); // path -> object
  let txQueue = Promise.resolve();

  function collectionRef(path) {
    return {
      doc(id) {
        return docRef(`${path}/${id}`);
      },
      where(field, op, value) {
        return {
          limit(n) {
            return {
              async get() {
                const prefix = `${path}/`;
                const docs = [];
                for (const [k, v] of store.entries()) {
                  if (!k.startsWith(prefix)) continue;
                  const remainder = k.slice(prefix.length);
                  if (remainder.includes('/')) continue;
                  if (op === '==' && v[field] === value) {
                    docs.push({ id: remainder, exists: true, data: () => cloneDoc(v) });
                  }
                }
                return { docs: docs.slice(0, n) };
              },
            };
          },
        };
      },
      async get() {
        const prefix = `${path}/`;
        const docs = [];
        for (const [k, v] of store.entries()) {
          if (!k.startsWith(prefix)) continue;
          const remainder = k.slice(prefix.length);
          if (remainder.includes('/')) continue;
          docs.push({ id: remainder, exists: true, data: () => cloneDoc(v) });
        }
        return { docs };
      },
    };
  }

  function docRef(path) {
    const id = path.split('/').pop();
    return {
      id,
      path,
      collection(sub) {
        return collectionRef(`${path}/${sub}`);
      },
      async get() {
        const val = store.get(path);
        return {
          id,
          exists: val !== undefined,
          data: () => cloneDoc(val),
        };
      },
      async set(data, opts = {}) {
        const prev = opts.merge ? cloneDoc(store.get(path)) || {} : {};
        store.set(path, { ...prev, ...cloneDoc(data) });
      },
      async delete() {
        store.delete(path);
      },
    };
  }

  return {
    store,
    collection(name) {
      return collectionRef(name);
    },
    runTransaction(fn) {
      const next = txQueue.then(async () => {
        const stagedWrites = new Map();
        let hasWritten = false;

        function readCurrent(path) {
          return stagedWrites.has(path) ? stagedWrites.get(path) : store.get(path);
        }

        const tx = {
          async get(ref) {
            if (hasWritten) {
              throw new Error(`Firestore transaction violation: tx.get(${ref.path}) called after a write`);
            }
            const val = store.get(ref.path);
            return {
              id: ref.id,
              exists: val !== undefined,
              data: () => cloneDoc(val),
            };
          },
          create(ref, data) {
            hasWritten = true;
            if (readCurrent(ref.path) !== undefined) {
              const err = new Error(`Document already exists at ${ref.path}`);
              err.code = 6;
              throw err;
            }
            stagedWrites.set(ref.path, cloneDoc(data));
          },
          set(ref, data, opts = {}) {
            hasWritten = true;
            const prev = opts.merge ? cloneDoc(readCurrent(ref.path)) || {} : {};
            stagedWrites.set(ref.path, { ...prev, ...cloneDoc(data) });
          },
          update(ref, data) {
            hasWritten = true;
            const current = readCurrent(ref.path);
            if (current === undefined) {
              const err = new Error(`Document not found at ${ref.path}`);
              err.code = 5;
              throw err;
            }
            stagedWrites.set(ref.path, { ...cloneDoc(current), ...cloneDoc(data) });
          },
        };

        const result = await fn(tx);
        for (const [k, v] of stagedWrites.entries()) {
          store.set(k, v);
        }
        return result;
      });
      // Keep queue alive even if one transaction throws
      txQueue = next.catch(() => {});
      return next;
    },
  };
}

async function startTestServer({ pspConfigured = false, fetchImpl } = {}) {
  const db = createInMemoryFirestore();
  const env = {
    FIREBASE_PROJECT_ID: 'gen-lang-client-0827302846',
    FIRESTORE_DATABASE_ID: 'ai-studio-android-pnppay-65c450d8-b9e8-42d3-a21f-04a55ae0897c',
    PRIMARY_ADMIN_EMAIL: 'elonemqx01@gmail.com',
    ...(pspConfigured
      ? {
          RAZORPAY_KEY_ID: 'rzp_test_id',
          RAZORPAY_KEY_SECRET: 'rzp_test_secret',
        }
      : {}),
  };
  const config = loadConfig(env);
  const tokens = {
    'token-alice': { uid: 'uid-alice', email: 'alice@gmail.com', email_verified: true, phone_number: '+919876543210' },
    'token-bob': { uid: 'uid-bob', email: 'bob@gmail.com', email_verified: true, phone_number: '+919811112222' },
    'token-charlie': { uid: 'uid-charlie', email: 'charlie@gmail.com', email_verified: true, phone_number: '+919833334444' },
    'token-alice-new-uid': { uid: 'uid-alice-device2', email: 'alice@gmail.com', email_verified: true },
    'token-admin': { uid: 'uid-owner', email: 'elonemqx01@gmail.com', email_verified: true },
  };
  const app = createApp({
    config,
    fetchImpl,
    firebase: {
      db,
      FieldValue: { serverTimestamp: () => 'SERVER_TS' },
      verifyIdToken: async (tok) => {
        if (!tokens[tok]) throw new Error('Invalid token');
        return tokens[tok];
      },
    },
  });

  const server = await new Promise((resolve) => {
    const s = app.listen(0, '127.0.0.1', () => resolve(s));
  });
  const addr = server.address();
  const baseUrl = `http://127.0.0.1:${addr.port}`;
  return { server, baseUrl, db, config };
}

test('rejects unauthenticated requests and UID spoofing', async () => {
  const { server, baseUrl } = await startTestServer();
  try {
    const unauth = await fetch(`${baseUrl}/api/wallet?userId=uid-alice`);
    assert.equal(unauth.status, 401);

    const spoof = await fetch(`${baseUrl}/api/wallet?userId=uid-bob`, {
      headers: { Authorization: 'Bearer token-alice' },
    });
    assert.equal(spoof.status, 403);
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});

test('UPI verify returns 503 SERVICE_UNAVAILABLE without PSP credentials and never fakes Verified', async () => {
  const { server, baseUrl, db } = await startTestServer({ pspConfigured: false });
  try {
    await db.collection('users').doc('uid-alice').collection('upiAccounts').doc('upi-1').set({
      id: 'upi-1',
      upiId: 'alice@ybl',
      provider: 'PhonePe',
      verified: false,
      enabled: true,
    });

    const res = await fetch(`${baseUrl}/api/wallet/upi/verify`, {
      method: 'POST',
      headers: {
        Authorization: 'Bearer token-alice',
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ userId: 'uid-alice', upiAccountId: 'upi-1', upiId: 'alice@ybl', provider: 'PhonePe' }),
    });
    assert.equal(res.status, 503);
    const body = await res.json();
    assert.equal(body.verified, false);
    assert.equal(body.verificationStatus, UPI_STATUS.SERVICE_UNAVAILABLE);
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});

test('UPI verify validates via Razorpay PSP and enforces payout verification gating', async () => {
  const mockFetch = async (url) => {
    if (String(url).includes('/v1/payments/validate/account')) {
      return {
        ok: true,
        status: 200,
        json: async () => ({ success: true, customer_name: 'Alice Demo' }),
      };
    }
    return { ok: false, status: 404, json: async () => ({}) };
  };

  const { server, baseUrl, db } = await startTestServer({ pspConfigured: true, fetchImpl: mockFetch });
  try {
    await db.collection('users').doc('uid-alice').set({ uid: 'uid-alice', balanceInr: 2000, reservedWithdrawalInr: 0 });
    await db.collection('users').doc('uid-alice').collection('upiAccounts').doc('upi-unver').set({
      id: 'upi-unver',
      upiId: 'alice@ybl',
      provider: 'PhonePe',
      verified: false,
      enabled: true,
      verificationStatus: UPI_STATUS.NOT_VERIFIED,
    });

    // 1. Payout on unverified UPI is rejected
    const payoutUnverified = await fetch(`${baseUrl}/api/wallet/payout`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-alice', amount: 600, upiAccountId: 'upi-unver', requestId: 'req-1' }),
    });
    assert.equal(payoutUnverified.status, 400);

    // 2. Verify UPI via PSP -> becomes VERIFIED
    const verifyRes = await fetch(`${baseUrl}/api/wallet/upi/verify`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-alice', upiAccountId: 'upi-unver', upiId: 'alice@ybl' }),
    });
    assert.equal(verifyRes.status, 200);
    const verifyJson = await verifyRes.json();
    assert.equal(verifyJson.verified, true);
    assert.equal(verifyJson.verificationStatus, UPI_STATUS.VERIFIED);

    // 3. Payout succeeds and deducts balance atomically
    const payoutOk = await fetch(`${baseUrl}/api/wallet/payout`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-alice', amount: 600, upiAccountId: 'upi-unver', requestId: 'req-2' }),
    });
    assert.equal(payoutOk.status, 200);
    const payoutJson = await payoutOk.json();
    assert.equal(payoutJson.balanceInr, 1400);
    assert.equal(payoutJson.reservedWithdrawalInr, 600);

    // 4. Duplicate requestId rejected
    const payoutDup = await fetch(`${baseUrl}/api/wallet/payout`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-alice', amount: 500, upiAccountId: 'upi-unver', requestId: 'req-2' }),
    });
    assert.equal(payoutDup.status, 409);
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});

test('identity recovery preserves canonical PNP ID & subcollections and returns 409 on multi-account conflict', async () => {
  const { server, baseUrl, db } = await startTestServer();
  try {
    await db.collection('users').doc('uid-alice').set({
      uid: 'uid-alice',
      pnpAccountId: 'PNP-889900',
      displayName: 'Alice Original',
      email: 'alice@gmail.com',
      mobileNumber: '+919876543210',
      balanceInr: 4500,
    });
    await db.collection('users').doc('uid-alice').collection('orders').doc('ORD-1').set({
      orderCode: 'ORD-1',
      inrAmount: 1000,
    });

    const recoverRes = await fetch(`${baseUrl}/api/auth/recover-identity`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice-new-uid', 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'alice@gmail.com' }),
    });
    assert.equal(recoverRes.status, 200);
    const recoverJson = await recoverRes.json();
    assert.equal(recoverJson.conflict, false);
    assert.equal(recoverJson.pnpAccountId, 'PNP-889900');

    const clonedDoc = await db.collection('users').doc('uid-alice-device2').get();
    assert.equal(clonedDoc.data().balanceInr, 4500);
    assert.equal(clonedDoc.data().pnpAccountId, 'PNP-889900');
    const clonedOrder = await db.collection('users').doc('uid-alice-device2').collection('orders').doc('ORD-1').get();
    assert.equal(clonedOrder.exists, true);

    // Inject second distinct PNP ID under mobile +919999000011 + email bob@gmail.com -> 409 conflict
    await db.collection('users').doc('uid-x1').set({
      uid: 'uid-x1',
      pnpAccountId: 'PNP-111111',
      mobileNumber: '+919999000011',
    });
    await db.collection('users').doc('uid-x2').set({
      uid: 'uid-x2',
      pnpAccountId: 'PNP-222222',
      email: 'bob@gmail.com',
    });
    const conflictRes = await fetch(`${baseUrl}/api/auth/recover-identity`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
      body: JSON.stringify({ mobile: '+919999000011', email: 'bob@gmail.com' }),
    });
    assert.equal(conflictRes.status, 409);
    const conflictJson = await conflictRes.json();
    assert.equal(conflictJson.conflict, true);
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});

test('verify-utr detects duplicate UTRs and admin referrals route enforces owner role', async () => {
  const { server, baseUrl, db } = await startTestServer();
  try {
    await db.collection('deposits').doc('dep-1').set({ transactionId: 'UTR12345678' });
    const dupRes = await fetch(`${baseUrl}/payments/verify-utr`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ transactionId: 'UTR12345678', expectedAmountInr: 1000, method: 'UPI' }),
    });
    assert.equal(dupRes.status, 200);
    const dupJson = await dupRes.json();
    assert.equal(dupJson.duplicate, true);
    assert.equal(dupJson.verified, false);

    // Non-admin denied on /api/admin/referrals
    const forbidden = await fetch(`${baseUrl}/api/admin/referrals`, {
      headers: { Authorization: 'Bearer token-alice' },
    });
    assert.equal(forbidden.status, 403);

    // Owner admin allowed
    await db.collection('referrals').doc('ref_1').set({
      referrerPnpId: 'PNP-REF1',
      status: 'BONUS_CREDITED',
      bonusTransactionId: 'BONUS-TX-1',
    });
    const adminOk = await fetch(`${baseUrl}/api/admin/referrals?status=BONUS_CREDITED`, {
      headers: { Authorization: 'Bearer token-admin' },
    });
    assert.equal(adminOk.status, 200);
    const adminJson = await adminOk.json();
    assert.equal(adminJson.count, 1);
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});

test('cross-game deposit-to-order connects Game A verified deposits to Game B and gates reverse matching strictly', async () => {
  const { server, baseUrl, db } = await startTestServer();
  try {
    await db.collection('users').doc('uid-alice').set({ uid: 'uid-alice', balanceInr: 500, reservedWithdrawalInr: 0 });
    await db.collection('deposits').doc('dep-pending').set({
      userId: 'uid-alice',
      amountInr: 1000,
      status: 'PENDING',
      sourceGame: 'GAME_A',
    });
    await db.collection('deposits').doc('dep-a-ok').set({
      userId: 'uid-alice',
      amountInr: 1000,
      status: 'SUCCESS',
      sourceGame: 'GAME_A',
    });
    await db.collection('deposits').doc('dep-b-unconfirmed').set({
      userId: 'uid-alice',
      amountInr: 1000,
      status: 'SUCCESS',
      sourceGame: 'GAME_B',
      reverseFlowVerified: false,
    });
    await db.collection('deposits').doc('dep-b-confirmed').set({
      userId: 'uid-alice',
      amountInr: 1000,
      status: 'SUCCESS',
      sourceGame: 'GAME_B',
      reverseFlowVerified: true,
    });

    // 1. Fails without verified GAME_A membership
    const noMemberRes = await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-a-ok' }),
    });
    assert.equal(noMemberRes.status, 403);

    // Admin binds verified GAME_A membership for Alice
    const bindAliceA = await fetch(`${baseUrl}/api/admin/games/memberships/uid-alice`, {
      method: 'PUT',
      headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
      body: JSON.stringify({ gameId: 'GAME_A', externalAccountId: 'GA-ALICE-01', verified: true }),
    });
    assert.equal(bindAliceA.status, 200);

    // 2. Unverified (PENDING) deposit cannot create a cross-game order
    const pendingRes = await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-pending' }),
    });
    assert.equal(pendingRes.status, 400);

    // 3. Verified Game A deposit creates OPEN Game B order
    const createOk = await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-a-ok' }),
    });
    assert.equal(createOk.status, 201);
    const createdBody = await createOk.json();
    assert.equal(createdBody.order.sourceGame, 'GAME_A');
    assert.equal(createdBody.order.targetGame, 'GAME_B');
    assert.equal(createdBody.order.status, 'OPEN');
    assert.equal(createdBody.order.amountInr, 1000);

    // 4. Duplicate order creation for same depositId returns 409
    const dupOrderRes = await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-a-ok' }),
    });
    assert.equal(dupOrderRes.status, 409);

    // 5. Reverse matching (GAME_B -> GAME_A) blocked when reverseFlowVerified is false or missing GAME_B/GAME_A link
    await fetch(`${baseUrl}/api/admin/games/memberships/uid-alice`, {
      method: 'PUT',
      headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
      body: JSON.stringify({ gameId: 'GAME_B', externalAccountId: 'GB-ALICE-01', verified: true }),
    });
    const reverseBlocked = await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-b-unconfirmed' }),
    });
    assert.equal(reverseBlocked.status, 422);

    // 6. Reverse matching succeeds ONLY when reverseFlowVerified === true AND both GAME_B & GAME_A memberships exist
    const reverseAllowed = await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-b-confirmed' }),
    });
    assert.equal(reverseAllowed.status, 201);
    const reverseBody = await reverseAllowed.json();
    assert.equal(reverseBody.order.sourceGame, 'GAME_B');
    assert.equal(reverseBody.order.targetGame, 'GAME_A');
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});

test('cross-game order acceptance blocks self-acceptance (direct & linkedUids), unverified membership, and insufficient balance', async () => {
  const { server, baseUrl, db } = await startTestServer();
  try {
    await db.collection('users').doc('uid-alice').set({
      uid: 'uid-alice',
      balanceInr: 5000,
      reservedWithdrawalInr: 0,
      linkedUids: ['uid-alice-device2'],
    });
    await db.collection('users').doc('uid-alice-device2').set({
      uid: 'uid-alice-device2',
      balanceInr: 5000,
      reservedWithdrawalInr: 0,
      linkedUids: ['uid-alice'],
    });
    await db.collection('users').doc('uid-bob').set({
      uid: 'uid-bob',
      balanceInr: 800,
      reservedWithdrawalInr: 0,
    });
    await db.collection('users').doc('uid-bob').collection('upiAccounts').doc('upi-bob').set({
      id: 'upi-bob',
      upiId: 'bob@ybl',
      provider: 'PhonePe',
      verified: true,
      enabled: true,
      verificationStatus: UPI_STATUS.VERIFIED,
    });

    await db.collection('gameMemberships').doc('uid-alice').set({
      uid: 'uid-alice',
      games: {
        GAME_A: { gameId: 'GAME_A', externalAccountId: 'GA-ALICE', verified: true },
        GAME_B: { gameId: 'GAME_B', externalAccountId: 'GB-ALICE', verified: true },
      },
    });
    await db.collection('gameMemberships').doc('uid-alice-device2').set({
      uid: 'uid-alice-device2',
      games: {
        GAME_B: { gameId: 'GAME_B', externalAccountId: 'GB-ALICE-DEV2', verified: true },
      },
    });
    await db.collection('deposits').doc('dep-order-1').set({
      userId: 'uid-alice',
      amountInr: 1000,
      status: 'SUCCESS',
      sourceGame: 'GAME_A',
    });

    const createRes = await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-order-1' }),
    });
    assert.equal(createRes.status, 201);

    // 1. Direct self-acceptance blocked (403)
    const selfDirect = await fetch(`${baseUrl}/api/cross-game/orders/dep-order-1/accept`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId: 'req-self-1' }),
    });
    assert.equal(selfDirect.status, 403);
    const selfDirectJson = await selfDirect.json();
    assert.equal(selfDirectJson.error, 'SELF_ACCEPTANCE_FORBIDDEN');

    // 2. Cross-device linkedUids self-acceptance blocked (403)
    const selfLinked = await fetch(`${baseUrl}/api/cross-game/orders/dep-order-1/accept`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice-new-uid', 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId: 'req-self-linked' }),
    });
    assert.equal(selfLinked.status, 403);
    const selfLinkedJson = await selfLinked.json();
    assert.equal(selfLinkedJson.error, 'SELF_ACCEPTANCE_FORBIDDEN');

    // 3. UID impersonation blocked (403)
    const impersonate = await fetch(`${baseUrl}/api/cross-game/orders/dep-order-1/accept`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-charlie', requestId: 'req-imp' }),
    });
    assert.equal(impersonate.status, 403);

    // 4. Bob without verified GAME_B membership blocked (403)
    const bobNoMember = await fetch(`${baseUrl}/api/cross-game/orders/dep-order-1/accept`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId: 'req-bob-nomem' }),
    });
    assert.equal(bobNoMember.status, 403);

    // Grant Bob verified GAME_B membership
    await db.collection('gameMemberships').doc('uid-bob').set({
      uid: 'uid-bob',
      games: { GAME_B: { gameId: 'GAME_B', externalAccountId: 'GB-BOB', verified: true } },
    });

    // 5. Bob with balanceInr 800 < 1000 blocked with 400 INSUFFICIENT_BALANCE (no negative balance)
    const bobInsuff = await fetch(`${baseUrl}/api/cross-game/orders/dep-order-1/accept`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId: 'req-bob-insuff' }),
    });
    assert.equal(bobInsuff.status, 400);
    const bobInsuffJson = await bobInsuff.json();
    assert.equal(bobInsuffJson.error, 'INSUFFICIENT_BALANCE');
    const bobAfterFail = (await db.collection('users').doc('uid-bob').get()).data();
    assert.equal(bobAfterFail.balanceInr, 800);
    assert.equal(bobAfterFail.reservedWithdrawalInr, 0);

    // Top up Bob to 1200 and accept order -> balanceInr=200, reservedWithdrawalInr=1000
    await db.collection('users').doc('uid-bob').set({ balanceInr: 1200 }, { merge: true });
    const bobAcceptOk = await fetch(`${baseUrl}/api/cross-game/orders/dep-order-1/accept`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId: 'req-bob-ok' }),
    });
    assert.equal(bobAcceptOk.status, 200);
    const acceptJson = await bobAcceptOk.json();
    assert.equal(acceptJson.balanceInr, 200);
    assert.equal(acceptJson.reservedWithdrawalInr, 1000);

    // 6. Pending reserved ₹1000 cannot be withdrawn again via payout (available balanceInr is ₹200 < ₹500)
    const doubleSpendPayout = await fetch(`${baseUrl}/api/wallet/payout`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-bob', amount: 500, upiAccountId: 'upi-bob', requestId: 'req-bob-p2' }),
    });
    assert.equal(doubleSpendPayout.status, 400);

    // 7. Duplicate accept request blocked (409)
    const dupAccept = await fetch(`${baseUrl}/api/cross-game/orders/dep-order-1/accept`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId: 'req-bob-ok' }),
    });
    assert.equal(dupAccept.status, 409);
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});

test('concurrent order acceptances and concurrent withdrawal+accept serialize cleanly without double spend', async () => {
  const { server, baseUrl, db } = await startTestServer();
  try {
    // Race 1: Bob and Charlie concurrently accept the exact same OPEN order
    await db.collection('users').doc('uid-alice').set({ uid: 'uid-alice', balanceInr: 1000, reservedWithdrawalInr: 0 });
    await db.collection('users').doc('uid-bob').set({ uid: 'uid-bob', balanceInr: 2000, reservedWithdrawalInr: 0 });
    await db.collection('users').doc('uid-charlie').set({ uid: 'uid-charlie', balanceInr: 2000, reservedWithdrawalInr: 0 });
    await db.collection('gameMemberships').doc('uid-alice').set({
      uid: 'uid-alice',
      games: { GAME_A: { gameId: 'GAME_A', externalAccountId: 'GA-A', verified: true } },
    });
    await db.collection('gameMemberships').doc('uid-bob').set({
      uid: 'uid-bob',
      games: { GAME_B: { gameId: 'GAME_B', externalAccountId: 'GB-B', verified: true } },
    });
    await db.collection('gameMemberships').doc('uid-charlie').set({
      uid: 'uid-charlie',
      games: { GAME_B: { gameId: 'GAME_B', externalAccountId: 'GB-C', verified: true } },
    });
    await db.collection('deposits').doc('dep-race-1').set({
      userId: 'uid-alice',
      amountInr: 1000,
      status: 'SUCCESS',
      sourceGame: 'GAME_A',
    });
    await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-race-1' }),
    });

    const [rBob, rCharlie] = await Promise.all([
      fetch(`${baseUrl}/api/cross-game/orders/dep-race-1/accept`, {
        method: 'POST',
        headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
        body: JSON.stringify({ requestId: 'race-bob' }),
      }),
      fetch(`${baseUrl}/api/cross-game/orders/dep-race-1/accept`, {
        method: 'POST',
        headers: { Authorization: 'Bearer token-charlie', 'Content-Type': 'application/json' },
        body: JSON.stringify({ requestId: 'race-charlie' }),
      }),
    ]);

    const statuses = [rBob.status, rCharlie.status].sort();
    assert.deepEqual(statuses, [200, 409]);

    const bobData = (await db.collection('users').doc('uid-bob').get()).data();
    const charlieData = (await db.collection('users').doc('uid-charlie').get()).data();
    assert.equal(bobData.reservedWithdrawalInr + charlieData.reservedWithdrawalInr, 1000);
    assert.equal(bobData.balanceInr + charlieData.balanceInr, 3000);

    // Race 2: Charlie (remaining/reset balanceInr: 1200) sends concurrent accept (₹1000) & payout (₹600)
    await db.collection('users').doc('uid-charlie').set({ balanceInr: 1200, reservedWithdrawalInr: 0 }, { merge: true });
    await db.collection('users').doc('uid-charlie').collection('upiAccounts').doc('upi-charlie').set({
      id: 'upi-charlie',
      upiId: 'charlie@ybl',
      provider: 'PhonePe',
      verified: true,
      enabled: true,
      verificationStatus: UPI_STATUS.VERIFIED,
    });
    await db.collection('deposits').doc('dep-race-2').set({
      userId: 'uid-alice',
      amountInr: 1000,
      status: 'SUCCESS',
      sourceGame: 'GAME_A',
    });
    await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-race-2' }),
    });

    const [acceptRes, payoutRes] = await Promise.all([
      fetch(`${baseUrl}/api/cross-game/orders/dep-race-2/accept`, {
        method: 'POST',
        headers: { Authorization: 'Bearer token-charlie', 'Content-Type': 'application/json' },
        body: JSON.stringify({ requestId: 'race-c-accept' }),
      }),
      fetch(`${baseUrl}/api/wallet/payout`, {
        method: 'POST',
        headers: { Authorization: 'Bearer token-charlie', 'Content-Type': 'application/json' },
        body: JSON.stringify({ userId: 'uid-charlie', amount: 600, upiAccountId: 'upi-charlie', requestId: 'race-c-payout' }),
      }),
    ]);

    const dualStatuses = [acceptRes.status, payoutRes.status].sort();
    assert.deepEqual(dualStatuses, [200, 400]);

    const charlieAfter = (await db.collection('users').doc('uid-charlie').get()).data();
    assert.ok(charlieAfter.balanceInr >= 0);
    assert.equal(charlieAfter.balanceInr + charlieAfter.reservedWithdrawalInr, 1200);
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});

test('failure refunds release reservedWithdrawalInr back to balanceInr exactly once for payouts and cross-game orders', async () => {
  const { server, baseUrl, db } = await startTestServer();
  try {
    await db.collection('users').doc('uid-alice').set({ uid: 'uid-alice', balanceInr: 1000, reservedWithdrawalInr: 0 });
    await db.collection('users').doc('uid-bob').set({ uid: 'uid-bob', balanceInr: 1500, reservedWithdrawalInr: 0 });
    await db.collection('users').doc('uid-bob').collection('upiAccounts').doc('upi-bob').set({
      id: 'upi-bob',
      upiId: 'bob@ybl',
      provider: 'PhonePe',
      verified: true,
      enabled: true,
      verificationStatus: UPI_STATUS.VERIFIED,
    });
    await db.collection('gameMemberships').doc('uid-alice').set({
      uid: 'uid-alice',
      games: { GAME_A: { gameId: 'GAME_A', externalAccountId: 'GA-A2', verified: true } },
    });
    await db.collection('gameMemberships').doc('uid-bob').set({
      uid: 'uid-bob',
      games: { GAME_B: { gameId: 'GAME_B', externalAccountId: 'GB-B2', verified: true } },
    });

    // Part A: Cross-game order acceptance -> fail refund once (even with concurrent fail calls)
    await db.collection('deposits').doc('dep-ref-1').set({
      userId: 'uid-alice',
      amountInr: 900,
      status: 'SUCCESS',
      sourceGame: 'GAME_A',
    });
    await fetch(`${baseUrl}/api/cross-game/orders/from-deposit`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ depositId: 'dep-ref-1' }),
    });
    await fetch(`${baseUrl}/api/cross-game/orders/dep-ref-1/accept`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId: 'cgo-tx-1' }),
    });

    const [fail1, fail2] = await Promise.all([
      fetch(`${baseUrl}/api/cross-game/orders/dep-ref-1/fail`, {
        method: 'POST',
        headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
        body: JSON.stringify({ reason: 'Game B settlement timeout' }),
      }),
      fetch(`${baseUrl}/api/cross-game/orders/dep-ref-1/fail`, {
        method: 'POST',
        headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
        body: JSON.stringify({ reason: 'Duplicate webhook retry' }),
      }),
    ]);
    assert.deepEqual([fail1.status, fail2.status].sort(), [200, 409]);

    const bobAfterOrderRefund = (await db.collection('users').doc('uid-bob').get()).data();
    assert.equal(bobAfterOrderRefund.balanceInr, 1500);
    assert.equal(bobAfterOrderRefund.reservedWithdrawalInr, 0);

    // Part B: Wallet payout fail refund once vs completed payout blocking refund
    const payout1 = await fetch(`${baseUrl}/api/wallet/payout`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-bob', amount: 600, upiAccountId: 'upi-bob', requestId: 'wdr-fail-1' }),
    });
    assert.equal(payout1.status, 200);

    const wdrFail1 = await fetch(`${baseUrl}/api/admin/wallet/payouts/wdr-fail-1/fail`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-bob', reason: 'Bank NPCI timeout' }),
    });
    assert.equal(wdrFail1.status, 200);

    // Duplicate fail rejected with 409
    const wdrFailDup = await fetch(`${baseUrl}/api/admin/wallet/payouts/wdr-fail-1/fail`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-bob', reason: 'Retry' }),
    });
    assert.equal(wdrFailDup.status, 409);

    const bobAfterWdrRefund = (await db.collection('users').doc('uid-bob').get()).data();
    assert.equal(bobAfterWdrRefund.balanceInr, 1500);
    assert.equal(bobAfterWdrRefund.reservedWithdrawalInr, 0);

    // Part C: Completed payout permanently debits reservedWithdrawalInr and rejects fail refund
    await fetch(`${baseUrl}/api/wallet/payout`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-bob', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-bob', amount: 500, upiAccountId: 'upi-bob', requestId: 'wdr-comp-1' }),
    });
    const compRes = await fetch(`${baseUrl}/api/admin/wallet/payouts/wdr-comp-1/complete`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-bob', transactionId: 'UTR9988776655' }),
    });
    assert.equal(compRes.status, 200);

    const failAfterComplete = await fetch(`${baseUrl}/api/admin/wallet/payouts/wdr-comp-1/fail`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-bob', reason: 'Attempt refund after completion' }),
    });
    assert.equal(failAfterComplete.status, 409);

    const bobFinal = (await db.collection('users').doc('uid-bob').get()).data();
    assert.equal(bobFinal.balanceInr, 1000);
    assert.equal(bobFinal.reservedWithdrawalInr, 0);
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});

test('settleVerifiedDepositAndReferral is idempotent and respects Firestore read-before-write transaction rules', async () => {
  const { server, config, db } = await startTestServer();
  try {
    await db.collection('users').doc('uid-alice').set({ uid: 'uid-alice', balanceInr: 100, totalDepositsInr: 0 });
    await db.collection('users').doc('uid-referrer').set({ uid: 'uid-referrer', balanceInr: 0, displayName: 'Ref' });
    await db.collection('referrals').doc('ref_uid-alice').set({
      referrerUid: 'uid-referrer',
      referrerName: 'Ref',
      referredDisplayName: 'Alice',
      verifiedCumulativeDepositInr: 9500,
      creditedDepositTxIds: [],
      bonusCredited: false,
      status: 'PENDING_QUALIFICATION',
    });

    const service = createPaymentVerificationService({
      config,
      db,
      FieldValue: { serverTimestamp: () => 'SERVER_TS' },
    });

    // Run twice concurrently for same deposit TX -> must credit ₹1000 once + ₹400 referral bonus once
    await Promise.all([
      service.settleVerifiedDepositAndReferral({ userId: 'uid-alice', transactionId: 'DEP_TX_1001', verifiedAmountInr: 1000 }),
      service.settleVerifiedDepositAndReferral({ userId: 'uid-alice', transactionId: 'DEP_TX_1001', verifiedAmountInr: 1000 }),
    ]);

    const alice = (await db.collection('users').doc('uid-alice').get()).data();
    const ref = (await db.collection('users').doc('uid-referrer').get()).data();
    assert.equal(alice.balanceInr, 1100);
    assert.equal(ref.balanceInr, 400);
  } finally {
    server.closeAllConnections?.();
    server.close();
  }
});
