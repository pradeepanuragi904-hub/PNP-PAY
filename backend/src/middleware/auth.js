export function createAuthMiddleware({ verifyIdToken, primaryAdminEmail, db }) {
  async function requireFirebaseAuth(req, res, next) {
    const header = req.headers.authorization || '';
    if (!header.startsWith('Bearer ')) {
      return res.status(401).json({
        error: 'UNAUTHORIZED',
        message: 'Authorization: Bearer <Firebase ID Token> is required.',
      });
    }
    const token = header.slice('Bearer '.length).trim();
    if (!token) {
      return res.status(401).json({
        error: 'UNAUTHORIZED',
        message: 'Empty Firebase ID Token.',
      });
    }

    try {
      const decoded = await verifyIdToken(token);
      req.authUser = {
        uid: decoded.uid,
        email: (decoded.email || '').trim().toLowerCase(),
        phoneNumber: (decoded.phone_number || '').trim(),
        emailVerified: Boolean(decoded.email_verified),
        adminClaim: Boolean(decoded.admin === true || decoded.role === 'ADMIN' || decoded.role === 'OWNER'),
      };
      return next();
    } catch (err) {
      return res.status(401).json({
        error: 'INVALID_TOKEN',
        message: err?.message || 'Invalid or expired Firebase authentication token.',
      });
    }
  }

  function resolveAuthorizedTargetUid(req, res) {
    const callerUid = req.authUser?.uid;
    if (!callerUid) {
      res.status(401).json({ error: 'UNAUTHORIZED', message: 'Authentication required.' });
      return null;
    }
    const requestedUid = String(req.body?.userId || req.query?.userId || callerUid).trim();
    if (requestedUid && requestedUid !== callerUid) {
      // Allow only when caller is authorized admin OR explicitly linked to targetUid via linkedUids
      if (isCallerAdminEmail(req.authUser, primaryAdminEmail)) {
        return requestedUid;
      }
      res.status(403).json({
        error: 'FORBIDDEN',
        message: 'Authenticated user does not match requested userId.',
      });
      return null;
    }
    return callerUid;
  }

  async function checkIsAdmin(authUser) {
    if (!authUser) return false;
    if (isCallerAdminEmail(authUser, primaryAdminEmail)) {
      return true;
    }
    try {
      if (db && authUser.uid) {
        for (const col of ['adminUsers', 'admins']) {
          const uidDoc = await db.collection(col).doc(authUser.uid).get();
          const uidData = uidDoc.exists ? uidDoc.data() : null;
          if (uidData && uidData.isActive !== false && ['ADMIN', 'OWNER'].includes(String(uidData.role || 'ADMIN').toUpperCase())) {
            return true;
          }
        }
      }
      if (authUser.email && db) {
        const adminDoc = await db.collection('adminUsers').doc(authUser.email).get();
        const data = adminDoc.exists ? adminDoc.data() : null;
        if (data && data.isActive !== false && ['ADMIN', 'OWNER'].includes(String(data.role || '').toUpperCase())) {
          return true;
        }
      }
      if (db && authUser.uid) {
        const userDoc = await db.collection('users').doc(authUser.uid).get();
        const role = String(userDoc.exists ? userDoc.data()?.role || '' : '').toUpperCase();
        if (role === 'ADMIN' || role === 'OWNER') {
          return true;
        }
      }
    } catch {
      return false;
    }
    return false;
  }

  async function requireAdminAuth(req, res, next) {
    if (!req.authUser) {
      return res.status(401).json({ error: 'UNAUTHORIZED', message: 'Authentication required.' });
    }
    if (await checkIsAdmin(req.authUser)) {
      return next();
    }
    return res.status(403).json({
      error: 'FORBIDDEN',
      message: 'Owner or Admin authorization is required.',
    });
  }

  return {
    requireFirebaseAuth,
    resolveAuthorizedTargetUid,
    requireAdminAuth,
    checkIsAdmin,
  };
}

function isCallerAdminEmail(authUser, primaryAdminEmail) {
  if (!authUser) return false;
  if (authUser.adminClaim) return true;
  if (primaryAdminEmail && authUser.email && authUser.email === primaryAdminEmail && authUser.emailVerified !== false) {
    return true;
  }
  return false;
}
