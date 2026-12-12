package com.example.ui.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.model.AdminReferralFilter
import com.example.model.AppLanguage
import com.example.model.BuyOrderStatus
import com.example.model.BuyOrderStatusFilter
import com.example.model.CashbackCategory
import com.example.model.CashbackOffer
import com.example.model.DemoMessage
import com.example.model.DepositStatus
import com.example.model.IndianBankCategory
import com.example.model.ManagedWithdrawalStatus
import com.example.model.MessageTab
import com.example.model.OrderHistoryBadgeStatus
import com.example.model.OrderHistoryFilter
import com.example.model.OrderHistoryTab
import com.example.model.OrderStatus
import com.example.model.PaymentTransactionStatus
import com.example.model.PromoBanner
import com.example.model.ReferralAttributionSource
import com.example.model.ReferralStatus
import com.example.model.TransactionTab
import com.example.model.TutorialItem
import com.example.model.TxStatus
import com.example.model.UpiVerificationStatus
import com.example.model.UsdtDepositStage
import com.example.model.WalletTxType
import com.example.model.WithdrawalMethodOption
import com.example.model.WithdrawalStatusStage

val LocalAppLanguage = compositionLocalOf { AppLanguage.ENGLISH }

class LocalizedContextWrapper(
  base: Context,
  private val localizedResources: Resources,
) : ContextWrapper(base) {
  override fun getResources(): Resources = localizedResources
}

@Composable
fun isHindi(): Boolean = LocalAppLanguage.current == AppLanguage.HINDI

@Composable
fun t(en: String, hi: String): String = if (isHindi()) hi else en

@Composable
fun OrderStatus.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    OrderStatus.AWAITING_PAYMENT -> "रसीद प्रतीक्षारत"
    OrderStatus.PENDING_REVIEW -> "सत्यापन लंबित"
    OrderStatus.COMPLETED -> "पूर्ण"
    OrderStatus.CANCELLED -> "रद्द"
  }

@Composable
fun TxStatus.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    TxStatus.PENDING -> "सत्यापन लंबित"
    TxStatus.SUCCESS -> "पूर्ण (असत्यापित)"
    TxStatus.FAILED -> "विफल"
  }

@Composable
fun OrderHistoryTab.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    OrderHistoryTab.RECEIVED -> "प्राप्त"
    OrderHistoryTab.PURCHASE -> "खरीद"
  }

@Composable
fun OrderHistoryFilter.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    OrderHistoryFilter.ALL -> "सभी"
    OrderHistoryFilter.PENDING -> "लंबित"
    OrderHistoryFilter.SUCCESS -> "सफल"
    OrderHistoryFilter.FAILED -> "विफल"
  }

@Composable
fun OrderHistoryBadgeStatus.localizedPillLabel(): String =
  if (!isHindi()) pillLabel else when (this) {
    OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT -> "लंबित"
    OrderHistoryBadgeStatus.UNDER_REVIEW -> "समीक्षाधीन"
    OrderHistoryBadgeStatus.SUCCESS -> "सफल"
    OrderHistoryBadgeStatus.FAILED -> "विफल"
  }

@Composable
fun OrderHistoryBadgeStatus.localizedSubLabel(): String =
  if (!isHindi()) subLabel else when (this) {
    OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT -> "स्क्रीनशॉट अपलोड नहीं"
    OrderHistoryBadgeStatus.UNDER_REVIEW -> "कृपया प्रतीक्षा करें..."
    OrderHistoryBadgeStatus.SUCCESS -> "पूर्ण"
    OrderHistoryBadgeStatus.FAILED -> "कोई शुल्क नहीं"
  }

@Composable
fun CashbackCategory.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    CashbackCategory.ALL -> "सभी"
    CashbackCategory.FAST_PAYOUT -> "त्वरित पेआउट"
    CashbackCategory.VIP_TIER -> "VIP स्तर"
    CashbackCategory.USDT -> "USDT"
  }

@Composable
fun MessageTab.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    MessageTab.UNREAD -> "अपठित"
    MessageTab.ALL -> "सभी"
  }

@Composable
fun BuyOrderStatus.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    BuyOrderStatus.COMPLETED -> "पूर्ण"
    BuyOrderStatus.SUCCESS -> "सफल"
    BuyOrderStatus.FAILED -> "विफल"
  }

@Composable
fun BuyOrderStatusFilter.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    BuyOrderStatusFilter.ALL -> "सभी स्थितियां"
    BuyOrderStatusFilter.COMPLETED -> "पूर्ण"
    BuyOrderStatusFilter.SUCCESS -> "सफल"
    BuyOrderStatusFilter.FAILED -> "विफल"
  }

@Composable
fun TransactionTab.localizedLabel(): String =
  if (!isHindi()) name else when (this) {
    TransactionTab.RECEIVE -> "प्राप्त"
    TransactionTab.PURCHASE -> "खरीद"
  }

@Composable
fun WalletTxType.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    WalletTxType.DEPOSIT -> "जमा (Pay In)"
    WalletTxType.PAYOUT -> "पेआउट"
  }

@Composable
fun WithdrawalMethodOption.localizedTitle(): String =
  if (!isHindi()) title else when (this) {
    WithdrawalMethodOption.INR_AUTO -> "INR स्वचालित निकासी"
    WithdrawalMethodOption.INR_MANUAL -> "INR मैनुअल निकासी"
    WithdrawalMethodOption.USDT_AUTO -> "USDT स्वचालित निकासी"
    WithdrawalMethodOption.USDT_MANUAL -> "USDT मैनुअल निकासी"
  }

@Composable
fun WithdrawalStatusStage.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    WithdrawalStatusStage.PENDING -> "लंबित"
    WithdrawalStatusStage.PROCESSING -> "प्रोसेसिंग"
    WithdrawalStatusStage.COMPLETED -> "पूर्ण"
    WithdrawalStatusStage.WITHDRAWAL_RECEIVED -> "निकासी प्राप्त"
    WithdrawalStatusStage.FAILED -> "विफल"
  }

@Composable
fun IndianBankCategory.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    IndianBankCategory.PUBLIC_SECTOR -> "सार्वजनिक क्षेत्र का बैंक"
    IndianBankCategory.PRIVATE_SECTOR -> "निजी क्षेत्र का बैंक"
    IndianBankCategory.REGIONAL_RURAL -> "क्षेत्रीय ग्रामीण बैंक"
    IndianBankCategory.SMALL_FINANCE -> "स्मॉल फाइनेंस बैंक"
    IndianBankCategory.PAYMENTS -> "पेमेंट्स बैंक"
    IndianBankCategory.COOPERATIVE -> "सहकारी बैंक"
    IndianBankCategory.CUSTOM -> "कस्टम बैंक"
  }

@Composable
fun UpiVerificationStatus.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    UpiVerificationStatus.NOT_VERIFIED -> "सत्यापित नहीं"
    UpiVerificationStatus.PENDING -> "लंबित"
    UpiVerificationStatus.VERIFIED -> "सत्यापित"
    UpiVerificationStatus.FAILED -> "विफल"
    UpiVerificationStatus.REVERIFICATION_REQUIRED -> "पुनः सत्यापन आवश्यक"
    UpiVerificationStatus.SERVICE_UNAVAILABLE -> "सेवा अनुपलब्ध"
  }

@Composable
fun UsdtDepositStage.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    UsdtDepositStage.AWAITING_PAYMENT -> "भुगतान लंबित"
    UsdtDepositStage.PENDING -> "लंबित"
    UsdtDepositStage.UNDER_REVIEW -> "समीक्षाधीन"
    UsdtDepositStage.APPROVED -> "स्वीकृत"
    UsdtDepositStage.REJECTED -> "अस्वीकृत"
    UsdtDepositStage.FAILED -> "विफल"
  }

@Composable
fun AdminReferralFilter.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    AdminReferralFilter.ALL -> "सभी"
    AdminReferralFilter.PENDING -> "लंबित"
    AdminReferralFilter.QUALIFIED -> "योग्य"
    AdminReferralFilter.BONUS_CREDITED -> "बोनस क्रेडिट"
    AdminReferralFilter.REJECTED -> "अस्वीकृत"
    AdminReferralFilter.SUSPICIOUS -> "संदिग्ध"
  }

@Composable
fun DepositStatus.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    DepositStatus.PENDING -> "लंबित"
    DepositStatus.UNDER_REVIEW -> "समीक्षाधीन"
    DepositStatus.SUCCESS -> "सफल"
    DepositStatus.REJECTED -> "अस्वीकृत"
    DepositStatus.FAILED -> "विफल"
  }

@Composable
fun ManagedWithdrawalStatus.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    ManagedWithdrawalStatus.PENDING -> "लंबित"
    ManagedWithdrawalStatus.APPROVED -> "स्वीकृत"
    ManagedWithdrawalStatus.PUBLISHED -> "पब्लिक ऑर्डर में उपलब्ध"
    ManagedWithdrawalStatus.CLAIMED -> "क्लेम किया गया"
    ManagedWithdrawalStatus.PAYMENT_PENDING -> "भुगतान लंबित"
    ManagedWithdrawalStatus.SUCCESS -> "सफल"
    ManagedWithdrawalStatus.REJECTED -> "अस्वीकृत"
    ManagedWithdrawalStatus.EXPIRED -> "समाप्त"
  }

@Composable
fun PaymentTransactionStatus.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    PaymentTransactionStatus.PAYMENT_PENDING -> "भुगतान लंबित"
    PaymentTransactionStatus.SUCCESS -> "सफल"
    PaymentTransactionStatus.REJECTED -> "अस्वीकृत"
  }

@Composable
fun ReferralStatus.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    ReferralStatus.LINK_OPENED -> "लिंक खोला गया"
    ReferralStatus.APK_DOWNLOADED -> "APK डाउनलोड"
    ReferralStatus.REGISTERED -> "पंजीकृत"
    ReferralStatus.PENDING_QUALIFICATION -> "योग्यता लंबित"
    ReferralStatus.QUALIFIED -> "योग्य"
    ReferralStatus.BONUS_CREDITED -> "बोनस क्रेडिट"
    ReferralStatus.REJECTED -> "अस्वीकृत"
  }

@Composable
fun ReferralAttributionSource.localizedLabel(): String =
  if (!isHindi()) label else when (this) {
    ReferralAttributionSource.APP_LINK -> "Android ऐप लिंक"
    ReferralAttributionSource.CUSTOM_SCHEME -> "डीप लिंक"
    ReferralAttributionSource.INSTALL_REFERRER -> "इंस्टॉल रेफरर"
    ReferralAttributionSource.MANUAL_CODE -> "मैनुअल कोड"
  }

@Composable
fun PromoBanner.localizedTag(): String =
  if (!isHindi()) tag else when (id) {
    "banner-1" -> "कैशबैक"
    "banner-2" -> "गाइड और टीम"
    else -> tag
  }

@Composable
fun PromoBanner.localizedTitle(): String =
  if (!isHindi()) title else when (id) {
    "banner-1" -> "5.2% कैशबैक इनाम"
    "banner-2" -> "लेवल B (2%) और C रेफरल इनाम"
    else -> title
  }

@Composable
fun PromoBanner.localizedSubtitle(): String =
  if (!isHindi()) subtitle else when (id) {
    "banner-1" -> "₹200–₹10,000 ऑर्डर स्लॉट पर 5.2% अनुमानित इनाम की गणना करें।"
    "banner-2" -> "2% लेवल B और 1.5% लेवल C कमीशन संरचना तथा UPI ट्यूटोरियल देखें।"
    else -> subtitle
  }

@Composable
fun PromoBanner.localizedCtaLabel(): String =
  if (!isHindi()) ctaLabel else when (id) {
    "banner-1" -> "कैशबैक देखें"
    "banner-2" -> "ट्यूटोरियल खोलें"
    else -> ctaLabel
  }

@Composable
fun TutorialItem.localizedTitle(): String =
  if (!isHindi()) title else when (id) {
    "tut-1" -> "सेल ट्यूटोरियल"
    "tut-2" -> "बाय पेआउट ऑर्डर"
    "tut-3" -> "UPI लिंक ट्यूटोरियल"
    else -> title
  }

@Composable
fun TutorialItem.localizedSubtitle(): String =
  if (!isHindi()) subtitle else when (id) {
    "tut-1" -> "ऑर्डर लेआउट, रसीद अपलोड और सत्यापन स्थिति प्रक्रिया समझें।"
    "tut-2" -> "जानें कि कैशबैक इनाम और पेआउट ऑर्डर कैसे काम करते हैं।"
    "tut-3" -> "अपना UPI पेआउट हैंडल सुरक्षित रूप से सेट और कॉपी करें।"
    else -> subtitle
  }

@Composable
fun TutorialItem.localizedDuration(): String =
  if (!isHindi()) duration else when (id) {
    "tut-1", "tut-3" -> "2 मिनट गाइड"
    "tut-2" -> "3 मिनट गाइड"
    else -> duration
  }

@Composable
fun TutorialItem.localizedSteps(): List<String> =
  if (!isHindi()) steps else when (id) {
    "tut-1" -> listOf(
      "1. नीचे के बीच वाले नेविगेशन बटन से ऑर्डर टैब खोलें।",
      "2. ऑर्डर राशि, रेफरेंस कोड और समाप्ति उलटी गिनती जांचें।",
      "3. कॉपी बटन से भुगतान विवरण कॉपी करें।",
      "4. फोटो पिकर से रसीद अपलोड करें और आगे बढ़ें या रद्द करें टैप करें।",
    )
    "tut-2" -> listOf(
      "1. अपना 5.2% कैशबैक दर और कुल इनाम देखने के लिए होम या मेरा खाता से कैशबैक खोलें।",
      "2. प्राप्त और खरीद ऑर्डर देखने के लिए भुगतान या ऑर्डर इतिहास खोलें।",
      "3. लंबित ऑर्डर को समीक्षाधीन में ले जाने के लिए भुगतान स्क्रीनशॉट अपलोड करें।",
      "4. विफल ऑर्डर पर कोई शुल्क नहीं लगता और कटी हुई राशि स्वतः वापस हो जाती है।",
    )
    "tut-3" -> listOf(
      "1. मेरा खाता या किसी भी सक्रिय ऑर्डर में अपना UPI हैंडल देखें।",
      "2. अपना UPI हैंडल कॉपी करने के लिए कॉपी आइकन टैप करें।",
      "3. ऐप के अंदर कभी भी वास्तविक बैंकिंग पिन या पासवर्ड साझा न करें।",
    )
    else -> steps
  }

@Composable
fun DemoMessage.localizedTitle(): String =
  if (!isHindi()) title else when (id) {
    "msg-1" -> "PNP Pay में आपका स्वागत है"
    "msg-2" -> "टीम कमीशन सारांश"
    else -> title
  }

@Composable
fun DemoMessage.localizedPreview(): String =
  if (!isHindi()) preview else when (id) {
    "msg-1" -> "आपका वॉलेट बैलेंस ₹0.00 है। शुरू करने के लिए जमा सबमिट करें।"
    "msg-2" -> "लेवल B (2%) और C कमीशन आंकड़े तैयार हैं।"
    else -> preview
  }

@Composable
fun DemoMessage.localizedBody(): String =
  if (!isHindi()) body else when (id) {
    "msg-1" -> "PNP Pay ₹0.00 बैलेंस से शुरू होता है (कॉन्फ़िगर दर: 1 USDT = ₹114 INR)। अपना बैंक खाता जोड़ें, एडमिन सत्यापन के लिए UTR और स्क्रीनशॉट के साथ जमा सबमिट करें, या उपलब्ध होने पर स्वीकृत पब्लिक ऑर्डर क्लेम करें।"
    "msg-2" -> "टीम स्क्रीन में अपने लेवल B (2% दर) और लेवल C (1.5% दर) कमीशन विवरण की समीक्षा करें। पेआउट के लिए सत्यापित बैकएंड निपटान आवश्यक है।"
    else -> body
  }

@Composable
fun DemoMessage.localizedTimestamp(): String =
  if (!isHindi()) timestamp else when (timestamp) {
    "System" -> "सिस्टम"
    "Just now" -> "अभी"
    else -> timestamp
  }

@Composable
fun DemoMessage.localizedCategory(): String =
  if (!isHindi()) category else when (category) {
    "System" -> "सिस्टम"
    "Team" -> "टीम"
    "Order" -> "ऑर्डर"
    "Deposit" -> "जमा"
    "Withdrawal" -> "निकासी"
    else -> category
  }

@Composable
fun CashbackOffer.localizedTitle(): String =
  if (!isHindi()) title else when (id) {
    "cb-1" -> "स्टार्टर ₹200 स्लॉट"
    "cb-2" -> "प्राथमिकता पेआउट स्लॉट"
    "cb-3" -> "VIP टियर स्लॉट"
    "cb-4" -> "USDT सेटलमेंट स्लॉट"
    else -> title
  }
