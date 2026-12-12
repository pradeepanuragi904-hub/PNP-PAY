package com.example.ui.i18n

import com.example.model.AppLanguage
import com.example.model.MAXIMUM_USDT_DEPOSIT_ERROR
import com.example.model.MINIMUM_USDT_DEPOSIT_ERROR
import com.example.model.MINIMUM_WITHDRAWAL_ERROR
import com.example.model.OFFLINE_ERROR_MESSAGE

fun localizeRuntimeMessage(raw: String, language: AppLanguage): String {
  if (language != AppLanguage.HINDI) return raw
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) return raw

  EXACT_HINDI_MESSAGES[trimmed]?.let { return it }

  return when {
    trimmed == OFFLINE_ERROR_MESSAGE ->
      "इंटरनेट कनेक्शन नहीं है। कृपया इंटरनेट से कनेक्ट करें और पुनः प्रयास करें।"
    trimmed == MINIMUM_WITHDRAWAL_ERROR ->
      "न्यूनतम निकासी राशि ₹500 से अधिक होनी चाहिए (कम से कम ₹501)।"
    trimmed == MINIMUM_USDT_DEPOSIT_ERROR ->
      "न्यूनतम जमा राशि \$10 है।"
    trimmed == MAXIMUM_USDT_DEPOSIT_ERROR ->
      "अधिकतम जमा राशि \$1,000 है।"
    trimmed.startsWith("Order ID ") && trimmed.endsWith(" copied") -> {
      val code = trimmed.removePrefix("Order ID ").removeSuffix(" copied")
      "ऑर्डर आईडी $code कॉपी हो गई"
    }
    trimmed.startsWith("Payment code copied: ") -> {
      val code = trimmed.removePrefix("Payment code copied: ")
      "भुगतान कोड कॉपी हो गया: $code"
    }
    trimmed.startsWith("Order reference ") && trimmed.endsWith(" copied") -> {
      val code = trimmed.removePrefix("Order reference ").removeSuffix(" copied")
      "ऑर्डर संदर्भ $code कॉपी हो गया"
    }
    trimmed.startsWith("Reference ") && trimmed.endsWith(" is an archived entry") -> {
      val code = trimmed.removePrefix("Reference ").removeSuffix(" is an archived entry")
      "संदर्भ $code एक संग्रहीत प्रविष्टि है"
    }
    trimmed.startsWith("Score tier saved: ") -> {
      val tier = trimmed.removePrefix("Score tier saved: ")
      "स्कोर स्तर सहेजा गया: $tier"
    }
    trimmed.startsWith("Prepared invite for ") -> {
      val ch = trimmed.removePrefix("Prepared invite for ")
      "$ch के लिए आमंत्रण तैयार किया गया"
    }
    trimmed.startsWith("Order #") && trimmed.endsWith(" is already active.") -> {
      val code = trimmed.removePrefix("Order #").removeSuffix(" is already active.")
      "ऑर्डर #$code पहले से सक्रिय है।"
    }
    trimmed.startsWith("Order #") && trimmed.endsWith(" network is locked.") -> {
      val code = trimmed.removePrefix("Order #").removeSuffix(" network is locked.")
      "ऑर्डर #$code का नेटवर्क लॉक है।"
    }
    trimmed.startsWith("Order #") && trimmed.endsWith(" cancelled") -> {
      val code = trimmed.removePrefix("Order #").removeSuffix(" cancelled")
      "ऑर्डर #$code रद्द कर दिया गया"
    }
    trimmed.startsWith("Order #") && trimmed.endsWith(" confirmed") -> {
      val code = trimmed.removePrefix("Order #").removeSuffix(" confirmed")
      "ऑर्डर #$code की पुष्टि हो गई"
    }
    trimmed.endsWith(" copied") -> {
      val label = trimmed.removeSuffix(" copied")
      "$label कॉपी हो गया"
    }
    else -> raw
  }
}

private val EXACT_HINDI_MESSAGES =
  mapOf(
    "Signed out of your account" to "आपके खाते से साइन आउट हो गया है",
    "All messages marked read" to "सभी संदेश पठित चिह्नित किए गए",
    "Google Sign-In did not return a Firebase user session." to
      "Google साइन-इन से Firebase उपयोगकर्ता सत्र प्राप्त नहीं हुआ।",
    "Invitation link copied" to "आमंत्रण लिंक कॉपी हो गया",
    "Invite code copied" to "आमंत्रण कोड कॉपी हो गया",
    "Share sheet unavailable; referral invite copied" to
      "शेयर शीट उपलब्ध नहीं है; रेफरल आमंत्रण कॉपी हो गया",
    "APK download URL is not configured yet." to
      "APK डाउनलोड URL अभी कॉन्फ़िगर नहीं किया गया है।",
    "Wallet address copied!" to "वॉलेट पता कॉपी हो गया!",
    "USDT wallet address copied" to "USDT वॉलेट पता कॉपी हो गया",
    "Payment screenshot attached" to "भुगतान स्क्रीनशॉट संलग्न किया गया",
    "Payment window expired or order closed. Screenshot upload is disabled." to
      "भुगतान समय समाप्त हो गया या ऑर्डर बंद है। स्क्रीनशॉट अपलोड अक्षम है।",
    "Payment window expired or order closed. Proof upload is disabled." to
      "भुगतान समय समाप्त हो गया या ऑर्डर बंद है। प्रमाण अपलोड अक्षम है।",
    "Enter a valid deposit amount in USDT." to "कृपया USDT में वैध जमा राशि दर्ज करें।",
    "Transaction ID (TXID) is required." to "ट्रांज़ैक्शन आईडी (TXID) आवश्यक है।",
    "Please upload your payment screenshot." to "कृपया अपना भुगतान स्क्रीनशॉट अपलोड करें।",
    "Unable to open payment gateway URL on this device." to
      "इस डिवाइस पर भुगतान गेटवे URL नहीं खोला जा सका।",
    "Payee account copied" to "प्राप्तकर्ता खाता कॉपी हो गया",
    "Payee name copied" to "प्राप्तकर्ता का नाम कॉपी हो गया",
    "IFSC code copied" to "IFSC कोड कॉपी हो गया",
    "Payee UPI ID copied" to "प्राप्तकर्ता UPI आईडी कॉपी हो गई",
    "Enter a valid UTR / transaction reference number (at least 6 characters)." to
      "कम से कम 6 अक्षरों का वैध UTR / लेनदेन संदर्भ नंबर दर्ज करें।",
    "Please upload a payment proof screenshot before submitting." to
      "सबमिट करने से पहले कृपया भुगतान प्रमाण स्क्रीनशॉट अपलोड करें।",
    "Failed to submit payment proof." to "भुगतान प्रमाण सबमिट करने में विफल।",
    "Profile photo updated" to "प्रोफ़ाइल फ़ोटो अपडेट हो गई",
    "Profile photo removed" to "प्रोफ़ाइल फ़ोटो हटाई गई",
    "UID copied" to "UID कॉपी हो गया",
    "Referral code copied" to "रेफरल कोड कॉपी हो गया",
    "Invitation code copied" to "आमंत्रण कोड कॉपी हो गया",
    "Invalid or expired OTP code." to "अमान्य या समय-समाप्त OTP कोड।",
    "Password updated. Sign in with your new password." to
      "पासवर्ड अपडेट हो गया। अपने नए पासवर्ड से साइन इन करें।",
    "Registration successful" to "पंजीकरण सफल",
    "Deposit request submitted" to "जमा अनुरोध सबमिट किया गया",
    "Withdrawal request submitted" to "निकासी अनुरोध सबमिट किया गया",
    "USDT deposit submitted for review" to "समीक्षा के लिए USDT जमा सबमिट किया गया",
    "UPI ID saved" to "UPI आईडी सहेजी गई",
    "UPI ID deleted" to "UPI आईडी हटाई गई",
    "Enter a valid positive point amount." to "कृपया एक वैध धनात्मक अंक राशि दर्ज करें।",
    "Exceeds current score." to "वर्तमान स्कोर से अधिक है।",
  )
