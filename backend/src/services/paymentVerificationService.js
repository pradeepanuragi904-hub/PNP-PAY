import crypto from 'node:crypto';
import { UPI_STATUS } from './upiVerificationService.js';

const TX_ID_REGEX = /^[A-Za-z0-9_-]{8,64}$/;
const SAFE_ID_REGEX = /^[A-Za-z0-9_-]{3,128}$/;
const REFERRAL_TARGET_INR = 10000;
const REFERRAL_BONUS_INR = 400;
const MIN_PAYOUT_INR = 500;

export function createPaymentVerificationService({ config, db, FieldValue, fetchImpl = globalThis.fetch }) {
  async function initiateDeposit({ userId, amountInr }) {
    const amount = Number(amountInr);
    if (!Number.isFinite(amount) || amount < 1) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_AMOUNT', message: 'Enter a valid deposit amount of at least ₹1.' },
      };
    }

    // Require genuine PSP checkout credentials — never synthesize fake checkout links
    if (config.razorpay.configured) {
      try {
        const authToken = Buffer.from(`${config.razorpay.keyId}:${config.razorpay.keySecret}`).toString('base64');
        const response = await fetchImpl('https://api.razorpay.com/v1/payment_links', {
          method: 'POST',
          headers: {
            Authorization: `Basic ${authToken}`,
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({
            amount: Math.round(amount * 100),
            currency: 'INR',
            description: `PNP Pay Wallet Pay In (${userId})`,
            reference_id: `wtx-in-${Date.now()}`,
          }),
        });
        const data = await safeJson(response);
        if (response.ok && data?.short_url) {
          const txId = data.id || `wtx-in-${Date.now()}`;
          await db
            .collection('users')
            .doc(userId)
            .collection('walletTransactions')
            .doc(txId)
            .set({
              id: txId,
              type: 'DEPOSIT',
              amount,
              status: 'PENDING',
              gatewayProvider: 'RAZORPAY',
              createdAtEpochMs: Date.now(),
              createdAtLabel: formatEpoch(Date.now()),
            });
          return {
            statusCode: 200,
            body: {
              transactionId: txId,
              paymentUrl: data.short_url,
              status: 'PENDING',
              message: 'Razorpay checkout session created.',
            },
          };
        }
        return {
          statusCode: 502,
          body: {
            error: 'GATEWAY_ERROR',
            message: data?.error?.description || 'Unable to create Razorpay payment link.',
          },
        };
      } catch (err) {
        return {
          statusCode: 503,
          body: {
            error: 'SERVICE_UNAVAILABLE',
            message: `Payment gateway unavailable: ${err?.message || 'network error'}`,
          },
        };
      }
    }

    return {
      statusCode: 503,
      body: {
        error: 'SERVICE_UNAVAILABLE',
        message:
          'Live payment gateway checkout (Razorpay/Cashfree) is not configured on backend. Submit bank/UPI transfer UTR for admin verification.',
      },
    };
  }

  async function verifyDepositStatus({ userId, transactionId }) {
    const cleanTx = String(transactionId || '').trim();
    if (!cleanTx) {
      return {
        statusCode: 400,
        body: { error: 'MISSING_TRANSACTION_ID', message: 'Missing deposit transaction ID.' },
      };
    }

    const txRef = db.collection('users').doc(userId).collection('walletTransactions').doc(cleanTx);
    const txSnap = await txRef.get();
    if (!txSnap.exists) {
      return {
        statusCode: 404,
        body: { error: 'NOT_FOUND', message: `Deposit transaction ${cleanTx} not found.` },
      };
    }
    const txData = txSnap.data() || {};
    if (String(txData.status || '').toUpperCase() === 'SUCCESS') {
      return {
        statusCode: 200,
        body: {
          status: 'VERIFIED',
          transactionId: cleanTx,
          amount: Number(txData.amount || 0),
          createdAt: txData.createdAtLabel || '',
          message: 'Deposit verified.',
        },
      };
    }

    if (config.razorpay.configured && cleanTx.startsWith('plink_')) {
      try {
        const authToken = Buffer.from(`${config.razorpay.keyId}:${config.razorpay.keySecret}`).toString('base64');
        const response = await fetchImpl(`https://api.razorpay.com/v1/payment_links/${encodeURIComponent(cleanTx)}`, {
          headers: { Authorization: `Basic ${authToken}` },
        });
        const data = await safeJson(response);
        if (response.ok && String(data?.status || '').toLowerCase() === 'paid') {
          const verifiedAmount = Number(data?.amount_paid || data?.amount || 0) / 100 || Number(txData.amount || 0);
          await settleVerifiedDepositAndReferral({
            userId,
            transactionId: cleanTx,
            verifiedAmountInr: verifiedAmount,
          });
          return {
            statusCode: 200,
            body: {
              status: 'VERIFIED',
              transactionId: cleanTx,
              amount: verifiedAmount,
              message: 'Deposit verified by Razorpay.',
            },
          };
        }
        if (response.ok && ['cancelled', 'expired'].includes(String(data?.status || '').toLowerCase())) {
          await txRef.set({ status: 'FAILED' }, { merge: true });
          return {
            statusCode: 200,
            body: {
              status: 'FAILED',
              transactionId: cleanTx,
              amount: Number(txData.amount || 0),
              message: 'Deposit payment link expired or cancelled.',
            },
          };
        }
      } catch {
        // Fall through to pending
      }
    }

    return {
      statusCode: 200,
      body: {
        status: String(txData.status || 'PENDING').toUpperCase(),
        transactionId: cleanTx,
        amount: Number(txData.amount || 0),
        message: 'Deposit verification is still pending provider confirmation.',
      },
    };
  }

  async function verifyUtr({ callerUid, transactionId, expectedAmountInr, method }) {
    const cleanTx = String(transactionId || '').trim();
    if (!TX_ID_REGEX.test(cleanTx)) {
      return {
        statusCode: 400,
        body: {
          verified: false,
          duplicate: false,
          message: 'Invalid Transaction ID / UTR format (8-64 alphanumeric characters).',
        },
      };
    }

    // Check global duplicate UTR registry across all deposits & order payments
    const utrRef = db.collection('verifiedUtrRegistry').doc(cleanTx.toUpperCase());
    const existingUtr = await utrRef.get();
    if (existingUtr.exists) {
      return {
        statusCode: 200,
        body: {
          verified: false,
          duplicate: true,
          message: `Duplicate Transaction ID / UTR (${cleanTx}) already recorded.`,
        },
      };
    }

    const depositsDup = await db.collection('deposits').where('transactionId', '==', cleanTx).limit(1).get();
    if (depositsDup.docs.length > 0) {
      return {
        statusCode: 200,
        body: {
          verified: false,
          duplicate: true,
          message: `Duplicate UTR ${cleanTx} already exists in deposit records.`,
        },
      };
    }

    const ordersDup = await db.collection('orderTransactions').where('transactionId', '==', cleanTx).limit(1).get();
    if (ordersDup.docs.length > 0) {
      return {
        statusCode: 200,
        body: {
          verified: false,
          duplicate: true,
          message: `Duplicate UTR ${cleanTx} already exists in order payment records.`,
        },
      };
    }

    // If Razorpay is configured, look up payment matching UTR/RRN or payment ID
    if (config.razorpay.configured && cleanTx.startsWith('pay_')) {
      try {
        const authToken = Buffer.from(`${config.razorpay.keyId}:${config.razorpay.keySecret}`).toString('base64');
        const response = await fetchImpl(`https://api.razorpay.com/v1/payments/${encodeURIComponent(cleanTx)}`, {
          headers: { Authorization: `Basic ${authToken}` },
        });
        const data = await safeJson(response);
        const amountMatch = !expectedAmountInr || Math.abs(Number(data?.amount || 0) / 100 - Number(expectedAmountInr)) < 0.01;
        if (response.ok && data?.status === 'captured' && amountMatch) {
          await utrRef.set({
            transactionId: cleanTx,
            uid: callerUid,
            amountInr: Number(data.amount) / 100,
            method: String(method || ''),
            verifiedAtEpochMs: Date.now(),
          });
          return {
            statusCode: 200,
            body: {
              verified: true,
              duplicate: false,
              message: `Confirmed by Razorpay for payment ${cleanTx}.`,
            },
          };
        }
      } catch {
        // Fall through to manual admin verification
      }
    }

    return {
      statusCode: 200,
      body: {
        verified: false,
        duplicate: false,
        manualAdminRequired: true,
        message: 'UTR is unique and logged. Manual bank statement inspection by admin is required before crediting.',
      },
    };
  }

  async function submitPayout({ userId, amountInr, upiAccountId, requestId }) {
    const amount = roundInr(amountInr);
    if (!Number.isFinite(amount) || amount < MIN_PAYOUT_INR) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_AMOUNT', message: `Minimum withdrawal is ₹${MIN_PAYOUT_INR}.` },
      };
    }
    const cleanReqId = String(requestId || '').trim() || `wdr-${Date.now()}`;
    if (!SAFE_ID_REGEX.test(cleanReqId)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_REQUEST_ID', message: 'Invalid withdrawal requestId format.' },
      };
    }
    const cleanUpiId = String(upiAccountId || '').trim();
    if (!SAFE_ID_REGEX.test(cleanUpiId)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_UPI_ACCOUNT_ID', message: 'Valid upiAccountId is required.' },
      };
    }

    const userRef = db.collection('users').doc(userId);
    const upiRef = userRef.collection('upiAccounts').doc(cleanUpiId);
    const payoutTxRef = userRef.collection('walletTransactions').doc(cleanReqId);
    const wdrRef = db.collection('withdrawals').doc(cleanReqId);
    const ledgerRef = db.collection('walletLedger').doc(`led_res_${cleanReqId}`);

    const txResult = await db.runTransaction(async (tx) => {
      // Read ALL relevant documents before any write
      const existingReq = await tx.get(payoutTxRef);
      const existingWdr = await tx.get(wdrRef);
      const existingLedger = await tx.get(ledgerRef);
      const userSnap = await tx.get(userRef);
      const upiSnap = await tx.get(upiRef);

      if (existingReq.exists || existingWdr.exists || existingLedger.exists) {
        return { errorStatus: 409, errorCode: 'DUPLICATE_REQUEST', message: 'Duplicate withdrawal request blocked.' };
      }

      if (!userSnap.exists) {
        return { errorStatus: 404, errorCode: 'USER_NOT_FOUND', message: 'User wallet record not found.' };
      }
      const userData = userSnap.data() || {};
      if (userData.accountFrozen === true) {
        return { errorStatus: 403, errorCode: 'ACCOUNT_FROZEN', message: 'Account is currently frozen. Withdrawals are suspended.' };
      }

      if (!upiSnap.exists) {
        return { errorStatus: 400, errorCode: 'UPI_NOT_FOUND', message: 'Selected UPI account not found.' };
      }
      const upi = upiSnap.data() || {};
      const now = Date.now();
      const isEnabled = upi.enabled !== false && upi.isEnabled !== false;
      const isVerified = upi.verified === true || upi.isVerified === true;
      const expiresAt = Number(upi.verificationExpiresAtEpochMs || 0);
      const isExpired = expiresAt > 0 && expiresAt <= now;
      const verStatus = String(upi.verificationStatus || '');

      if (!isEnabled) {
        return { errorStatus: 400, errorCode: 'UPI_DISABLED', message: 'Selected UPI ID is disabled. Enable it in Wallet first.' };
      }
      if (isExpired || verStatus === UPI_STATUS.REVERIFICATION_REQUIRED) {
        return {
          errorStatus: 400,
          errorCode: 'UPI_EXPIRED',
          message: 'UPI verification expired. Re-verify your UPI ID before requesting a payout.',
        };
      }
      if (!isVerified || (verStatus && verStatus !== UPI_STATUS.VERIFIED)) {
        return {
          errorStatus: 400,
          errorCode: 'UPI_UNVERIFIED',
          message: 'UPI ID is unverified. Complete UPI verification before requesting a payout.',
        };
      }

      const available = roundInr(userData.balanceInr ?? 0);
      const reserved = roundInr(userData.reservedWithdrawalInr ?? 0);
      if (!Number.isFinite(available) || available < 0 || !Number.isFinite(reserved) || reserved < 0) {
        return { errorStatus: 409, errorCode: 'INVALID_WALLET_STATE', message: 'Wallet balance state is invalid.' };
      }
      if (amount > available + 1e-6) {
        return { errorStatus: 400, errorCode: 'INSUFFICIENT_BALANCE', message: 'Insufficient wallet balance for this payout.' };
      }

      const nextBalance = roundInr(available - amount);
      if (nextBalance < 0) {
        return { errorStatus: 400, errorCode: 'INSUFFICIENT_BALANCE', message: 'Insufficient wallet balance for this payout.' };
      }
      const nextReserved = roundInr(reserved + amount);

      tx.set(
        userRef,
        {
          balanceInr: nextBalance,
          reservedWithdrawalInr: nextReserved,
          updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
        },
        { merge: true },
      );

      const createdAtLabel = formatEpoch(now);
      tx.create(payoutTxRef, {
        id: cleanReqId,
        type: 'PAYOUT',
        amount,
        reservedAmountInr: amount,
        upiAccountId: upi.id || cleanUpiId,
        upiId: upi.upiId || '',
        status: 'PENDING',
        refunded: false,
        settled: false,
        createdAt: createdAtLabel,
        createdAtEpochMs: now,
        note: `${upi.provider || 'UPI'} • ${upi.upiId || ''}`,
      });

      tx.create(ledgerRef, {
        id: `led_res_${cleanReqId}`,
        userId,
        referenceId: cleanReqId,
        entryType: 'WITHDRAWAL_RESERVE',
        direction: 'DEBIT',
        amountInr: amount,
        balanceAfterInr: nextBalance,
        note: `Reserved ₹${amount.toFixed(2)} for withdrawal ${cleanReqId}`,
        createdAt: createdAtLabel,
        createdAtEpochMs: now,
      });

      return {
        errorStatus: null,
        transactionId: cleanReqId,
        balanceInr: nextBalance,
        reservedWithdrawalInr: nextReserved,
      };
    });

    if (txResult.errorStatus) {
      return {
        statusCode: txResult.errorStatus,
        body: { error: txResult.errorCode || 'PAYOUT_REJECTED', message: txResult.message },
      };
    }

    return {
      statusCode: 200,
      body: {
        transactionId: txResult.transactionId,
        balanceInr: txResult.balanceInr,
        reservedWithdrawalInr: txResult.reservedWithdrawalInr,
        status: 'PENDING',
        message: 'Payout request submitted and balance reserved atomically.',
      },
    };
  }

  async function failOrRefundWithdrawal({ targetUserId, requestId, reason = '', actorUid = '', actorEmail = '' }) {
    const cleanUid = String(targetUserId || '').trim();
    const cleanReqId = String(requestId || '').trim();
    if (!SAFE_ID_REGEX.test(cleanUid) || !SAFE_ID_REGEX.test(cleanReqId)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_PARAMS', message: 'Valid userId and requestId are required.' },
      };
    }
    const cleanReason = String(reason || '').trim().slice(0, 300) || 'Withdrawal failed; reserved funds released.';

    const userRef = db.collection('users').doc(cleanUid);
    const payoutTxRef = userRef.collection('walletTransactions').doc(cleanReqId);
    const wdrRef = db.collection('withdrawals').doc(cleanReqId);
    const refundLedgerRef = db.collection('walletLedger').doc(`led_rfd_${cleanReqId}`);

    const txResult = await db.runTransaction(async (tx) => {
      // Read ALL relevant documents before any write
      const payoutTxSnap = await tx.get(payoutTxRef);
      const wdrSnap = await tx.get(wdrRef);
      const refundLedgerSnap = await tx.get(refundLedgerRef);
      const userSnap = await tx.get(userRef);

      if (!payoutTxSnap.exists && !wdrSnap.exists) {
        return { errorStatus: 404, errorCode: 'NOT_FOUND', message: `Withdrawal ${cleanReqId} not found.` };
      }
      if (!userSnap.exists) {
        return { errorStatus: 404, errorCode: 'USER_NOT_FOUND', message: 'User wallet record not found.' };
      }

      const payoutData = payoutTxSnap.exists ? payoutTxSnap.data() || {} : null;
      const wdrData = wdrSnap.exists ? wdrSnap.data() || {} : null;

      if (wdrData && String(wdrData.userId || '') !== cleanUid) {
        return { errorStatus: 403, errorCode: 'OWNERSHIP_MISMATCH', message: 'Withdrawal belongs to a different user.' };
      }
      if (payoutData && String(payoutData.type || '').toUpperCase() !== 'PAYOUT') {
        return { errorStatus: 400, errorCode: 'INVALID_TX_TYPE', message: 'Only payout/withdrawal transactions can be refunded here.' };
      }

      const currentStatus = String(payoutData?.status || wdrData?.status || '').toUpperCase();
      if (
        refundLedgerSnap.exists ||
        payoutData?.refunded === true ||
        wdrData?.refunded === true ||
        ['FAILED', 'REJECTED', 'CANCELLED'].includes(currentStatus)
      ) {
        return {
          errorStatus: 409,
          errorCode: 'ALREADY_REFUNDED',
          message: `Withdrawal ${cleanReqId} has already been refunded/failed.`,
        };
      }
      if (
        payoutData?.settled === true ||
        wdrData?.settled === true ||
        ['SUCCESS', 'COMPLETED', 'WITHDRAWAL_RECEIVED'].includes(currentStatus)
      ) {
        return {
          errorStatus: 409,
          errorCode: 'ALREADY_COMPLETED',
          message: `Completed withdrawal ${cleanReqId} cannot be refunded.`,
        };
      }

      const refundAmount = roundInr(
        payoutData?.reservedAmountInr ?? payoutData?.amount ?? wdrData?.amountInr ?? 0,
      );
      if (!Number.isFinite(refundAmount) || refundAmount <= 0) {
        return { errorStatus: 400, errorCode: 'INVALID_AMOUNT', message: 'Invalid withdrawal refund amount.' };
      }

      const userData = userSnap.data() || {};
      const currentBalance = roundInr(userData.balanceInr ?? 0);
      const currentReserved = roundInr(userData.reservedWithdrawalInr ?? 0);
      if (!Number.isFinite(currentBalance) || currentBalance < 0 || !Number.isFinite(currentReserved)) {
        return { errorStatus: 409, errorCode: 'INVALID_WALLET_STATE', message: 'Wallet balance state is invalid.' };
      }
      if (currentReserved + 1e-6 < refundAmount) {
        return {
          errorStatus: 409,
          errorCode: 'INSUFFICIENT_RESERVED_BALANCE',
          message: `Insufficient reservedWithdrawalInr (₹${currentReserved}) to refund ₹${refundAmount}.`,
        };
      }

      const nextBalance = roundInr(currentBalance + refundAmount);
      const nextReserved = roundInr(Math.max(0, currentReserved - refundAmount));
      const now = Date.now();
      const label = formatEpoch(now);

      tx.set(
        userRef,
        {
          balanceInr: nextBalance,
          reservedWithdrawalInr: nextReserved,
          updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
        },
        { merge: true },
      );

      if (payoutTxSnap.exists) {
        tx.set(
          payoutTxRef,
          {
            status: 'FAILED',
            refunded: true,
            refundedAtEpochMs: now,
            failureReason: cleanReason,
            reviewedByAdminUid: actorUid || null,
            reviewedByAdminEmail: actorEmail || null,
            updatedAtEpochMs: now,
          },
          { merge: true },
        );
      }

      if (wdrSnap.exists) {
        tx.set(
          wdrRef,
          {
            status: 'REJECTED',
            refunded: true,
            refundedAtEpochMs: now,
            rejectionReason: cleanReason,
            reviewedByAdminEmail: actorEmail || null,
            updatedAtEpochMs: now,
          },
          { merge: true },
        );
      }

      tx.create(refundLedgerRef, {
        id: `led_rfd_${cleanReqId}`,
        userId: cleanUid,
        referenceId: cleanReqId,
        entryType: 'WITHDRAWAL_REFUND',
        direction: 'CREDIT',
        amountInr: refundAmount,
        balanceAfterInr: nextBalance,
        note: `Refunded failed withdrawal ${cleanReqId}: ${cleanReason}`,
        createdAt: label,
        createdAtEpochMs: now,
      });

      return {
        errorStatus: null,
        requestId: cleanReqId,
        userId: cleanUid,
        refundedAmountInr: refundAmount,
        balanceInr: nextBalance,
        reservedWithdrawalInr: nextReserved,
      };
    });

    if (txResult.errorStatus) {
      return {
        statusCode: txResult.errorStatus,
        body: { error: txResult.errorCode || 'REFUND_REJECTED', message: txResult.message },
      };
    }

    return {
      statusCode: 200,
      body: {
        requestId: txResult.requestId,
        userId: txResult.userId,
        status: 'FAILED',
        refunded: true,
        refundedAmountInr: txResult.refundedAmountInr,
        balanceInr: txResult.balanceInr,
        reservedWithdrawalInr: txResult.reservedWithdrawalInr,
        message: `Withdrawal ${txResult.requestId} failed and ₹${txResult.refundedAmountInr.toFixed(2)} released to balanceInr.`,
      },
    };
  }

  async function completePayout({ targetUserId, requestId, transactionId, actorUid = '', actorEmail = '' }) {
    const cleanUid = String(targetUserId || '').trim();
    const cleanReqId = String(requestId || '').trim();
    const cleanExtTx = String(transactionId || '').trim();
    if (!SAFE_ID_REGEX.test(cleanUid) || !SAFE_ID_REGEX.test(cleanReqId)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_PARAMS', message: 'Valid userId and requestId are required.' },
      };
    }
    if (!TX_ID_REGEX.test(cleanExtTx)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_TRANSACTION_ID', message: 'Valid settlement transactionId (8-64 chars) is required.' },
      };
    }

    const userRef = db.collection('users').doc(cleanUid);
    const payoutTxRef = userRef.collection('walletTransactions').doc(cleanReqId);
    const debitLedgerRef = db.collection('walletLedger').doc(`led_wdr_comp_${cleanReqId}`);

    const txResult = await db.runTransaction(async (tx) => {
      const payoutTxSnap = await tx.get(payoutTxRef);
      const debitLedgerSnap = await tx.get(debitLedgerRef);
      const userSnap = await tx.get(userRef);

      if (!payoutTxSnap.exists) {
        return { errorStatus: 404, errorCode: 'NOT_FOUND', message: `Payout ${cleanReqId} not found.` };
      }
      if (!userSnap.exists) {
        return { errorStatus: 404, errorCode: 'USER_NOT_FOUND', message: 'User wallet record not found.' };
      }
      const payoutData = payoutTxSnap.data() || {};
      const status = String(payoutData.status || '').toUpperCase();
      if (debitLedgerSnap.exists || payoutData.settled === true || status === 'SUCCESS') {
        return { errorStatus: 409, errorCode: 'ALREADY_COMPLETED', message: `Payout ${cleanReqId} is already completed.` };
      }
      if (payoutData.refunded === true || ['FAILED', 'REJECTED', 'CANCELLED'].includes(status)) {
        return { errorStatus: 409, errorCode: 'ALREADY_REFUNDED', message: `Failed/refunded payout ${cleanReqId} cannot be completed.` };
      }

      const settleAmount = roundInr(payoutData.reservedAmountInr ?? payoutData.amount ?? 0);
      const userData = userSnap.data() || {};
      const currentBalance = roundInr(userData.balanceInr ?? 0);
      const currentReserved = roundInr(userData.reservedWithdrawalInr ?? 0);
      if (currentReserved + 1e-6 < settleAmount) {
        return { errorStatus: 409, errorCode: 'INSUFFICIENT_RESERVED_BALANCE', message: 'Reserved withdrawal balance is insufficient.' };
      }

      const nextReserved = roundInr(Math.max(0, currentReserved - settleAmount));
      const now = Date.now();
      const label = formatEpoch(now);

      tx.set(
        userRef,
        {
          reservedWithdrawalInr: nextReserved,
          updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
        },
        { merge: true },
      );
      tx.set(
        payoutTxRef,
        {
          status: 'SUCCESS',
          settled: true,
          settlementTransactionId: cleanExtTx,
          settledAtEpochMs: now,
          reviewedByAdminUid: actorUid || null,
          reviewedByAdminEmail: actorEmail || null,
          updatedAtEpochMs: now,
        },
        { merge: true },
      );
      tx.create(debitLedgerRef, {
        id: `led_wdr_comp_${cleanReqId}`,
        userId: cleanUid,
        referenceId: cleanReqId,
        entryType: 'WITHDRAWAL_DEBIT',
        direction: 'DEBIT',
        amountInr: settleAmount,
        balanceAfterInr: currentBalance,
        note: `Completed payout ${cleanReqId} (TXN: ${cleanExtTx})`,
        createdAt: label,
        createdAtEpochMs: now,
      });

      return {
        errorStatus: null,
        requestId: cleanReqId,
        userId: cleanUid,
        balanceInr: currentBalance,
        reservedWithdrawalInr: nextReserved,
      };
    });

    if (txResult.errorStatus) {
      return {
        statusCode: txResult.errorStatus,
        body: { error: txResult.errorCode || 'COMPLETE_REJECTED', message: txResult.message },
      };
    }

    return {
      statusCode: 200,
      body: {
        requestId: txResult.requestId,
        userId: txResult.userId,
        status: 'SUCCESS',
        balanceInr: txResult.balanceInr,
        reservedWithdrawalInr: txResult.reservedWithdrawalInr,
        message: `Payout ${txResult.requestId} marked SUCCESS.`,
      },
    };
  }

  async function settleVerifiedDepositAndReferral({ userId, transactionId, verifiedAmountInr }) {
    const cleanTx = String(transactionId || '').trim();
    const amount = roundInr(verifiedAmountInr || 0);
    if (!cleanTx || !Number.isFinite(amount) || amount <= 0) return;

    const userRef = db.collection('users').doc(userId);
    const txRef = userRef.collection('walletTransactions').doc(cleanTx);
    const referralRef = db.collection('referrals').doc(`ref_${userId}`);
    const depositLedgerRef = db.collection('walletLedger').doc(`led_dep_${cleanTx}`);
    const now = Date.now();
    const label = formatEpoch(now);

    await db.runTransaction(async (tx) => {
      // Read ALL relevant docs before any write
      const txSnap = await tx.get(txRef);
      const ledgerSnap = await tx.get(depositLedgerRef);
      const userSnap = await tx.get(userRef);
      const refSnap = await tx.get(referralRef);
      const refDataBefore = refSnap.exists ? refSnap.data() || {} : null;
      const referrerRef = refDataBefore?.referrerUid ? db.collection('users').doc(refDataBefore.referrerUid) : null;
      const referrerSnap = referrerRef ? await tx.get(referrerRef) : null;

      const existingTxStatus = String(txSnap.exists ? txSnap.data()?.status || '' : '').toUpperCase();
      if (ledgerSnap.exists || existingTxStatus === 'SUCCESS') {
        // Already settled — idempotent no-op to prevent double deposit credit
        return;
      }

      const userData = userSnap.exists ? userSnap.data() || {} : {};
      const nextBal = roundInr(Number(userData.balanceInr || 0) + amount);
      const nextDep = roundInr(Number(userData.totalDepositsInr || 0) + amount);

      tx.set(
        txRef,
        {
          id: cleanTx,
          type: 'DEPOSIT',
          amount,
          status: 'SUCCESS',
          createdAtEpochMs: now,
          createdAtLabel: label,
        },
        { merge: true },
      );

      tx.create(depositLedgerRef, {
        id: `led_dep_${cleanTx}`,
        userId,
        referenceId: cleanTx,
        entryType: 'DEPOSIT_CREDIT',
        direction: 'CREDIT',
        amountInr: amount,
        balanceAfterInr: nextBal,
        note: `Verified deposit ${cleanTx}`,
        createdAt: label,
        createdAtEpochMs: now,
      });

      tx.set(
        userRef,
        {
          balanceInr: nextBal,
          totalDepositsInr: nextDep,
          updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
        },
        { merge: true },
      );

      // Accumulate verified cumulative deposit towards ₹10,000 target and settle ₹400 bonus once
      if (refSnap.exists) {
        const refData = refDataBefore;
        const creditedIds = Array.isArray(refData.creditedDepositTxIds) ? refData.creditedDepositTxIds : [];
        if (!creditedIds.includes(cleanTx)) {
          const nextCum = roundInr(Number(refData.verifiedCumulativeDepositInr || 0) + amount);
          const nextCreditedIds = [...creditedIds, cleanTx];
          const shouldSettle =
            refData.bonusCredited !== true &&
            refData.suspiciousFlag !== true &&
            refData.complianceVerified !== false &&
            nextCum >= REFERRAL_TARGET_INR;

          let nextStatus = refData.status || 'PENDING_QUALIFICATION';
          let bonusCredited = refData.bonusCredited === true;
          let bonusTransactionId = refData.bonusTransactionId || null;
          let bonusCreditedAtEpochMs = refData.bonusCreditedAtEpochMs || null;
          const reviewHistory = Array.isArray(refData.reviewHistory) ? [...refData.reviewHistory] : [];

          if (shouldSettle && referrerRef) {
            const referrerData = referrerSnap?.exists ? referrerSnap.data() || {} : {};
            const referrerBal = roundInr(Number(referrerData.balanceInr || 0) + REFERRAL_BONUS_INR);
            const bonusId = `refbonus_${crypto.createHash('sha1').update(`${refSnap.id}:${refData.referrerUid}`).digest('hex').slice(0, 16)}`;

            tx.set(
              referrerRef,
              {
                balanceInr: referrerBal,
                lastReferralBonusId: bonusId,
                updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
              },
              { merge: true },
            );
            tx.set(db.collection('referralBonusLedger').doc(bonusId), {
              id: bonusId,
              referralId: refSnap.id,
              referrerUid: refData.referrerUid,
              referredUid: userId,
              amountInr: REFERRAL_BONUS_INR,
              status: 'SUCCESS',
              createdAtLabel: label,
              createdAtEpochMs: now,
              note: 'Idempotent ₹400 referral bonus upon ₹10,000 cumulative verified deposits',
            });
            tx.set(db.collection('rewardHistory').doc(`rw_${bonusId}`), {
              id: `rw_${bonusId}`,
              rewardTxId: `rw_${bonusId}`,
              userId: refData.referrerUid,
              userName: refData.referrerName || referrerData.displayName || 'PNP Member',
              amountInr: REFERRAL_BONUS_INR,
              rewardDateTime: label,
              createdAtEpochMs: now,
              rewardType: 'Referral Bonus',
              status: 'Credited',
              note: `₹400 bonus for referred user ${refData.referredDisplayName || userId}`,
            });

            nextStatus = 'BONUS_CREDITED';
            bonusCredited = true;
            bonusTransactionId = bonusId;
            bonusCreditedAtEpochMs = now;
            reviewHistory.push({
              action: 'BONUS_SETTLED',
              actorEmail: 'system-backend',
              note: `Auto-settled ₹400 (${bonusId}) at cumulative verified ₹${nextCum}`,
              timestampLabel: label,
              timestampEpochMs: now,
            });
          } else if (nextCum >= REFERRAL_TARGET_INR && !bonusCredited) {
            nextStatus = 'QUALIFIED';
          }

          tx.set(
            referralRef,
            {
              verifiedCumulativeDepositInr: nextCum,
              creditedDepositTxIds: nextCreditedIds,
              status: nextStatus,
              bonusCredited,
              bonusTransactionId,
              bonusCreditedAtEpochMs,
              reviewHistory,
              updatedAtEpochMs: now,
            },
            { merge: true },
          );
        }
      }
    });
  }

  return {
    initiateDeposit,
    verifyDepositStatus,
    verifyUtr,
    submitPayout,
    failOrRefundWithdrawal,
    completePayout,
    settleVerifiedDepositAndReferral,
  };
}

function roundInr(value) {
  return Math.round(Number(value || 0) * 100) / 100;
}

function formatEpoch(epochMs) {
  return new Date(epochMs).toISOString().replace('T', ' ').slice(0, 16);
}

async function safeJson(response) {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
