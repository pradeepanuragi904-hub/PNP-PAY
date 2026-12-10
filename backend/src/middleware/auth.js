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

  async function requireAdminAuth(req, res, next) {
    if (!req.authUser) {
      return res.status(401).json({ error: 'UNAUTHORIZED', message: 'Authentication required.' });
    }
    if (isCallerAdminEmail(req.authUser, primaryAdminEmail)) {
      return next();
    }
    try {
      if (req.authUser.email && db) {
        const adminDoc = await db.collection('adminUsers').doc(req.authUser.email).get();
        const data = adminDoc.exists ? adminDoc.data() : null;
        if (data && data.isActive === true && ['ADMIN', 'OWNER'].includes(String(data.role || '').toUpperCase())) {
          return next();
        }
      }
      if (db && req.authUser.uid) {
        const userDoc = await db.collection('users').doc(req.authUser.uid).get();
        const role = String(userDoc.exists ? userDoc.data()?.role || '' : '').toUpperCase();
        if (role === 'ADMIN' || role === 'OWNER') {
          return next();
        }
      }
    } catch {
      // fall through to 403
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
