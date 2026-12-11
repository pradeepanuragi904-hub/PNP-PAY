const SAFE_ID_REGEX = /^[A-Za-z0-9_-]{3,128}$/;

export const GAMES = {
  GAME_A: 'GAME_A',
  GAME_B: 'GAME_B',
};

export const CROSS_GAME_ORDER_STATUS = {
  OPEN: 'OPEN',
  ACCEPTED: 'ACCEPTED',
  COMPLETED: 'COMPLETED',
  FAILED: 'FAILED',
  CANCELLED: 'CANCELLED',
};

export function createCrossGameOrderService({ db, FieldValue }) {
  async function upsertGameMembership({
    targetUid,
    gameId,
    externalAccountId,
    verified = true,
    actorUid = '',
    actorEmail = '',
  }) {
    const cleanUid = String(targetUid || '').trim();
    const cleanGame = normalizeGame(gameId);
    const cleanExtId = String(externalAccountId || '').trim();
    if (!SAFE_ID_REGEX.test(cleanUid)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_UID', message: 'Valid target user ID is required.' },
      };
    }
    if (!cleanGame) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_GAME', message: 'gameId must be GAME_A or GAME_B.' },
      };
    }
    if (cleanExtId.length < 2 || cleanExtId.length > 128) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_GAME_ACCOUNT', message: 'Valid externalAccountId is required.' },
      };
    }

    const userRef = db.collection('users').doc(cleanUid);
    const membershipRef = db.collection('gameMemberships').doc(cleanUid);
    const now = Date.now();

    const txResult = await db.runTransaction(async (tx) => {
      const userSnap = await tx.get(userRef);
      const memberSnap = await tx.get(membershipRef);
      if (!userSnap.exists) {
        return { errorStatus: 404, errorCode: 'USER_NOT_FOUND', message: `User ${cleanUid} not found.` };
      }

      const existing = memberSnap.exists ? memberSnap.data() || {} : {};
      const existingGames = existing.games && typeof existing.games === 'object' ? { ...existing.games } : {};
      existingGames[cleanGame] = {
        gameId: cleanGame,
        externalAccountId: cleanExtId,
        verified: Boolean(verified),
        verifiedByUid: actorUid || null,
        verifiedByEmail: actorEmail || null,
        verifiedAtEpochMs: now,
      };

      tx.set(
        membershipRef,
        {
          uid: cleanUid,
          games: existingGames,
          updatedAtEpochMs: now,
        },
        { merge: true },
      );

      return {
        errorStatus: null,
        uid: cleanUid,
        games: existingGames,
      };
    });

    if (txResult.errorStatus) {
      return {
        statusCode: txResult.errorStatus,
        body: { error: txResult.errorCode, message: txResult.message },
      };
    }

    return {
      statusCode: 200,
      body: {
        uid: txResult.uid,
        games: txResult.games,
        message: `Updated ${cleanGame} membership for ${txResult.uid}.`,
      },
    };
  }

  async function getGameMembership({ uid }) {
    const cleanUid = String(uid || '').trim();
    if (!SAFE_ID_REGEX.test(cleanUid)) {
      return { statusCode: 400, body: { error: 'INVALID_UID', message: 'Valid UID required.' } };
    }
    const snap = await db.collection('gameMemberships').doc(cleanUid).get();
    const data = snap.exists ? snap.data() || {} : {};
    return {
      statusCode: 200,
      body: {
        uid: cleanUid,
        games: data.games && typeof data.games === 'object' ? data.games : {},
      },
    };
  }

  async function listCrossGameOrders({ callerUid, statusFilter = '', targetGameFilter = '' }) {
    const cleanStatus = String(statusFilter || '').trim().toUpperCase();
    const cleanTargetGame = String(targetGameFilter || '').trim().toUpperCase();
    const snap = await db.collection('crossGameOrders').get();
    const orders = snap.docs
      .map((doc) => {
        const d = doc.data() || {};
        return {
          id: doc.id,
          orderId: d.orderId || doc.id,
          sourceDepositId: d.sourceDepositId || doc.id,
          sourceGame: d.sourceGame || GAMES.GAME_A,
          targetGame: d.targetGame || GAMES.GAME_B,
          sourceUid: d.sourceUid || '',
          amountInr: roundInr(d.amountInr || 0),
          currency: 'INR',
          status: d.status || CROSS_GAME_ORDER_STATUS.OPEN,
          acceptedByUid: d.acceptedByUid || null,
          withdrawalTxId: d.withdrawalTxId || null,
          createdAtEpochMs: Number(d.createdAtEpochMs || 0),
          updatedAtEpochMs: Number(d.updatedAtEpochMs || 0),
          isOwnOrder: d.sourceUid === callerUid || d.ownerUserId === callerUid,
        };
      })
      .filter((o) => {
        if (cleanStatus && cleanStatus !== 'ALL' && String(o.status).toUpperCase() !== cleanStatus) {
          return false;
        }
        if (cleanTargetGame && cleanTargetGame !== 'ALL' && String(o.targetGame).toUpperCase() !== cleanTargetGame) {
          return false;
        }
        return true;
      })
      .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs);

    return {
      statusCode: 200,
      body: { count: orders.length, orders },
    };
  }

  /**
   * Connects verified Game A deposits to Game B orders atomically.
   * Reverse matching (Game B -> Game A) is allowed ONLY when the stored deposit
   * explicitly carries verified Game B flow confirmation AND both Game B & Game A
   * memberships are verified in gameMemberships/{uid}.
   */
  async function createOrderFromVerifiedDeposit({
    depositId,
    callerUid,
    isAdmin = false,
    requestedTargetGame = '',
  }) {
    const cleanDepositId = String(depositId || '').trim();
    if (!SAFE_ID_REGEX.test(cleanDepositId)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_DEPOSIT_ID', message: 'Valid depositId is required.' },
      };
    }

    const depositRef = db.collection('deposits').doc(cleanDepositId);
    const callerWalletTxRef = db.collection('users').doc(callerUid).collection('walletTransactions').doc(cleanDepositId);
    const orderRef = db.collection('crossGameOrders').doc(cleanDepositId);

    const txResult = await db.runTransaction(async (tx) => {
      // Phase 1: Read deposit & order docs BEFORE any writes
      const depositSnap = await tx.get(depositRef);
      const callerWalletTxSnap = await tx.get(callerWalletTxRef);
      const orderSnap = await tx.get(orderRef);

      let sourceRef = null;
      let sourceData = null;
      if (depositSnap.exists) {
        sourceRef = depositRef;
        sourceData = depositSnap.data() || {};
      } else if (callerWalletTxSnap.exists) {
        const wtx = callerWalletTxSnap.data() || {};
        if (String(wtx.type || '').toUpperCase() !== 'DEPOSIT') {
          return { errorStatus: 400, errorCode: 'NOT_A_DEPOSIT', message: 'Source transaction is not a deposit.' };
        }
        sourceRef = callerWalletTxRef;
        sourceData = { ...wtx, userId: callerUid };
      } else {
        return { errorStatus: 404, errorCode: 'DEPOSIT_NOT_FOUND', message: `Deposit ${cleanDepositId} not found.` };
      }

      const sourceUid = String(sourceData.userId || '').trim();
      if (!SAFE_ID_REGEX.test(sourceUid)) {
        return { errorStatus: 400, errorCode: 'INVALID_SOURCE_USER', message: 'Deposit has no valid userId.' };
      }

      // Read user & membership BEFORE any writes
      const sourceUserRef = db.collection('users').doc(sourceUid);
      const sourceMembershipRef = db.collection('gameMemberships').doc(sourceUid);
      const sourceUserSnap = await tx.get(sourceUserRef);
      const sourceMembershipSnap = await tx.get(sourceMembershipRef);

      // Authorization check
      if (!isAdmin && sourceUid !== callerUid) {
        return {
          errorStatus: 403,
          errorCode: 'FORBIDDEN',
          message: 'You can only create cross-game orders from your own verified deposits.',
        };
      }

      // Duplicate guard (checked before any writes)
      if (orderSnap.exists || sourceData.crossGameOrderId) {
        return {
          errorStatus: 409,
          errorCode: 'DUPLICATE_ORDER',
          message: `Cross-game order already exists for deposit ${cleanDepositId}.`,
        };
      }

      // Deposit must genuinely be verified (status === SUCCESS) — never fabricate verification
      const depositStatus = String(sourceData.status || '').toUpperCase();
      if (depositStatus !== 'SUCCESS') {
        return {
          errorStatus: 400,
          errorCode: 'DEPOSIT_NOT_VERIFIED',
          message: `Deposit ${cleanDepositId} is ${depositStatus || 'PENDING'} and must be SUCCESS before creating a cross-game order.`,
        };
      }

      const amountInr = roundInr(sourceData.amountInr ?? sourceData.amount ?? 0);
      if (!Number.isFinite(amountInr) || amountInr <= 0) {
        return {
          errorStatus: 400,
          errorCode: 'INVALID_AMOUNT',
          message: 'Deposit amountInr must be greater than zero.',
        };
      }

      if (!sourceUserSnap.exists) {
        return { errorStatus: 404, errorCode: 'USER_NOT_FOUND', message: 'Source user account not found.' };
      }
      const sourceUserData = sourceUserSnap.data() || {};
      if (sourceUserData.accountFrozen === true) {
        return { errorStatus: 403, errorCode: 'ACCOUNT_FROZEN', message: 'Source user account is frozen.' };
      }

      const sourceGame = normalizeGame(sourceData.sourceGame || GAMES.GAME_A);
      if (!sourceGame) {
        return { errorStatus: 400, errorCode: 'INVALID_SOURCE_GAME', message: 'Unsupported sourceGame on deposit.' };
      }
      const defaultTarget = sourceGame === GAMES.GAME_A ? GAMES.GAME_B : GAMES.GAME_A;
      const targetGame = requestedTargetGame ? normalizeGame(requestedTargetGame) : defaultTarget;
      if (!targetGame || targetGame === sourceGame) {
        return {
          errorStatus: 400,
          errorCode: 'INVALID_TARGET_GAME',
          message: 'targetGame must differ from sourceGame (GAME_A <-> GAME_B).',
        };
      }

      const membershipData = sourceMembershipSnap.exists ? sourceMembershipSnap.data() || {} : {};
      const sourceMember = getVerifiedGameRecord(membershipData, sourceGame);
      if (!sourceMember) {
        return {
          errorStatus: 403,
          errorCode: 'GAME_MEMBERSHIP_REQUIRED',
          message: `Verified ${sourceGame} membership is required to originate a cross-game order.`,
        };
      }

      // Reverse matching (GAME_B -> GAME_A) strictly requires confirmed Game B payment flow
      // AND verified target GAME_A account mapping for the source account.
      if (sourceGame === GAMES.GAME_B && targetGame === GAMES.GAME_A) {
        const targetMember = getVerifiedGameRecord(membershipData, GAMES.GAME_A);
        if (sourceData.reverseFlowVerified !== true || !targetMember) {
          return {
            errorStatus: 422,
            errorCode: 'REVERSE_MATCHING_UNAVAILABLE',
            message:
              'Reverse matching (GAME_B -> GAME_A) requires confirmed Game B deposit flow and verified GAME_A/GAME_B account mapping.',
          };
        }
      }

      const now = Date.now();
      const orderDoc = {
        id: cleanDepositId,
        orderId: cleanDepositId,
        sourceDepositId: cleanDepositId,
        sourceGame,
        targetGame,
        sourceUid,
        ownerUserId: sourceUid,
        sourceGameAccountId: sourceMember.externalAccountId,
        amountInr,
        currency: 'INR',
        status: CROSS_GAME_ORDER_STATUS.OPEN,
        reverseFlowVerified: sourceGame === GAMES.GAME_B ? sourceData.reverseFlowVerified === true : false,
        acceptedByUid: null,
        acceptedByGameAccountId: null,
        withdrawalTxId: null,
        refunded: false,
        settled: false,
        createdAtEpochMs: now,
        updatedAtEpochMs: now,
      };

      // Phase 2: Atomic writes
      tx.create(orderRef, orderDoc);
      tx.set(
        sourceRef,
        {
          crossGameOrderId: cleanDepositId,
          crossGameOrderCreatedAtEpochMs: now,
        },
        { merge: true },
      );

      return { errorStatus: null, order: orderDoc };
    });

    if (txResult.errorStatus) {
      return {
        statusCode: txResult.errorStatus,
        body: { error: txResult.errorCode, message: txResult.message },
      };
    }

    return {
      statusCode: 201,
      body: {
        order: txResult.order,
        message: `Created ${txResult.order.targetGame} order ${txResult.order.orderId} from verified ${txResult.order.sourceGame} deposit.`,
      },
    };
  }

  /**
   * Server-side atomic cross-game order acceptance.
   * - Never allows self-acceptance (direct UID, ownerUserId, linkedUids, or identical game account).
   * - Verifies authenticated UID, verified targetGame membership, and order status === OPEN.
   * - Atomically reserves amountInr from users/{callerUid}.balanceInr into reservedWithdrawalInr
   *   and creates users/{callerUid}/walletTransactions/{txId} + walletLedger/led_res_{txId}.
   */
  async function acceptCrossGameOrder({ orderId, callerUid, requestId = '' }) {
    const cleanOrderId = String(orderId || '').trim();
    if (!SAFE_ID_REGEX.test(cleanOrderId)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_ORDER_ID', message: 'Valid orderId is required.' },
      };
    }
    const cleanReqId = String(requestId || '').trim() || `cgo_wdr_${cleanOrderId}_${callerUid}`;
    if (!SAFE_ID_REGEX.test(cleanReqId)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_REQUEST_ID', message: 'Invalid requestId format.' },
      };
    }

    const orderRef = db.collection('crossGameOrders').doc(cleanOrderId);
    const callerUserRef = db.collection('users').doc(callerUid);
    const callerMembershipRef = db.collection('gameMemberships').doc(callerUid);
    const walletTxRef = callerUserRef.collection('walletTransactions').doc(cleanReqId);
    const ledgerReserveRef = db.collection('walletLedger').doc(`led_res_${cleanReqId}`);

    const txResult = await db.runTransaction(async (tx) => {
      // Phase 1: Read ALL relevant documents BEFORE any writes
      const orderSnap = await tx.get(orderRef);
      const callerUserSnap = await tx.get(callerUserRef);
      const callerMembershipSnap = await tx.get(callerMembershipRef);
      const walletTxSnap = await tx.get(walletTxRef);
      const ledgerReserveSnap = await tx.get(ledgerReserveRef);

      const orderData = orderSnap.exists ? orderSnap.data() || {} : null;
      const sourceUid = orderData ? String(orderData.sourceUid || orderData.ownerUserId || '').trim() : '';
      const sourceUserSnap =
        sourceUid && sourceUid !== callerUid ? await tx.get(db.collection('users').doc(sourceUid)) : null;

      if (!orderSnap.exists) {
        return { errorStatus: 404, errorCode: 'ORDER_NOT_FOUND', message: `Order ${cleanOrderId} not found.` };
      }

      if (walletTxSnap.exists || ledgerReserveSnap.exists) {
        return {
          errorStatus: 409,
          errorCode: 'DUPLICATE_REQUEST',
          message: `Duplicate order acceptance request (${cleanReqId}) blocked.`,
        };
      }

      const currentStatus = String(orderData.status || '').toUpperCase();
      if (currentStatus !== CROSS_GAME_ORDER_STATUS.OPEN || orderData.acceptedByUid) {
        return {
          errorStatus: 409,
          errorCode: 'ORDER_NOT_AVAILABLE',
          message: `Order ${cleanOrderId} is already ${currentStatus || 'UNAVAILABLE'}.`,
        };
      }

      if (!callerUserSnap.exists) {
        return { errorStatus: 404, errorCode: 'USER_NOT_FOUND', message: 'User wallet record not found.' };
      }
      const callerUserData = callerUserSnap.data() || {};
      if (callerUserData.accountFrozen === true) {
        return {
          errorStatus: 403,
          errorCode: 'ACCOUNT_FROZEN',
          message: 'Account is frozen and cannot accept cross-game orders.',
        };
      }

      // Self-acceptance prevention (direct UID, ownerUserId, linkedUids across devices, or same game account)
      const callerLinked = Array.isArray(callerUserData.linkedUids) ? callerUserData.linkedUids : [];
      const sourceData = sourceUserSnap?.exists ? sourceUserSnap.data() || {} : {};
      const sourceLinked = Array.isArray(sourceData.linkedUids) ? sourceData.linkedUids : [];

      if (
        sourceUid === callerUid ||
        orderData.ownerUserId === callerUid ||
        callerLinked.includes(sourceUid) ||
        sourceLinked.includes(callerUid)
      ) {
        return {
          errorStatus: 403,
          errorCode: 'SELF_ACCEPTANCE_FORBIDDEN',
          message: 'You cannot accept your own cross-game order.',
        };
      }

      const targetGame = normalizeGame(orderData.targetGame || GAMES.GAME_B);
      const membershipData = callerMembershipSnap.exists ? callerMembershipSnap.data() || {} : {};
      const targetMember = targetGame ? getVerifiedGameRecord(membershipData, targetGame) : null;
      if (!targetMember) {
        return {
          errorStatus: 403,
          errorCode: 'GAME_MEMBERSHIP_REQUIRED',
          message: `Verified ${targetGame || 'target game'} membership is required to accept this order.`,
        };
      }

      if (
        orderData.sourceGameAccountId &&
        targetMember.externalAccountId &&
        String(orderData.sourceGameAccountId).trim() === String(targetMember.externalAccountId).trim()
      ) {
        return {
          errorStatus: 403,
          errorCode: 'SELF_ACCEPTANCE_FORBIDDEN',
          message: 'Same external game account cannot self-accept a cross-game order.',
        };
      }

      const amountInr = roundInr(orderData.amountInr || 0);
      if (!Number.isFinite(amountInr) || amountInr <= 0) {
        return { errorStatus: 400, errorCode: 'INVALID_ORDER_AMOUNT', message: 'Invalid order INR amount.' };
      }

      const available = roundInr(callerUserData.balanceInr ?? 0);
      const reserved = roundInr(callerUserData.reservedWithdrawalInr ?? 0);
      if (!Number.isFinite(available) || available < 0 || !Number.isFinite(reserved) || reserved < 0) {
        return { errorStatus: 409, errorCode: 'INVALID_WALLET_STATE', message: 'Wallet balance state is invalid.' };
      }
      if (amountInr > available + 1e-6) {
        return {
          errorStatus: 400,
          errorCode: 'INSUFFICIENT_BALANCE',
          message: `Insufficient wallet balanceInr (₹${available.toFixed(2)}) to accept order of ₹${amountInr.toFixed(2)}.`,
        };
      }

      const nextBalance = roundInr(available - amountInr);
      if (nextBalance < 0) {
        return {
          errorStatus: 400,
          errorCode: 'INSUFFICIENT_BALANCE',
          message: 'Insufficient wallet balanceInr.',
        };
      }
      const nextReserved = roundInr(reserved + amountInr);
      const now = Date.now();
      const label = formatEpoch(now);

      // Phase 2: Atomic writes
      tx.set(
        callerUserRef,
        {
          balanceInr: nextBalance,
          reservedWithdrawalInr: nextReserved,
          updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
        },
        { merge: true },
      );

      tx.create(walletTxRef, {
        id: cleanReqId,
        type: 'PAYOUT',
        subType: 'CROSS_GAME_ORDER',
        orderId: cleanOrderId,
        sourceGame: orderData.sourceGame || GAMES.GAME_A,
        targetGame,
        amount: amountInr,
        reservedAmountInr: amountInr,
        status: 'PENDING',
        refunded: false,
        settled: false,
        createdAt: label,
        createdAtEpochMs: now,
        note: `Cross-game order ${cleanOrderId} (${orderData.sourceGame} -> ${targetGame})`,
      });

      tx.create(ledgerReserveRef, {
        id: `led_res_${cleanReqId}`,
        userId: callerUid,
        referenceId: cleanOrderId,
        entryType: 'WITHDRAWAL_RESERVE',
        direction: 'DEBIT',
        amountInr,
        balanceAfterInr: nextBalance,
        note: `Reserved ₹${amountInr.toFixed(2)} for cross-game order ${cleanOrderId}`,
        createdAt: label,
        createdAtEpochMs: now,
      });

      const updatedOrder = {
        ...orderData,
        status: CROSS_GAME_ORDER_STATUS.ACCEPTED,
        acceptedByUid: callerUid,
        acceptedByGameAccountId: targetMember.externalAccountId,
        withdrawalTxId: cleanReqId,
        acceptedAtEpochMs: now,
        updatedAtEpochMs: now,
      };
      tx.set(orderRef, updatedOrder, { merge: true });

      return {
        errorStatus: null,
        order: updatedOrder,
        transactionId: cleanReqId,
        balanceInr: nextBalance,
        reservedWithdrawalInr: nextReserved,
      };
    });

    if (txResult.errorStatus) {
      return {
        statusCode: txResult.errorStatus,
        body: { error: txResult.errorCode, message: txResult.message },
      };
    }

    return {
      statusCode: 200,
      body: {
        order: txResult.order,
        transactionId: txResult.transactionId,
        balanceInr: txResult.balanceInr,
        reservedWithdrawalInr: txResult.reservedWithdrawalInr,
        message: `Order ${txResult.order.orderId} accepted and ₹${txResult.order.amountInr.toFixed(2)} reserved atomically.`,
      },
    };
  }

  /**
   * Fails or cancels a cross-game order and releases reservedWithdrawalInr back to balanceInr EXACTLY ONCE.
   */
  async function failCrossGameOrder({ orderId, reason = '', actorUid = '', actorEmail = '' }) {
    const cleanOrderId = String(orderId || '').trim();
    if (!SAFE_ID_REGEX.test(cleanOrderId)) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_ORDER_ID', message: 'Valid orderId is required.' },
      };
    }
    const cleanReason = String(reason || '').trim().slice(0, 300) || 'Order failed; reserved withdrawal released.';
    const orderRef = db.collection('crossGameOrders').doc(cleanOrderId);

    const txResult = await db.runTransaction(async (tx) => {
      // Phase 1: Read order first, then related acceptor/tx/ledger docs BEFORE writes
      const orderSnap = await tx.get(orderRef);
      if (!orderSnap.exists) {
        return { errorStatus: 404, errorCode: 'ORDER_NOT_FOUND', message: `Order ${cleanOrderId} not found.` };
      }
      const orderData = orderSnap.data() || {};
      const status = String(orderData.status || '').toUpperCase();

      if (
        orderData.refunded === true ||
        [CROSS_GAME_ORDER_STATUS.FAILED, CROSS_GAME_ORDER_STATUS.CANCELLED].includes(status)
      ) {
        return {
          errorStatus: 409,
          errorCode: 'ALREADY_REFUNDED',
          message: `Order ${cleanOrderId} has already been failed/refunded.`,
        };
      }
      if (orderData.settled === true || status === CROSS_GAME_ORDER_STATUS.COMPLETED) {
        return {
          errorStatus: 409,
          errorCode: 'ALREADY_COMPLETED',
          message: `Completed order ${cleanOrderId} cannot be refunded.`,
        };
      }

      if (status === CROSS_GAME_ORDER_STATUS.OPEN || !orderData.acceptedByUid || !orderData.withdrawalTxId) {
        const now = Date.now();
        tx.set(
          orderRef,
          {
            status: CROSS_GAME_ORDER_STATUS.CANCELLED,
            failureReason: cleanReason,
            reviewedByAdminUid: actorUid || null,
            reviewedByAdminEmail: actorEmail || null,
            updatedAtEpochMs: now,
          },
          { merge: true },
        );
        return {
          errorStatus: null,
          status: CROSS_GAME_ORDER_STATUS.CANCELLED,
          refunded: false,
          refundedAmountInr: 0,
        };
      }

      const acceptedUid = String(orderData.acceptedByUid);
      const txId = String(orderData.withdrawalTxId);
      const acceptorRef = db.collection('users').doc(acceptedUid);
      const walletTxRef = acceptorRef.collection('walletTransactions').doc(txId);
      const refundLedgerRef = db.collection('walletLedger').doc(`led_rfd_${txId}`);

      const acceptorSnap = await tx.get(acceptorRef);
      const walletTxSnap = await tx.get(walletTxRef);
      const refundLedgerSnap = await tx.get(refundLedgerRef);

      if (refundLedgerSnap.exists || (walletTxSnap.exists && walletTxSnap.data()?.refunded === true)) {
        return {
          errorStatus: 409,
          errorCode: 'ALREADY_REFUNDED',
          message: `Order ${cleanOrderId} was already refunded.`,
        };
      }
      if (!acceptorSnap.exists) {
        return { errorStatus: 404, errorCode: 'USER_NOT_FOUND', message: 'Acceptor user account not found.' };
      }

      const amountInr = roundInr(orderData.amountInr || 0);
      const acceptorData = acceptorSnap.data() || {};
      const currentBalance = roundInr(acceptorData.balanceInr ?? 0);
      const currentReserved = roundInr(acceptorData.reservedWithdrawalInr ?? 0);
      if (currentReserved + 1e-6 < amountInr) {
        return {
          errorStatus: 409,
          errorCode: 'INSUFFICIENT_RESERVED_BALANCE',
          message: `Insufficient reservedWithdrawalInr (₹${currentReserved}) to refund ₹${amountInr}.`,
        };
      }

      const nextBalance = roundInr(currentBalance + amountInr);
      const nextReserved = roundInr(Math.max(0, currentReserved - amountInr));
      const now = Date.now();
      const label = formatEpoch(now);

      // Phase 2: Atomic writes
      tx.set(
        acceptorRef,
        {
          balanceInr: nextBalance,
          reservedWithdrawalInr: nextReserved,
          updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
        },
        { merge: true },
      );

      if (walletTxSnap.exists) {
        tx.set(
          walletTxRef,
          {
            status: 'FAILED',
            refunded: true,
            refundedAtEpochMs: now,
            failureReason: cleanReason,
            updatedAtEpochMs: now,
          },
          { merge: true },
        );
      }

      tx.create(refundLedgerRef, {
        id: `led_rfd_${txId}`,
        userId: acceptedUid,
        referenceId: cleanOrderId,
        entryType: 'WITHDRAWAL_REFUND',
        direction: 'CREDIT',
        amountInr,
        balanceAfterInr: nextBalance,
        note: `Refunded failed cross-game order ${cleanOrderId}: ${cleanReason}`,
        createdAt: label,
        createdAtEpochMs: now,
      });

      tx.set(
        orderRef,
        {
          status: CROSS_GAME_ORDER_STATUS.FAILED,
          refunded: true,
          refundedAtEpochMs: now,
          failureReason: cleanReason,
          reviewedByAdminUid: actorUid || null,
          reviewedByAdminEmail: actorEmail || null,
          updatedAtEpochMs: now,
        },
        { merge: true },
      );

      return {
        errorStatus: null,
        status: CROSS_GAME_ORDER_STATUS.FAILED,
        refunded: true,
        acceptedByUid: acceptedUid,
        refundedAmountInr: amountInr,
        balanceInr: nextBalance,
        reservedWithdrawalInr: nextReserved,
      };
    });

    if (txResult.errorStatus) {
      return {
        statusCode: txResult.errorStatus,
        body: { error: txResult.errorCode, message: txResult.message },
      };
    }

    return {
      statusCode: 200,
      body: {
        orderId: cleanOrderId,
        ...txResult,
        message: txResult.refunded
          ? `Order ${cleanOrderId} failed and ₹${txResult.refundedAmountInr.toFixed(2)} released to balanceInr.`
          : `Order ${cleanOrderId} cancelled.`,
      },
    };
  }

  /**
   * Completes an ACCEPTED cross-game order and debits reservedWithdrawalInr permanently once.
   */
  async function completeCrossGameOrder({ orderId, settlementRef = '', actorUid = '', actorEmail = '' }) {
    const cleanOrderId = String(orderId || '').trim();
    const cleanRef = String(settlementRef || '').trim();
    if (!SAFE_ID_REGEX.test(cleanOrderId)) {
      return { statusCode: 400, body: { error: 'INVALID_ORDER_ID', message: 'Valid orderId is required.' } };
    }
    if (cleanRef.length < 6 || cleanRef.length > 128) {
      return {
        statusCode: 400,
        body: { error: 'INVALID_SETTLEMENT_REF', message: 'Valid settlementRef (6-128 chars) is required.' },
      };
    }

    const orderRef = db.collection('crossGameOrders').doc(cleanOrderId);

    const txResult = await db.runTransaction(async (tx) => {
      const orderSnap = await tx.get(orderRef);
      if (!orderSnap.exists) {
        return { errorStatus: 404, errorCode: 'ORDER_NOT_FOUND', message: `Order ${cleanOrderId} not found.` };
      }
      const orderData = orderSnap.data() || {};
      const status = String(orderData.status || '').toUpperCase();
      if (orderData.settled === true || status === CROSS_GAME_ORDER_STATUS.COMPLETED) {
        return { errorStatus: 409, errorCode: 'ALREADY_COMPLETED', message: `Order ${cleanOrderId} is already completed.` };
      }
      if (orderData.refunded === true || [CROSS_GAME_ORDER_STATUS.FAILED, CROSS_GAME_ORDER_STATUS.CANCELLED].includes(status)) {
        return { errorStatus: 409, errorCode: 'ALREADY_REFUNDED', message: `Failed/cancelled order ${cleanOrderId} cannot be completed.` };
      }
      if (status !== CROSS_GAME_ORDER_STATUS.ACCEPTED || !orderData.acceptedByUid || !orderData.withdrawalTxId) {
        return { errorStatus: 409, errorCode: 'ORDER_NOT_ACCEPTED', message: `Order ${cleanOrderId} must be ACCEPTED before completion.` };
      }

      const acceptedUid = String(orderData.acceptedByUid);
      const txId = String(orderData.withdrawalTxId);
      const acceptorRef = db.collection('users').doc(acceptedUid);
      const walletTxRef = acceptorRef.collection('walletTransactions').doc(txId);
      const debitLedgerRef = db.collection('walletLedger').doc(`led_wdr_comp_${txId}`);

      const acceptorSnap = await tx.get(acceptorRef);
      const walletTxSnap = await tx.get(walletTxRef);
      const debitLedgerSnap = await tx.get(debitLedgerRef);

      if (debitLedgerSnap.exists) {
        return { errorStatus: 409, errorCode: 'ALREADY_COMPLETED', message: `Order ${cleanOrderId} already settled.` };
      }
      if (!acceptorSnap.exists) {
        return { errorStatus: 404, errorCode: 'USER_NOT_FOUND', message: 'Acceptor user account not found.' };
      }

      const amountInr = roundInr(orderData.amountInr || 0);
      const acceptorData = acceptorSnap.data() || {};
      const currentBalance = roundInr(acceptorData.balanceInr ?? 0);
      const currentReserved = roundInr(acceptorData.reservedWithdrawalInr ?? 0);
      if (currentReserved + 1e-6 < amountInr) {
        return { errorStatus: 409, errorCode: 'INSUFFICIENT_RESERVED_BALANCE', message: 'Insufficient reservedWithdrawalInr to settle order.' };
      }

      const nextReserved = roundInr(Math.max(0, currentReserved - amountInr));
      const now = Date.now();
      const label = formatEpoch(now);

      tx.set(
        acceptorRef,
        {
          reservedWithdrawalInr: nextReserved,
          updatedAt: FieldValue ? FieldValue.serverTimestamp() : new Date().toISOString(),
        },
        { merge: true },
      );

      if (walletTxSnap.exists) {
        tx.set(
          walletTxRef,
          {
            status: 'SUCCESS',
            settled: true,
            settlementTransactionId: cleanRef,
            settledAtEpochMs: now,
            updatedAtEpochMs: now,
          },
          { merge: true },
        );
      }

      tx.create(debitLedgerRef, {
        id: `led_wdr_comp_${txId}`,
        userId: acceptedUid,
        referenceId: cleanOrderId,
        entryType: 'WITHDRAWAL_DEBIT',
        direction: 'DEBIT',
        amountInr,
        balanceAfterInr: currentBalance,
        note: `Completed cross-game order ${cleanOrderId} (REF: ${cleanRef})`,
        createdAt: label,
        createdAtEpochMs: now,
      });

      tx.set(
        orderRef,
        {
          status: CROSS_GAME_ORDER_STATUS.COMPLETED,
          settled: true,
          settlementRef: cleanRef,
          settledAtEpochMs: now,
          reviewedByAdminUid: actorUid || null,
          reviewedByAdminEmail: actorEmail || null,
          updatedAtEpochMs: now,
        },
        { merge: true },
      );

      return {
        errorStatus: null,
        status: CROSS_GAME_ORDER_STATUS.COMPLETED,
        acceptedByUid: acceptedUid,
        balanceInr: currentBalance,
        reservedWithdrawalInr: nextReserved,
      };
    });

    if (txResult.errorStatus) {
      return {
        statusCode: txResult.errorStatus,
        body: { error: txResult.errorCode, message: txResult.message },
      };
    }

    return {
      statusCode: 200,
      body: {
        orderId: cleanOrderId,
        ...txResult,
        message: `Order ${cleanOrderId} completed and settled.`,
      },
    };
  }

  return {
    upsertGameMembership,
    getGameMembership,
    listCrossGameOrders,
    createOrderFromVerifiedDeposit,
    acceptCrossGameOrder,
    failCrossGameOrder,
    completeCrossGameOrder,
  };
}

function normalizeGame(raw) {
  const val = String(raw || '').trim().toUpperCase();
  if (val === GAMES.GAME_A || val === GAMES.GAME_B) return val;
  return null;
}

function getVerifiedGameRecord(membershipData, gameId) {
  const games = membershipData?.games;
  if (!games || typeof games !== 'object') return null;
  const rec = games[gameId];
  if (!rec || rec.verified !== true) return null;
  const extId = String(rec.externalAccountId || '').trim();
  if (!extId) return null;
  return { ...rec, externalAccountId: extId };
}

function roundInr(value) {
  return Math.round(Number(value || 0) * 100) / 100;
}

function formatEpoch(epochMs) {
  return new Date(epochMs).toISOString().replace('T', ' ').slice(0, 16);
}
