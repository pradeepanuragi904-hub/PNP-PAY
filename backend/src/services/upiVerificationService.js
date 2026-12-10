const UPI_REGEX = /^[\w.-]+@[\w.-]+$/;
const VERIFICATION_TTL_MS = 90 * 24 * 60 * 60 * 1000;

export const UPI_STATUS = {
  NOT_VERIFIED: 'NOT_VERIFIED',
  PENDING: 'PENDING',
  VERIFIED: 'VERIFIED',
  FAILED: 'FAILED',
  REVERIFICATION_REQUIRED: 'REVERIFICATION_REQUIRED',
  SERVICE_UNAVAILABLE: 'SERVICE_UNAVAILABLE',
};

export function createUpiVerificationService({ config, fetchImpl = globalThis.fetch }) {
  async function verifyVpa({ upiId, provider = 'UPI', accountHolderName = '' }) {
    const cleanUpi = String(upiId || '').trim();
    if (!UPI_REGEX.test(cleanUpi) || cleanUpi.length < 3 || cleanUpi.length > 100) {
      return {
        httpStatus: 400,
        verified: false,
        verificationStatus: UPI_STATUS.FAILED,
        verificationProvider: '',
        verificationExpiresAtEpochMs: null,
        message: 'Invalid UPI VPA format. Expected handle@bank.',
      };
    }

    // Option A: Razorpay VPA Validation API
    if (config.razorpay.configured) {
      try {
        const authToken = Buffer.from(`${config.razorpay.keyId}:${config.razorpay.keySecret}`).toString('base64');
        const response = await fetchImpl('https://api.razorpay.com/v1/payments/validate/account', {
          method: 'POST',
          headers: {
            Authorization: `Basic ${authToken}`,
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({
            entity: 'vpa',
            value: cleanUpi,
          }),
        });
        const data = await safeJson(response);
        if (response.ok && data?.success === true) {
          const expiresAt = Date.now() + VERIFICATION_TTL_MS;
          return {
            httpStatus: 200,
            verified: true,
            verificationStatus: UPI_STATUS.VERIFIED,
            verificationProvider: 'Razorpay VPA Verification',
            verifiedName: data?.customer_name || accountHolderName || '',
            verificationExpiresAtEpochMs: expiresAt,
            message: `UPI ID ${cleanUpi} verified via Razorpay${data?.customer_name ? ` (${data.customer_name})` : ''}.`,
          };
        }
        if (response.status >= 500) {
          return {
            httpStatus: 503,
            verified: false,
            verificationStatus: UPI_STATUS.SERVICE_UNAVAILABLE,
            verificationProvider: 'Razorpay VPA Verification',
            verificationExpiresAtEpochMs: null,
            message: 'Payment provider UPI verification is temporarily unavailable. Try again later.',
          };
        }
        return {
          httpStatus: 422,
          verified: false,
          verificationStatus: UPI_STATUS.FAILED,
          verificationProvider: 'Razorpay VPA Verification',
          verificationExpiresAtEpochMs: null,
          message: data?.error?.description || `UPI ID ${cleanUpi} could not be verified by Razorpay.`,
        };
      } catch (err) {
        return {
          httpStatus: 503,
          verified: false,
          verificationStatus: UPI_STATUS.SERVICE_UNAVAILABLE,
          verificationProvider: 'Razorpay VPA Verification',
          verificationExpiresAtEpochMs: null,
          message: `Razorpay verification service unreachable: ${err?.message || 'network error'}`,
        };
      }
    }

    // Option B: Cashfree VPA Validation API
    if (config.cashfree.configured) {
      try {
        const response = await fetchImpl(`${config.cashfree.baseUrl}/verification/upi`, {
          method: 'POST',
          headers: {
            'x-client-id': config.cashfree.clientId,
            'x-client-secret': config.cashfree.clientSecret,
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({
            vpa: cleanUpi,
            name: accountHolderName || provider,
          }),
        });
        const data = await safeJson(response);
        const statusStr = String(data?.status || '').toUpperCase();
        if (response.ok && (data?.valid === true || statusStr === 'VALID' || statusStr === 'SUCCESS')) {
          const expiresAt = Date.now() + VERIFICATION_TTL_MS;
          return {
            httpStatus: 200,
            verified: true,
            verificationStatus: UPI_STATUS.VERIFIED,
            verificationProvider: 'Cashfree VPA Verification',
            verifiedName: data?.name_at_bank || accountHolderName || '',
            verificationExpiresAtEpochMs: expiresAt,
            message: `UPI ID ${cleanUpi} verified via Cashfree.`,
          };
        }
        if (response.ok && statusStr === 'PENDING') {
          return {
            httpStatus: 202,
            verified: false,
            verificationStatus: UPI_STATUS.PENDING,
            verificationProvider: 'Cashfree VPA Verification',
            verificationExpiresAtEpochMs: null,
            message: 'UPI verification is pending confirmation from the banking network.',
          };
        }
        if (response.status >= 500) {
          return {
            httpStatus: 503,
            verified: false,
            verificationStatus: UPI_STATUS.SERVICE_UNAVAILABLE,
            verificationProvider: 'Cashfree VPA Verification',
            verificationExpiresAtEpochMs: null,
            message: 'Cashfree verification service is temporarily unavailable.',
          };
        }
        return {
          httpStatus: 422,
          verified: false,
          verificationStatus: UPI_STATUS.FAILED,
          verificationProvider: 'Cashfree VPA Verification',
          verificationExpiresAtEpochMs: null,
          message: data?.message || `UPI ID ${cleanUpi} verification failed at Cashfree.`,
        };
      } catch (err) {
        return {
          httpStatus: 503,
          verified: false,
          verificationStatus: UPI_STATUS.SERVICE_UNAVAILABLE,
          verificationProvider: 'Cashfree VPA Verification',
          verificationExpiresAtEpochMs: null,
          message: `Cashfree verification service unreachable: ${err?.message || 'network error'}`,
        };
      }
    }

    // No PSP configured -> Fail closed honestly as Service Unavailable (never fake Verified)
    return {
      httpStatus: 503,
      verified: false,
      verificationStatus: UPI_STATUS.SERVICE_UNAVAILABLE,
      verificationProvider: '',
      verificationExpiresAtEpochMs: null,
      message:
        'Live UPI VPA verification provider (Razorpay or Cashfree) is not configured on this backend. Status remains Service Unavailable.',
    };
  }

  return { verifyVpa };
}

async function safeJson(response) {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
