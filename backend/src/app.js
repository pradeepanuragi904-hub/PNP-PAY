import cors from 'cors';
import express from 'express';
import { createAuthMiddleware } from './middleware/auth.js';
import { createCrossGameOrderService } from './services/crossGameOrderService.js';
import { createIdentityRecoveryService } from './services/identityRecoveryService.js';
import { createPaymentVerificationService } from './services/paymentVerificationService.js';
import { createUpiVerificationService, UPI_STATUS } from './services/upiVerificationService.js';

const UPI_REGEX = /^[\w.-]+@[\w.-]+$/;

export function createApp({
  config,
  firebase,
  fetchImpl = globalThis.fetch,
}) {
  const { db, FieldValue, verifyIdToken } = firebase;
  const app = express();

  app.use(
    cors({
      origin(origin, cb) {
        if (!origin || config.allowedOrigins.includes('*') || config.allowedOrigins.includes(origin)) {
          return cb(null, true);
        }
        return cb(null, false);
      },
      credentials: true,
    }),
  );
  app.use(express.json({ limit: '1mb' }));

  const { requireFirebaseAuth, resolveAuthorizedTargetUid, requireAdminAuth, checkIsAdmin } = createAuthMiddleware({
    verifyIdToken,
    primaryAdminEmail: config.primaryAdminEmail,
    db,
  });

  const upiVerifier = createUpiVerificationService({ config, fetchImpl });
  const paymentService = createPaymentVerificationService({ config, db, FieldValue, fetchImpl });
  const recoveryService = createIdentityRecoveryService({ db, FieldValue });
  const crossGameService = createCrossGameOrderService({ db, FieldValue });

  // Healthcheck
  app.get('/health', (_req, res) => {
    res.json({
      ok: true,
      service: 'pnp-pay-backend',
      firebaseProjectId: config.firebaseProjectId,
      firestoreDatabaseId: config.firestoreDatabaseId,
      pspConfigured: Boolean(config.razorpay.configured || config.cashfree.configured),
    });
  });

  // Identity recovery (prevents cross-UID overwrite & enforces 409 on account collisions)
  app.post('/api/auth/recover-identity', requireFirebaseAuth, async (req, res) => {
    try {
      const mobile = req.body?.mobile || req.authUser.phoneNumber || '';
      const email = req.body?.email || req.authUser.email || '';
      const result = await recoveryService.recoverIdentity({
        callerUid: req.authUser.uid,
        requestedMobile: mobile,
        requestedEmail: email,
      });
      return res.status(result.statusCode).json(result.body);
    } catch (err) {
      return res.status(500).json({
        error: 'RECOVERY_ERROR',
        message: err?.message || 'Unable to verify cloud identity links.',
      });
    }
  });

  // Fetch wallet state (balance, UPI accounts, wallet transactions)
  app.get('/api/wallet', requireFirebaseAuth, async (req, res) => {
    const uid = resolveAuthorizedTargetUid(req, res);
    if (!uid) return;
    try {
      const userSnap = await db.collection('users').doc(uid).get();
      const userData = userSnap.exists ? userSnap.data() || {} : {};
      const upiSnap = await db.collection('users').doc(uid).collection('upiAccounts').get();
      const txSnap = await db.collection('users').doc(uid).collection('walletTransactions').get();

      const now = Date.now();
      const upiAccounts = upiSnap.docs.map((doc) => {
        const d = doc.data() || {};
        const expiresAt = d.verificationExpiresAtEpochMs || null;
        const expired = Boolean(expiresAt && expiresAt <= now);
        const verified = d.verified === true && !expired;
        let verificationStatus = d.verificationStatus || (verified ? UPI_STATUS.VERIFIED : UPI_STATUS.NOT_VERIFIED);
        if (expired && d.verified === true) {
          verificationStatus = UPI_STATUS.REVERIFICATION_REQUIRED;
        }
        return {
          id: doc.id,
          provider: d.provider || 'PhonePe',
          upiId: d.upiId || '',
          isVerified: verified,
          isEnabled: d.enabled !== false,
          verificationStatus,
          verifiedAtEpochMs: d.verifiedAtEpochMs || null,
          verificationExpiresAtEpochMs: expiresAt,
          verificationProvider: d.verificationProvider || '',
          verificationMessage: d.verificationMessage || '',
        };
      });

      const transactions = txSnap.docs
        .map((doc) => {
          const d = doc.data() || {};
          return {
            id: doc.id,
            type: d.type || 'DEPOSIT',
            amount: Number(d.amount || 0),
            status: d.status || 'PENDING',
            createdAt: d.createdAtLabel || d.createdAt || '',
            createdAtEpochMs: Number(d.createdAtEpochMs || 0),
          };
        })
        .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs);

      return res.json({
        balance: Number(userData.balanceInr || 0),
        reservedWithdrawalInr: Number(userData.reservedWithdrawalInr || 0),
        upiAccounts,
        transactions,
      });
    } catch (err) {
      return res.status(500).json({ error: 'WALLET_FETCH_FAILED', message: err?.message || 'Wallet load failed.' });
    }
  });

  // Save UPI account directly (starts as NOT_VERIFIED unless explicitly verified by PSP)
  app.post('/api/wallet/upi', requireFirebaseAuth, async (req, res) => {
    const uid = resolveAuthorizedTargetUid(req, res);
    if (!uid) return;
    const provider = String(req.body?.provider || 'PhonePe').trim().slice(0, 40);
    const upiId = String(req.body?.upiId || '').trim();
    if (!UPI_REGEX.test(upiId) || upiId.length < 3 || upiId.length > 100) {
      return res.status(400).json({ error: 'INVALID_UPI', message: 'Enter a valid UPI ID (example: name@upi).' });
    }

    try {
      const docId = `upi-${Date.now()}-${Math.floor(100 + Math.random() * 899)}`;
      const msg = 'UPI ID saved as Not Verified. Tap Verify when ready for live PSP check.';
      await db
        .collection('users')
        .doc(uid)
        .collection('upiAccounts')
        .doc(docId)
        .set({
          id: docId,
          userId: uid,
          provider,
          upiId,
          verified: false,
          enabled: true,
          verificationStatus: UPI_STATUS.NOT_VERIFIED,
          verificationProvider: '',
          verificationMessage: msg,
          createdAtEpochMs: Date.now(),
        });

      return res.status(201).json({
        id: docId,
        provider,
        upiId,
        verified: false,
        verificationStatus: UPI_STATUS.NOT_VERIFIED,
        message: msg,
      });
    } catch (err) {
      return res.status(500).json({ error: 'SAVE_UPI_FAILED', message: err?.message || 'Failed to save UPI ID.' });
    }
  });

  // Verify UPI ID via real PSP API (Razorpay / Cashfree)
  app.post('/api/wallet/upi/verify', requireFirebaseAuth, async (req, res) => {
    const uid = resolveAuthorizedTargetUid(req, res);
    if (!uid) return;
    const upiAccountId = String(req.body?.upiAccountId || '').trim();
    const upiId = String(req.body?.upiId || '').trim();
    const provider = String(req.body?.provider || 'UPI').trim();

    if (!upiAccountId) {
      return res.status(400).json({ error: 'MISSING_UPI_ID', message: 'upiAccountId is required.' });
    }

    try {
      const outcome = await upiVerifier.verifyVpa({ upiId, provider });
      const now = Date.now();
      const upiRef = db.collection('users').doc(uid).collection('upiAccounts').doc(upiAccountId);
      const patch = {
        verified: outcome.verified,
        verificationStatus: outcome.verificationStatus,
        verifiedAtEpochMs: outcome.verified ? now : null,
        verificationExpiresAtEpochMs: outcome.verificationExpiresAtEpochMs,
        verificationProvider: outcome.verificationProvider,
        verificationMessage: outcome.message,
        updatedAtEpochMs: now,
      };
      const existingSnap = await upiRef.get();
      if (existingSnap.exists) {
        await upiRef.set(patch, { merge: true });
      }

      return res.status(outcome.httpStatus).json({
        upiAccountId,
        verified: outcome.verified,
        verificationStatus: outcome.verificationStatus,
        verificationProvider: outcome.verificationProvider,
        verificationExpiresAtEpochMs: outcome.verificationExpiresAtEpochMs,
        message: outcome.message,
      });
    } catch (err) {
      return res.status(500).json({ error: 'VERIFY_UPI_ERROR', message: err?.message || 'Verification failed.' });
    }
  });

  // Toggle UPI Enable/Disable
  app.patch('/api/wallet/upi/:id', requireFirebaseAuth, async (req, res) => {
    const uid = resolveAuthorizedTargetUid(req, res);
    if (!uid) return;
    const upiAccountId = String(req.params.id || '').trim();
    const enabled = req.body?.enabled !== false;
    try {
      const ref = db.collection('users').doc(uid).collection('upiAccounts').doc(upiAccountId);
      const snap = await ref.get();
      if (!snap.exists) {
        return res.status(404).json({ error: 'NOT_FOUND', message: 'Saved UPI ID not found.' });
      }
      await ref.set({ enabled, updatedAtEpochMs: Date.now() }, { merge: true });
      return res.json({ id: upiAccountId, enabled, message: enabled ? 'UPI ID enabled.' : 'UPI ID disabled.' });
    } catch (err) {
      return res.status(500).json({ error: 'UPDATE_UPI_FAILED', message: err?.message || 'Update failed.' });
    }
  });

  // Delete UPI ID
  app.delete('/api/wallet/upi/:id', requireFirebaseAuth, async (req, res) => {
    const uid = resolveAuthorizedTargetUid(req, res);
    if (!uid) return;
    const upiAccountId = String(req.params.id || '').trim();
    try {
      const ref = db.collection('users').doc(uid).collection('upiAccounts').doc(upiAccountId);
      await ref.delete();
      return res.json({ id: upiAccountId, deleted: true, message: 'UPI ID removed.' });
    } catch (err) {
      return res.status(500).json({ error: 'DELETE_UPI_FAILED', message: err?.message || 'Delete failed.' });
    }
  });

  // Initiate Pay In
  app.post('/api/wallet/deposit', requireFirebaseAuth, async (req, res) => {
    const uid = resolveAuthorizedTargetUid(req, res);
    if (!uid) return;
    const result = await paymentService.initiateDeposit({
      userId: uid,
      amountInr: req.body?.amount,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Verify Pay In status
  app.get('/api/wallet/deposit/verify', requireFirebaseAuth, async (req, res) => {
    const uid = resolveAuthorizedTargetUid(req, res);
    if (!uid) return;
    const result = await paymentService.verifyDepositStatus({
      userId: uid,
      transactionId: req.query?.transactionId,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Atomic Payout (blocks disabled/unverified/expired UPI)
  app.post('/api/wallet/payout', requireFirebaseAuth, async (req, res) => {
    const uid = resolveAuthorizedTargetUid(req, res);
    if (!uid) return;
    const result = await paymentService.submitPayout({
      userId: uid,
      amountInr: req.body?.amount,
      upiAccountId: req.body?.upiAccountId,
      requestId: req.body?.requestId,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Verify bank/UPI UTR & prevent duplicates
  app.post('/payments/verify-utr', requireFirebaseAuth, async (req, res) => {
    const result = await paymentService.verifyUtr({
      callerUid: req.authUser.uid,
      transactionId: req.body?.transactionId,
      expectedAmountInr: req.body?.expectedAmountInr,
      method: req.body?.method,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Admin Referral History Audit Query
  app.get('/api/admin/referrals', requireFirebaseAuth, requireAdminAuth, async (req, res) => {
    try {
      const snap = await db.collection('referrals').get();
      const statusFilter = String(req.query?.status || '').trim().toUpperCase();
      const queryText = String(req.query?.q || '').trim().toLowerCase();

      const items = snap.docs
        .map((doc) => ({ id: doc.id, ...(doc.data() || {}) }))
        .filter((item) => {
          if (statusFilter && statusFilter !== 'ALL' && String(item.status || '').toUpperCase() !== statusFilter) {
            return false;
          }
          if (queryText) {
            const haystack = [
              item.id,
              item.referrerPnpId,
              item.referrerName,
              item.referrerCode,
              item.referredPnpId,
              item.referredDisplayName,
              item.bonusTransactionId,
            ]
              .join(' ')
              .toLowerCase();
            return haystack.includes(queryText);
          }
          return true;
        });

      return res.json({ count: items.length, referrals: items });
    } catch (err) {
      return res.status(500).json({ error: 'ADMIN_REFERRALS_FAILED', message: err?.message || 'Query failed.' });
    }
  });

  // Admin: Fail / refund a pending payout or withdrawal exactly once (releases reservedWithdrawalInr -> balanceInr)
  app.post('/api/admin/wallet/payouts/:requestId/fail', requireFirebaseAuth, requireAdminAuth, async (req, res) => {
    const result = await paymentService.failOrRefundWithdrawal({
      targetUserId: req.body?.userId,
      requestId: req.params?.requestId,
      reason: req.body?.reason,
      actorUid: req.authUser.uid,
      actorEmail: req.authUser.email,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Admin: Complete a pending payout once (debits reservedWithdrawalInr permanently)
  app.post('/api/admin/wallet/payouts/:requestId/complete', requireFirebaseAuth, requireAdminAuth, async (req, res) => {
    const result = await paymentService.completePayout({
      targetUserId: req.body?.userId,
      requestId: req.params?.requestId,
      transactionId: req.body?.transactionId,
      actorUid: req.authUser.uid,
      actorEmail: req.authUser.email,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Cross-game: Read caller's verified game memberships
  app.get('/api/cross-game/membership', requireFirebaseAuth, async (req, res) => {
    const uid = resolveAuthorizedTargetUid(req, res);
    if (!uid) return;
    const result = await crossGameService.getGameMembership({ uid });
    return res.status(result.statusCode).json(result.body);
  });

  // Admin: Bind & verify a user's GAME_A or GAME_B membership account mapping
  app.put('/api/admin/games/memberships/:uid', requireFirebaseAuth, requireAdminAuth, async (req, res) => {
    const result = await crossGameService.upsertGameMembership({
      targetUid: req.params?.uid,
      gameId: req.body?.gameId,
      externalAccountId: req.body?.externalAccountId,
      verified: req.body?.verified !== false,
      actorUid: req.authUser.uid,
      actorEmail: req.authUser.email,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Cross-game: List orders
  app.get('/api/cross-game/orders', requireFirebaseAuth, async (req, res) => {
    const result = await crossGameService.listCrossGameOrders({
      callerUid: req.authUser.uid,
      statusFilter: req.query?.status,
      targetGameFilter: req.query?.targetGame,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Cross-game: Create target-game order from a verified deposit (Game A -> Game B; reverse strictly gated)
  app.post('/api/cross-game/orders/from-deposit', requireFirebaseAuth, async (req, res) => {
    const isAdmin = await checkIsAdmin(req.authUser);
    const result = await crossGameService.createOrderFromVerifiedDeposit({
      depositId: req.body?.depositId,
      callerUid: req.authUser.uid,
      isAdmin,
      requestedTargetGame: req.body?.targetGame,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Cross-game: Accept an open order securely (blocks self-acceptance, verifies membership & reserves balanceInr)
  app.post('/api/cross-game/orders/:orderId/accept', requireFirebaseAuth, async (req, res) => {
    const requestedUid = String(req.body?.userId || req.query?.userId || '').trim();
    if (requestedUid && requestedUid !== req.authUser.uid) {
      return res.status(403).json({
        error: 'FORBIDDEN',
        message: 'Authenticated user does not match requested userId.',
      });
    }
    const result = await crossGameService.acceptCrossGameOrder({
      orderId: req.params?.orderId,
      callerUid: req.authUser.uid,
      requestId: req.body?.requestId,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Admin: Fail / cancel a cross-game order (releases reservedWithdrawalInr back to balanceInr once)
  app.post('/api/cross-game/orders/:orderId/fail', requireFirebaseAuth, requireAdminAuth, async (req, res) => {
    const result = await crossGameService.failCrossGameOrder({
      orderId: req.params?.orderId,
      reason: req.body?.reason,
      actorUid: req.authUser.uid,
      actorEmail: req.authUser.email,
    });
    return res.status(result.statusCode).json(result.body);
  });

  // Admin: Complete an accepted cross-game order once
  app.post('/api/cross-game/orders/:orderId/complete', requireFirebaseAuth, requireAdminAuth, async (req, res) => {
    const result = await crossGameService.completeCrossGameOrder({
      orderId: req.params?.orderId,
      settlementRef: req.body?.settlementRef,
      actorUid: req.authUser.uid,
      actorEmail: req.authUser.email,
    });
    return res.status(result.statusCode).json(result.body);
  });

  return app;
}
