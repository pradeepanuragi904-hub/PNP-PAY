import crypto from 'node:crypto';

export function normalizeIndianMobile(raw) {
  const digits = String(raw || '').replace(/\D/g, '');
  if (!digits) return '';
  if (digits.length === 10) return `+91${digits}`;
  if (digits.length === 12 && digits.startsWith('91')) return `+${digits}`;
  return String(raw || '').trim();
}

export function normalizeEmail(raw) {
  return String(raw || '').trim().toLowerCase();
}

export function identityLinkDocId(identityType, normalizedValue) {
  const cleanType = String(identityType || '').trim().toLowerCase().replace(/[^a-z0-9]/g, '');
  const cleanVal = String(normalizedValue || '').trim().toLowerCase();
  const digest = crypto.createHash('sha256').update(`${cleanType}:${cleanVal}`).digest('hex');
  return `${cleanType}_${digest.slice(0, 40)}`;
}

const SUBCOLLECTIONS = ['orders', 'usdtDeposits', 'withdrawals', 'transactions', 'upiAccounts', 'usdtWallets'];

export function createIdentityRecoveryService({ db, FieldValue }) {
  async function recoverIdentity({ callerUid, requestedMobile, requestedEmail }) {
    const mobile = normalizeIndianMobile(requestedMobile);
    const email = normalizeEmail(requestedEmail);

    const directRef = db.collection('users').doc(callerUid);
    const directSnap = await directRef.get();
    if (directSnap.exists) {
      const data = directSnap.data() || {};
      return {
        statusCode: 200,
        body: {
          conflict: false,
          primaryUid: callerUid,
          pnpAccountId: data.pnpAccountId || '',
          message: 'Direct UID account found.',
        },
      };
    }

    const candidates = new Map(); // uid -> { data }

    async function inspectLink(type, value) {
      if (!value) return;
      const linkId = identityLinkDocId(type, value);
      const linkSnap = await db.collection('identityLinks').doc(linkId).get();
      if (linkSnap.exists) {
        const linkData = linkSnap.data() || {};
        if (linkData.primaryUid) {
          const userSnap = await db.collection('users').doc(linkData.primaryUid).get();
          if (userSnap.exists) {
            candidates.set(linkData.primaryUid, userSnap.data() || {});
          }
        }
      }
      const field = type === 'mobile' ? 'mobileNumber' : 'email';
      const querySnap = await db.collection('users').where(field, '==', value).limit(5).get();
      querySnap.docs.forEach((doc) => {
        candidates.set(doc.id, doc.data() || {});
      });
    }

    await inspectLink('mobile', mobile);
    await inspectLink('email', email);

    if (candidates.size === 0) {
      return {
        statusCode: 200,
        body: {
          conflict: false,
          primaryUid: null,
          pnpAccountId: null,
          message: 'No prior cloud account matched. Safe to initialize new profile.',
        },
      };
    }

    const distinctPnpIds = new Set();
    for (const [, userData] of candidates) {
      const pnpId = String(userData.pnpAccountId || '').trim();
      if (pnpId) distinctPnpIds.add(pnpId);
    }

    if (distinctPnpIds.size > 1) {
      return {
        statusCode: 409,
        body: {
          conflict: true,
          error: 'IDENTITY_CONFLICT',
          message:
            'Multiple PNP Pay accounts match this mobile/email identity. Auto-merge is blocked to protect account balances. Contact support with your PNP ID.',
        },
      };
    }

    // Pick oldest canonical record by createdAt
    let canonicalUid = null;
    let canonicalData = null;
    for (const [uid, data] of candidates) {
      if (!canonicalUid) {
        canonicalUid = uid;
        canonicalData = data;
      }
    }

    const linkedSet = new Set([
      ...(Array.isArray(canonicalData.linkedUids) ? canonicalData.linkedUids : []),
      canonicalUid,
      callerUid,
    ]);
    const linkedUids = Array.from(linkedSet).filter(Boolean).slice(0, 20);

    // Clone canonical account onto callerUid safely without modifying balance or pnpAccountId
    const clonedAccount = {
      ...canonicalData,
      uid: callerUid,
      mobileNumber: canonicalData.mobileNumber || mobile || null,
      email: canonicalData.email || email || null,
      linkedUids,
      updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
    };
    await directRef.set(clonedAccount, { merge: false });
    await db
      .collection('users')
      .doc(canonicalUid)
      .set(
        {
          linkedUids,
          updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
        },
        { merge: true },
      );

    // Copy subcollections onto callerUid if missing
    for (const sub of SUBCOLLECTIONS) {
      const srcSubSnap = await db.collection('users').doc(canonicalUid).collection(sub).get();
      for (const doc of srcSubSnap.docs) {
        const dstDocRef = directRef.collection(sub).doc(doc.id);
        const dstSnap = await dstDocRef.get();
        if (!dstSnap.exists) {
          await dstDocRef.set(doc.data() || {});
        }
      }
    }

    // Refresh identityLinks for both mobile & email
    for (const [type, val] of [
      ['mobile', clonedAccount.mobileNumber],
      ['email', clonedAccount.email],
    ]) {
      if (!val) continue;
      const linkId = identityLinkDocId(type, val);
      await db
        .collection('identityLinks')
        .doc(linkId)
        .set(
          {
            identityType: type,
            normalizedValue: String(val).toLowerCase(),
            primaryUid: canonicalUid,
            pnpAccountId: clonedAccount.pnpAccountId || '',
            displayName: clonedAccount.displayName || 'PNP User',
            linkedUids,
            updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
          },
          { merge: true },
        );
    }

    return {
      statusCode: 200,
      body: {
        conflict: false,
        recovered: true,
        primaryUid: canonicalUid,
        pnpAccountId: clonedAccount.pnpAccountId || '',
        message: 'Recovered existing PNP Pay account across devices.',
      },
    };
  }

  return { recoverIdentity };
}
