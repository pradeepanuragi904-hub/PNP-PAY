import crypto from 'node:crypto';
import { UPI_STATUS } from './upiVerificationService.js';

const TX_ID_REGEX = /^[A-Za-z0-9_-]{8,64}$/;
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
    const amount = Number(amountInr);
    if (!Number.isFinite(amount) || amount < MIN_PAYOUT_INR) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_AMOUNT', message: `Minimum withdrawal is ₹${MIN_PAYOUT_INR}.` },
      };
    }
    const cleanReqId = String(requestId || '').trim() || `wdr-${Date.now()}`;
    const userRef = db.collection('users').doc(userId);
    const upiRef = userRef.collection('upiAccounts').doc(String(upiAccountId || '').trim());
    const payoutTxRef = userRef.collection('walletTransactions').doc(cleanReqId);

    const txResult = await db.runTransaction(async (tx) => {
      const existingReq = await tx.get(payoutTxRef);
      if (existingReq.exists) {
        return { errorStatus: 409, message: 'Duplicate withdrawal request blocked.' };
      }

      const userSnap = await tx.get(userRef);
      if (!userSnap.exists) {
        return { errorStatus: 404, message: 'User wallet record not found.' };
      }
      const userData = userSnap.data() || {};
      if (userData.accountFrozen === true) {
        return { errorStatus: 403, message: 'Account is currently frozen. Withdrawals are suspended.' };
      }

      const upiSnap = await tx.get(upiRef);
      if (!upiSnap.exists) {
        return { errorStatus: 400, message: 'Selected UPI account not found.' };
      }
      const upi = upiSnap.data() || {};
      const now = Date.now();
      const isEnabled = upi.enabled !== false && upi.isEnabled !== false;
      const isVerified = upi.verified === true || upi.isVerified === true;
      const expiresAt = Number(upi.verificationExpiresAtEpochMs || 0);
      const isExpired = expiresAt > 0 && expiresAt <= now;
      const verStatus = String(upi.verificationStatus || '');

      if (!isEnabled) {
        return { errorStatus: 400, message: 'Selected UPI ID is disabled. Enable it in Wallet first.' };
      }
      if (isExpired || verStatus === UPI_STATUS.REVERIFICATION_REQUIRED) {
        return {
          errorStatus: 400,
          message: 'UPI verification expired. Re-verify your UPI ID before requesting a payout.',
        };
      }
      if (!isVerified || (verStatus && verStatus !== UPI_STATUS.VERIFIED)) {
        return {
          errorStatus: 400,
          message: 'UPI ID is unverified. Complete UPI verification before requesting a payout.',
        };
      }

      const available = Number(userData.balanceInr || 0);
      if (amount > available + 1e-6) {
        return { errorStatus: 400, message: 'Insufficient wallet balance for this payout.' };
      }

      const nextBalance = Math.round((available - amount) * 100) / 100;
      const nextReserved = Math.round((Number(userData.reservedWithdrawalInr || 0) + amount) * 100) / 100;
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
      tx.set(payoutTxRef, {
        id: cleanReqId,
        type: 'PAYOUT',
        amount,
        upiAccountId: upi.id || upiAccountId,
        upiId: upi.upiId || '',
        status: 'PENDING',
        createdAt: createdAtLabel,
        createdAtEpochMs: now,
        note: `${upi.provider || 'UPI'} • ${upi.upiId || ''}`,
      });

      return {
        errorStatus: null,
        transactionId: cleanReqId,
        balanceInr: nextBalance,
      };
    });

    if (txResult.errorStatus) {
      return {
        statusCode: txResult.errorStatus,
        body: { error: 'PAYOUT_REJECTED', message: txResult.message },
      };
    }

    return {
      statusCode: 200,
      body: {
        transactionId: txResult.transactionId,
        balanceInr: txResult.balanceInr,
        status: 'PENDING',
        message: 'Payout request submitted and balance reserved atomically.',
      },
    };
  }

  async function settleVerifiedDepositAndReferral({ userId, transactionId, verifiedAmountInr }) {
    const cleanTx = String(transactionId || '').trim();
    const amount = Number(verifiedAmountInr || 0);
    if (!cleanTx || !Number.isFinite(amount) || amount <= 0) return;

    const userRef = db.collection('users').doc(userId);
    const txRef = userRef.collection('walletTransactions').doc(cleanTx);
    const referralRef = db.collection('referrals').doc(`ref_${userId}`);
    const now = Date.now();
    const label = formatEpoch(now);

    await db.runTransaction(async (tx) => {
      const userSnap = await tx.get(userRef);
      const userData = userSnap.exists ? userSnap.data() || {} : {};
      const nextBal = Math.round((Number(userData.balanceInr || 0) + amount) * 100) / 100;
      const nextDep = Math.round((Number(userData.totalDepositsInr || 0) + amount) * 100) / 100;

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
      const refSnap = await tx.get(referralRef);
      if (refSnap.exists) {
        const refData = refSnap.data() || {};
        const creditedIds = Array.isArray(refData.creditedDepositTxIds) ? refData.creditedDepositTxIds : [];
        if (!creditedIds.includes(cleanTx)) {
          const nextCum = Math.round((Number(refData.verifiedCumulativeDepositInr || 0) + amount) * 100) / 100;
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

          if (shouldSettle && refData.referrerUid) {
            const referrerRef = db.collection('users').doc(refData.referrerUid);
            const referrerSnap = await tx.get(referrerRef);
            const referrerData = referrerSnap.exists ? referrerSnap.data() || {} : {};
            const referrerBal = Math.round((Number(referrerData.balanceInr || 0) + REFERRAL_BONUS_INR) * 100) / 100;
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
    settleVerifiedDepositAndReferral,
  };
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
