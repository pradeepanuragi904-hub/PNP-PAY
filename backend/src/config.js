export function loadConfig(env = process.env) {
  const port = Number(env.PORT || 8080);
  const firebaseProjectId = (env.FIREBASE_PROJECT_ID || 'gen-lang-client-0827302846').trim();
  const firestoreDatabaseId = (
    env.FIRESTORE_DATABASE_ID ||
    'ai-studio-android-pnppay-65c450d8-b9e8-42d3-a21f-04a55ae0897c'
  ).trim();
  const primaryAdminEmail = (env.PRIMARY_ADMIN_EMAIL || 'elonemqx01@gmail.com').trim().toLowerCase();

  const razorpayKeyId = (env.RAZORPAY_KEY_ID || '').trim();
  const razorpayKeySecret = (env.RAZORPAY_KEY_SECRET || '').trim();
  const razorpayAccountNumber = (env.RAZORPAY_ACCOUNT_NUMBER || '').trim();

  const cashfreeClientId = (env.CASHFREE_CLIENT_ID || '').trim();
  const cashfreeClientSecret = (env.CASHFREE_CLIENT_SECRET || '').trim();
  const cashfreeBaseUrl = (env.CASHFREE_BASE_URL || 'https://api.cashfree.com').trim().replace(/\/+$/, '');

  const authWebhookSecret = (env.AUTH_WEBHOOK_SECRET || '').trim();
  const allowedOrigins = (env.ALLOWED_ORIGINS || 'https://pnp-pay.vercel.app')
    .split(',')
    .map((o) => o.trim())
    .filter(Boolean);

  return {
    port: Number.isFinite(port) && port > 0 ? port : 8080,
    firebaseProjectId,
    firestoreDatabaseId,
    primaryAdminEmail,
    serviceAccountJson: (env.FIREBASE_SERVICE_ACCOUNT_JSON || '').trim(),
    razorpay: {
      configured: Boolean(razorpayKeyId && razorpayKeySecret),
      keyId: razorpayKeyId,
      keySecret: razorpayKeySecret,
      accountNumber: razorpayAccountNumber,
    },
    cashfree: {
      configured: Boolean(cashfreeClientId && cashfreeClientSecret),
      clientId: cashfreeClientId,
      clientSecret: cashfreeClientSecret,
      baseUrl: cashfreeBaseUrl,
    },
    authWebhookSecret,
    allowedOrigins,
  };
}
