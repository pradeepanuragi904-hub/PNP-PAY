import admin from 'firebase-admin';
import { getFirestore } from 'firebase-admin/firestore';

export function createFirebaseServices(config) {
  let app;
  if (admin.apps.length > 0) {
    app = admin.app();
  } else if (config.serviceAccountJson) {
    const parsed = JSON.parse(config.serviceAccountJson);
    app = admin.initializeApp({
      credential: admin.credential.cert(parsed),
      projectId: config.firebaseProjectId || parsed.project_id,
    });
  } else {
    app = admin.initializeApp({
      projectId: config.firebaseProjectId,
    });
  }

  const auth = admin.auth(app);
  const db = getFirestore(app, config.firestoreDatabaseId);

  return {
    app,
    auth,
    db,
    FieldValue: admin.firestore.FieldValue,
    verifyIdToken: (token) => auth.verifyIdToken(token, true),
  };
}
