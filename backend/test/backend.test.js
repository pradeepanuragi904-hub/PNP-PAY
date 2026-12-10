import test from 'node:test';
import assert from 'node:assert/strict';
import { createApp } from '../src/app.js';
import { loadConfig } from '../src/config.js';
import { UPI_STATUS } from '../src/services/upiVerificationService.js';

function createInMemoryFirestore() {
  const store = new Map(); // path -> object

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
                    docs.push({ id: remainder, exists: true, data: () => ({ ...v }) });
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
          docs.push({ id: remainder, exists: true, data: () => ({ ...v }) });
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
          data: () => (val ? { ...val } : undefined),
        };
      },
      async set(data, opts = {}) {
        const prev = opts.merge ? store.get(path) || {} : {};
        store.set(path, { ...prev, ...data });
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
    async runTransaction(fn) {
      const tx = {
        get: (ref) => ref.get(),
        set: (ref, data, opts) => ref.set(data, opts),
      };
      return fn(tx);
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
  return { server, baseUrl, db };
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

    // 4. Duplicate requestId rejected
    const payoutDup = await fetch(`${baseUrl}/api/wallet/payout`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-alice', 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: 'uid-alice', amount: 500, upiAccountId: 'upi-unver', requestId: 'req-2' }),
    });
    assert.equal(payoutDup.status, 409);
  } finally {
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

    // Inject second distinct PNP ID under mobile +919999000011 + email collision@gmail.com -> 409 conflict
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
    // Use uid-owner calling with conflicting mobile+email where direct doc does not exist
    const conflictRes = await fetch(`${baseUrl}/api/auth/recover-identity`, {
      method: 'POST',
      headers: { Authorization: 'Bearer token-admin', 'Content-Type': 'application/json' },
      body: JSON.stringify({ mobile: '+919999000011', email: 'bob@gmail.com' }),
    });
    assert.equal(conflictRes.status, 409);
    const conflictJson = await conflictRes.json();
    assert.equal(conflictJson.conflict, true);
  } finally {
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
    server.close();
  }
});
