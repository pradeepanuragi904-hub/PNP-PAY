# PNP Pay Backend API (`/backend`)

Deployable Express + Firebase Admin backend powering:
- **Bearer Token Auth** (`Authorization: Bearer <Firebase ID Token>`) on all user and admin routes
- **Identity Recovery** (`POST /api/auth/recover-identity`) matching canonical `PNP-*` accounts by UID, mobile, or Gmail and returning HTTP `409 Conflict` on ambiguous cross-account collisions
- **6-State Live UPI Verification** (`POST /api/wallet/upi/verify`) via Razorpay / Cashfree VPA validation APIs, returning HTTP `503` (`SERVICE_UNAVAILABLE`) when PSP credentials are absent (never returns fake `Verified`)
- **Wallet Management & Atomic Payouts** (`/api/wallet`, `/api/wallet/upi`, `/api/wallet/deposit`, `/api/wallet/deposit/verify`, `/api/wallet/payout`)
- **Bank / UTR Verification & Duplicate Guard** (`POST /payments/verify-utr`)
- **Admin Referral Audit** (`GET /api/admin/referrals`)

## Environment Variables

See `.env.example` for the full list:
- `FIREBASE_PROJECT_ID=gen-lang-client-0827302846`
- `FIRESTORE_DATABASE_ID=ai-studio-android-pnppay-65c450d8-b9e8-42d3-a21f-04a55ae0897c`
- `FIREBASE_SERVICE_ACCOUNT_JSON` (or Cloud Run default service account / `GOOGLE_APPLICATION_CREDENTIALS`)
- `RAZORPAY_KEY_ID` + `RAZORPAY_KEY_SECRET` **or** `CASHFREE_CLIENT_ID` + `CASHFREE_CLIENT_SECRET`
- `PRIMARY_ADMIN_EMAIL=elonemqx01@gmail.com`

## Local Run & Tests

```bash
cd backend
npm install
npm test
npm start
```

## Deploy to Google Cloud Run

```bash
gcloud run deploy pnp-pay-backend \
  --source ./backend \
  --region asia-south1 \
  --allow-unauthenticated \
  --set-env-vars="FIREBASE_PROJECT_ID=gen-lang-client-0827302846,FIRESTORE_DATABASE_ID=ai-studio-android-pnppay-65c450d8-b9e8-42d3-a21f-04a55ae0897c,PRIMARY_ADMIN_EMAIL=elonemqx01@gmail.com"
```

After deployment, set the resulting HTTPS URL as `AUTH_API_BASE_URL` in AI Studio **Secrets** before building the Android APK.
