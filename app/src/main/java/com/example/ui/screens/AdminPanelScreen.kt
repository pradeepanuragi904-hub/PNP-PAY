package com.example.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import com.example.model.AdminReferralFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdminOrderSearchResult
import com.example.model.DepositRequest
import com.example.model.DepositStatus
import com.example.model.ManagedWithdrawalRequest
import com.example.model.ManagedWithdrawalStatus
import com.example.model.OFFLINE_ERROR_MESSAGE
import com.example.model.OrderIdGenerator
import com.example.model.OrderPaymentTransaction
import com.example.model.PaymentTransactionStatus
import com.example.model.PnpUiState
import com.example.model.ReferralRecord
import com.example.model.ReferralStatus
import com.example.model.RewardHistoryRecord
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizeRuntimeMessage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.t
import com.example.ui.theme.BlackCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
import com.example.ui.theme.PnpPending
import com.example.ui.theme.PnpPendingBg
import com.example.ui.theme.PnpSuccess
import com.example.ui.theme.PnpSuccessBg
import com.example.ui.theme.PnpWhite
import com.example.ui.theme.RedBorder
import com.example.ui.theme.TurqBackground
import com.example.ui.theme.TurqBackgroundSecondary
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqDeep
import com.example.ui.theme.WhiteText
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary

private enum class AdminSectionTab(val label: String, val tag: String) {
  ORDERS("Order Search", "admin_tab_orders"),
  REWARDS("Rewards", "admin_tab_rewards"),
  WITHDRAWALS("Withdrawals", "admin_tab_withdrawals"),
  OPERATIONS("Operations", "admin_tab_approvals"),
  REFERRAL_HISTORY("Referral History", "admin_tab_referral_history"),
}

@Composable
private fun AdminSectionTab.localizedLabel(): String =
  when (this) {
    AdminSectionTab.ORDERS -> t("Order Search", "ऑर्डर खोज")
    AdminSectionTab.REWARDS -> t("Rewards", "इनाम")
    AdminSectionTab.WITHDRAWALS -> t("Withdrawals", "निकासी")
    AdminSectionTab.OPERATIONS -> t("Operations", "संचालन")
    AdminSectionTab.REFERRAL_HISTORY -> t("Referral History", "रेफरल इतिहास")
  }

private enum class AdminReferralHistoryDateFilter(val label: String, val daysWindow: Long?) {
  ALL("All Dates", null),
  TODAY("Today", 1L),
  LAST_7_DAYS("Last 7 Days", 7L),
  LAST_30_DAYS("Last 30 Days", 30L),
}

@Composable
private fun AdminReferralHistoryDateFilter.localizedLabel(): String =
  when (this) {
    AdminReferralHistoryDateFilter.ALL -> t("All Dates", "सभी तिथियां")
    AdminReferralHistoryDateFilter.TODAY -> t("Today", "आज")
    AdminReferralHistoryDateFilter.LAST_7_DAYS -> t("Last 7 Days", "पिछले 7 दिन")
    AdminReferralHistoryDateFilter.LAST_30_DAYS -> t("Last 30 Days", "पिछले 30 दिन")
  }

private enum class AdminWithdrawalStatusFilter(val label: String) {
  ALL("All"),
  PENDING("Pending"),
  APPROVED("Approved"),
  REJECTED("Rejected"),
  COMPLETED("Completed"),
}

@Composable
private fun AdminWithdrawalStatusFilter.localizedLabel(): String =
  when (this) {
    AdminWithdrawalStatusFilter.ALL -> t("All", "सभी")
    AdminWithdrawalStatusFilter.PENDING -> t("Pending", "लंबित")
    AdminWithdrawalStatusFilter.APPROVED -> t("Approved", "स्वीकृत")
    AdminWithdrawalStatusFilter.REJECTED -> t("Rejected", "अस्वीकृत")
    AdminWithdrawalStatusFilter.COMPLETED -> t("Completed", "पूर्ण")
  }

@Composable
fun AdminPanelScreen(
  state: PnpUiState,
  onSearchOrder: (String, (AdminOrderSearchResult?, String?) -> Unit) -> Unit,
  onApproveWithdrawal: (String, (Boolean, String) -> Unit) -> Unit,
  onRejectWithdrawal: (String, String, (Boolean, String) -> Unit) -> Unit,
  onCompleteWithdrawal: (String, String, (Boolean, String) -> Unit) -> Unit,
  onApproveDeposit: (String, (Boolean, String) -> Unit) -> Unit,
  onRejectDeposit: (String, String, (Boolean, String) -> Unit) -> Unit,
  onVerifyPublicPayment: (String, Boolean, String, (Boolean, String) -> Unit) -> Unit,
  onReviewReferral: (String, Boolean, String, (Boolean, String) -> Unit) -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
  onFlagReferral: (String, String, (Boolean, String) -> Unit) -> Unit = { _, _, _ -> },
) {
  val clipboard = LocalClipboardManager.current
  var activeTab by rememberSaveable { mutableStateOf(AdminSectionTab.ORDERS) }

  var orderQueryInput by rememberSaveable { mutableStateOf("") }
  var orderSearchResult by remember { mutableStateOf<AdminOrderSearchResult?>(null) }
  var orderSearchError by rememberSaveable { mutableStateOf<String?>(null) }
  var isSearchingOrder by remember { mutableStateOf(false) }

  var rewardFilterQuery by rememberSaveable { mutableStateOf("") }
  var withdrawalFilterQuery by rememberSaveable { mutableStateOf("") }
  var withdrawalStatusFilter by rememberSaveable { mutableStateOf(AdminWithdrawalStatusFilter.ALL) }

  var referralHistoryQuery by rememberSaveable { mutableStateOf("") }
  var referralStatusFilter by rememberSaveable { mutableStateOf(AdminReferralFilter.ALL) }
  var referralDateFilter by rememberSaveable { mutableStateOf(AdminReferralHistoryDateFilter.ALL) }
  var selectedReferralForDetail by remember { mutableStateOf<ReferralRecord?>(null) }
  var referralReviewNoteInput by remember { mutableStateOf("") }

  var rejectWithdrawalTargetId by remember { mutableStateOf<String?>(null) }
  var rejectDepositTargetId by remember { mutableStateOf<String?>(null) }
  var rejectReasonInput by remember { mutableStateOf("") }
  var rejectDialogError by remember { mutableStateOf<String?>(null) }

  var completeWithdrawalTargetId by remember { mutableStateOf<String?>(null) }
  var completeTxInput by remember { mutableStateOf("") }
  var completeDialogError by remember { mutableStateOf<String?>(null) }

  Column(modifier = Modifier.fillMaxSize().background(TurqBackground)) {
    PnpTopBar(title = t("Admin Panel", "एडमिन पैनल"), onBack = onBack, useTurquoiseTheme = true)

    if (!state.isReferralAdminAuthorized) {
      Box(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        contentAlignment = Alignment.Center,
      ) {
        PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("admin_unauthorized_card")) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.Lock, contentDescription = t("Unauthorized", "अनधिकृत"), tint = PnpError)
            Text(
              text = t("Unauthorized Access", "अनधिकृत पहुंच"),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = PnpError,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = t(
              "Admin privileges are required to view order lookups, reward logs, and payout operations.",
              "ऑर्डर खोज, इनाम लॉग और पेआउट संचालन देखने के लिए एडमिन अधिकार आवश्यक हैं।",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = TurqTextSecondary,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_unauthorized_back"),
          ) {
            Text(t("Go Back", "वापस जाएं"))
          }
        }
      }
      return@Column
    }

    LazyRow(
      modifier = Modifier.fillMaxWidth().background(TurqBackgroundSecondary).padding(vertical = 8.dp),
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(AdminSectionTab.entries) { tab ->
        val selected = activeTab == tab
        FilterChip(
          selected = selected,
          onClick = { activeTab = tab },
          label = { Text(tab.localizedLabel(), fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
          modifier = Modifier.heightIn(min = 48.dp).testTag(tab.tag),
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = TurqBorder,
              selectedBorderColor = TurqPrimary,
            ),
          colors =
            FilterChipDefaults.filterChipColors(
              containerColor = TurqCardWhite,
              labelColor = TurqTextPrimary,
              selectedContainerColor = TurqPrimary,
              selectedLabelColor = PnpWhite,
            ),
        )
      }
    }

    when (activeTab) {
      AdminSectionTab.ORDERS -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item {
            PnpCard(useTurquoiseTheme = true) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = TurqIcon)
                Text(
                  text = t("Search by 8-Character Order ID", "8-अक्षर की ऑर्डर आईडी से खोजें"),
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TurqTextPrimary,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = t(
                  "Enter an exact 8-character alphanumeric Order ID (A-Z, 0-9) to view user details, payout destination, transaction ID, and complete status history.",
                  "उपयोगकर्ता विवरण, पेआउट गंतव्य, लेनदेन आईडी और पूर्ण स्थिति इतिहास देखने के लिए सटीक 8-अक्षर की ऑर्डर आईडी (A-Z, 0-9) दर्ज करें।",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = TurqTextSecondary,
              )
              Spacer(modifier = Modifier.height(12.dp))
              OutlinedTextField(
                value = orderQueryInput,
                onValueChange = {
                  orderQueryInput = it.uppercase()
                  orderSearchError = null
                },
                label = { Text(t("Order ID (e.g. A7K9M2P4)", "ऑर्डर आईडी (जैसे A7K9M2P4)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_order_search_input"),
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TurqPrimary,
                    unfocusedBorderColor = TurqBorder,
                    focusedTextColor = TurqTextPrimary,
                    unfocusedTextColor = TurqTextPrimary,
                  ),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Button(
                onClick = {
                  if (!state.isOnline) {
                    orderSearchError = OFFLINE_ERROR_MESSAGE
                    onShowMessage(OFFLINE_ERROR_MESSAGE)
                    return@Button
                  }
                  val normalized = OrderIdGenerator.normalize(orderQueryInput)
                  orderQueryInput = normalized
                  if (!OrderIdGenerator.isValidOrderCode(normalized)) {
                    orderSearchResult = null
                    orderSearchError = "Enter a valid 8-character alphanumeric Order ID (A-Z, 0-9)."
                    return@Button
                  }
                  isSearchingOrder = true
                  onSearchOrder(normalized) { result, error ->
                    isSearchingOrder = false
                    orderSearchResult = result
                    orderSearchError = error
                  }
                },
                enabled = !isSearchingOrder,
                colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_order_search_button"),
              ) {
                Icon(Icons.Default.Search, contentDescription = t("Search Order", "ऑर्डर खोजें"), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isSearchingOrder) t("Searching...", "खोजा जा रहा है...") else t("Search Order", "ऑर्डर खोजें"))
              }
            }
          }

          if (!orderSearchError.isNullOrBlank()) {
            item {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = PnpErrorBg,
                border = BorderStroke(1.dp, PnpError.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("admin_order_not_found"),
              ) {
                Text(
                  text = localizeRuntimeMessage(orderSearchError!!, LocalAppLanguage.current),
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = PnpError,
                  modifier = Modifier.padding(14.dp),
                )
              }
            }
          }

          orderSearchResult?.let { result ->
            item {
              AdminOrderResultCard(
                result = result,
                onCopyCode = { code ->
                  clipboard.setText(AnnotatedString(code))
                  onShowMessage("Order ID $code copied")
                },
              )
            }
          }
        }
      }

      AdminSectionTab.REWARDS -> {
        val filteredRewards =
          remember(state.allRewardHistoryForAdmin, rewardFilterQuery) {
            val q = rewardFilterQuery.trim().lowercase()
            if (q.isEmpty()) state.allRewardHistoryForAdmin
            else {
              state.allRewardHistoryForAdmin.filter {
                it.userId.lowercase().contains(q) ||
                  it.userName.lowercase().contains(q) ||
                  it.rewardTxId.lowercase().contains(q) ||
                  it.rewardType.lowercase().contains(q)
              }
            }
          }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            OutlinedTextField(
              value = rewardFilterQuery,
              onValueChange = { rewardFilterQuery = it },
              label = { Text(t("Filter by User ID, Name, or Reward TXN ID", "यूज़र आईडी, नाम या इनाम TXN आईडी से फ़िल्टर करें")) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TurqIcon) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("admin_reward_search_input"),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = TurqPrimary,
                  unfocusedBorderColor = TurqBorder,
                  focusedTextColor = TurqTextPrimary,
                  unfocusedTextColor = TurqTextPrimary,
                ),
            )
          }
          if (filteredRewards.isEmpty()) {
            item {
              AdminEmptyCard(t("No real reward history records found.", "कोई इनाम इतिहास रिकॉर्ड नहीं मिला।"))
            }
          } else {
            items(filteredRewards, key = { it.rewardTxId.ifBlank { it.id } }) { reward ->
              AdminRewardCard(reward = reward)
            }
          }
        }
      }

      AdminSectionTab.WITHDRAWALS -> {
        val filteredWithdrawals =
          remember(state.managedWithdrawals, withdrawalFilterQuery, withdrawalStatusFilter) {
            val q = withdrawalFilterQuery.trim().lowercase()
            state.managedWithdrawals.filter { w ->
              val matchesQuery =
                q.isEmpty() ||
                  w.userId.lowercase().contains(q) ||
                  w.userName.lowercase().contains(q) ||
                  w.id.lowercase().contains(q) ||
                  w.requestId.lowercase().contains(q) ||
                  w.transactionId.lowercase().contains(q)
              val matchesStatus =
                when (withdrawalStatusFilter) {
                  AdminWithdrawalStatusFilter.ALL -> true
                  AdminWithdrawalStatusFilter.PENDING -> w.status == ManagedWithdrawalStatus.PENDING
                  AdminWithdrawalStatusFilter.APPROVED ->
                    w.status == ManagedWithdrawalStatus.APPROVED ||
                      w.status == ManagedWithdrawalStatus.PUBLISHED ||
                      w.status == ManagedWithdrawalStatus.CLAIMED ||
                      w.status == ManagedWithdrawalStatus.PAYMENT_PENDING
                  AdminWithdrawalStatusFilter.REJECTED ->
                    w.status == ManagedWithdrawalStatus.REJECTED ||
                      w.status == ManagedWithdrawalStatus.EXPIRED
                  AdminWithdrawalStatusFilter.COMPLETED -> w.status == ManagedWithdrawalStatus.SUCCESS
                }
              matchesQuery && matchesStatus
            }
          }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            OutlinedTextField(
              value = withdrawalFilterQuery,
              onValueChange = { withdrawalFilterQuery = it },
              label = { Text(t("Filter by User ID, Withdrawal ID, or TXN ID", "यूज़र आईडी, निकासी आईडी या TXN आईडी से फ़िल्टर करें")) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TurqIcon) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("admin_withdrawal_search_input"),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = TurqPrimary,
                  unfocusedBorderColor = TurqBorder,
                  focusedTextColor = TurqTextPrimary,
                  unfocusedTextColor = TurqTextPrimary,
                ),
            )
          }
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(AdminWithdrawalStatusFilter.entries) { filter ->
                val selected = withdrawalStatusFilter == filter
                FilterChip(
                  selected = selected,
                  onClick = { withdrawalStatusFilter = filter },
                  label = { Text(filter.localizedLabel()) },
                  modifier = Modifier.heightIn(min = 48.dp).testTag("admin_wdr_filter_${filter.name}"),
                  border =
                    FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = selected,
                      borderColor = TurqBorder,
                      selectedBorderColor = TurqPrimary,
                    ),
                  colors =
                    FilterChipDefaults.filterChipColors(
                      containerColor = TurqCardWhite,
                      labelColor = TurqTextPrimary,
                      selectedContainerColor = TurqPrimary,
                      selectedLabelColor = PnpWhite,
                    ),
                )
              }
            }
          }
          if (!state.isOwnerAdmin) {
            item {
              AdminOwnerOnlyNoticeCard()
            }
          }
          if (filteredWithdrawals.isEmpty()) {
            item {
              AdminEmptyCard(t("No withdrawal records match the current filter.", "वर्तमान फ़िल्टर से कोई निकासी रिकॉर्ड मेल नहीं खाता।"))
            }
          } else {
            items(filteredWithdrawals, key = { it.id }) { withdrawal ->
              AdminWithdrawalCard(
                withdrawal = withdrawal,
                canManageFinancials = state.isOwnerAdmin,
                onApprove = {
                  onApproveWithdrawal(withdrawal.id) { _, msg -> onShowMessage(msg) }
                },
                onRejectClick = {
                  rejectWithdrawalTargetId = withdrawal.id
                  rejectReasonInput = ""
                  rejectDialogError = null
                },
                onCompleteClick = {
                  completeWithdrawalTargetId = withdrawal.id
                  completeTxInput = withdrawal.transactionId
                  completeDialogError = null
                },
              )
            }
          }
        }
      }

      AdminSectionTab.OPERATIONS -> {
        val pendingDeposits =
          remember(state.depositRequests) {
            state.depositRequests.filter {
              it.status == DepositStatus.PENDING || it.status == DepositStatus.UNDER_REVIEW
            }
          }
        val pendingPublicPayments =
          remember(state.orderPaymentTransactions) {
            state.orderPaymentTransactions.filter { it.status == PaymentTransactionStatus.PAYMENT_PENDING }
          }
        val reviewableReferrals =
          remember(state.allReferralRecordsForAdmin) {
            state.allReferralRecordsForAdmin.filter {
              it.status == ReferralStatus.QUALIFIED ||
                it.status == ReferralStatus.PENDING_QUALIFICATION ||
                it.suspiciousFlag
            }
          }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (!state.isOwnerAdmin) {
            item {
              AdminOwnerOnlyNoticeCard()
            }
          }
          item {
            Text(
              text = t("Pending Deposits (${pendingDeposits.size})", "लंबित जमा (${pendingDeposits.size})"),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TurqTextPrimary,
            )
          }
          if (pendingDeposits.isEmpty()) {
            item { AdminEmptyCard(t("No pending deposits requiring approval.", "अनुमोदन के लिए कोई लंबित जमा नहीं है।")) }
          } else {
            items(pendingDeposits, key = { it.id }) { dep ->
              AdminDepositOperationCard(
                deposit = dep,
                canManageFinancials = state.isOwnerAdmin,
                onApprove = { onApproveDeposit(dep.id) { _, msg -> onShowMessage(msg) } },
                onReject = {
                  rejectDepositTargetId = dep.id
                  rejectReasonInput = ""
                  rejectDialogError = null
                },
              )
            }
          }

          item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = t("Public Order Payment Proofs (${pendingPublicPayments.size})", "सार्वजनिक ऑर्डर भुगतान प्रमाण (${pendingPublicPayments.size})"),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TurqTextPrimary,
            )
          }
          if (pendingPublicPayments.isEmpty()) {
            item { AdminEmptyCard(t("No pending public order payment verifications.", "कोई लंबित सार्वजनिक ऑर्डर भुगतान सत्यापन नहीं है।")) }
          } else {
            items(pendingPublicPayments, key = { it.id }) { ptx ->
              AdminPublicPaymentCard(
                tx = ptx,
                canManageFinancials = state.isOwnerAdmin,
                onApprove = { onVerifyPublicPayment(ptx.id, true, "") { _, msg -> onShowMessage(msg) } },
                onReject = {
                  onVerifyPublicPayment(ptx.id, false, "Payment proof could not be verified") { _, msg ->
                    onShowMessage(msg)
                  }
                },
              )
            }
          }

          item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = t("Referral Verifications (${reviewableReferrals.size})", "रेफरल सत्यापन (${reviewableReferrals.size})"),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TurqTextPrimary,
            )
          }
          if (reviewableReferrals.isEmpty()) {
            item { AdminEmptyCard(t("No referrals awaiting admin review.", "कोई रेफरल एडमिन समीक्षा की प्रतीक्षा में नहीं है।")) }
          } else {
            items(reviewableReferrals, key = { it.referralId }) { ref ->
              AdminReferralOperationCard(
                referral = ref,
                canManageFinancials = state.isOwnerAdmin,
                onApprove = { onReviewReferral(ref.referralId, true, "") { _, msg -> onShowMessage(msg) } },
                onReject = {
                  onReviewReferral(ref.referralId, false, "Rejected by admin") { _, msg -> onShowMessage(msg) }
                },
              )
            }
          }
        }
      }

      AdminSectionTab.REFERRAL_HISTORY -> {
        val nowMs = remember(state.allReferralRecordsForAdmin) { System.currentTimeMillis() }
        val filteredHistory =
          remember(
            state.allReferralRecordsForAdmin,
            referralHistoryQuery,
            referralStatusFilter,
            referralDateFilter,
          ) {
            val q = referralHistoryQuery.trim().lowercase()
            val windowMs = referralDateFilter.daysWindow?.let { it * 86_400_000L }
            state.allReferralRecordsForAdmin
              .filter { ref ->
                val matchesStatus =
                  when (referralStatusFilter) {
                    AdminReferralFilter.ALL -> true
                    AdminReferralFilter.PENDING ->
                      ref.status == ReferralStatus.PENDING_QUALIFICATION ||
                        ref.status == ReferralStatus.REGISTERED ||
                        ref.status == ReferralStatus.LINK_OPENED ||
                        ref.status == ReferralStatus.APK_DOWNLOADED
                    AdminReferralFilter.QUALIFIED -> ref.status == ReferralStatus.QUALIFIED
                    AdminReferralFilter.BONUS_CREDITED ->
                      ref.status == ReferralStatus.BONUS_CREDITED || ref.bonusCredited
                    AdminReferralFilter.REJECTED -> ref.status == ReferralStatus.REJECTED
                    AdminReferralFilter.SUSPICIOUS -> ref.suspiciousFlag
                  }
                val matchesDate =
                  windowMs == null ||
                    ref.createdAtEpochMs <= 0L ||
                    (nowMs - ref.createdAtEpochMs) <= windowMs
                val matchesQuery =
                  q.isEmpty() ||
                    ref.referralId.lowercase().contains(q) ||
                    ref.referrerUserId.lowercase().contains(q) ||
                    ref.referrerName.lowercase().contains(q) ||
                    ref.referrerNormalizedMobile.lowercase().contains(q) ||
                    ref.referredUserId.lowercase().contains(q) ||
                    ref.referredDisplayName.lowercase().contains(q) ||
                    ref.referredNormalizedMobile.lowercase().contains(q) ||
                    ref.referrerCode.lowercase().contains(q) ||
                    (ref.bonusTransactionId?.lowercase()?.contains(q) == true)
                matchesStatus && matchesDate && matchesQuery
              }
              .sortedByDescending { maxOf(it.updatedAtEpochMs, it.createdAtEpochMs) }
          }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (!state.isOwnerAdmin) {
            item {
              AdminOwnerOnlyNoticeCard()
            }
          }
          item {
            OutlinedTextField(
              value = referralHistoryQuery,
              onValueChange = { referralHistoryQuery = it },
              label = { Text(t("Search Referrer, Referred, Code, Mobile, or TXID", "रेफरर, रेफर्ड, कोड, मोबाइल या TXID खोजें")) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TurqIcon) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("admin_ref_hist_search_input"),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = TurqPrimary,
                  unfocusedBorderColor = TurqBorder,
                  focusedTextColor = TurqTextPrimary,
                  unfocusedTextColor = TurqTextPrimary,
                ),
            )
          }
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(AdminReferralFilter.entries) { filter ->
                val selected = referralStatusFilter == filter
                FilterChip(
                  selected = selected,
                  onClick = { referralStatusFilter = filter },
                  label = { Text(filter.localizedLabel()) },
                  modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ref_hist_status_${filter.name}"),
                  border =
                    FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = selected,
                      borderColor = TurqBorder,
                      selectedBorderColor = TurqPrimary,
                    ),
                  colors =
                    FilterChipDefaults.filterChipColors(
                      containerColor = TurqCardWhite,
                      labelColor = TurqTextPrimary,
                      selectedContainerColor = TurqPrimary,
                      selectedLabelColor = PnpWhite,
                    ),
                )
              }
            }
          }
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(AdminReferralHistoryDateFilter.entries) { dateFilter ->
                val selected = referralDateFilter == dateFilter
                FilterChip(
                  selected = selected,
                  onClick = { referralDateFilter = dateFilter },
                  label = { Text(dateFilter.localizedLabel()) },
                  modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ref_hist_date_${dateFilter.name}"),
                  border =
                    FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = selected,
                      borderColor = TurqBorder,
                      selectedBorderColor = TurqPrimary,
                    ),
                  colors =
                    FilterChipDefaults.filterChipColors(
                      containerColor = TurqCardWhite,
                      labelColor = TurqTextPrimary,
                      selectedContainerColor = TurqPrimary,
                      selectedLabelColor = PnpWhite,
                    ),
                )
              }
            }
          }
          item {
            Text(
              text = t(
                "Showing ${filteredHistory.size} of ${state.allReferralRecordsForAdmin.size} referrals",
                "${state.allReferralRecordsForAdmin.size} में से ${filteredHistory.size} रेफरल दिखा रहे हैं",
              ),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = TurqTextSecondary,
            )
          }
          if (filteredHistory.isEmpty()) {
            item {
              AdminEmptyCard(t("No referral history records match your current search or filter criteria.", "आपकी वर्तमान खोज या फ़िल्टर से कोई रेफरल इतिहास मेल नहीं खाता।"))
            }
          } else {
            items(filteredHistory, key = { it.referralId }) { ref ->
              AdminReferralHistoryCard(
                referral = ref,
                onOpenDetails = {
                  referralReviewNoteInput = ""
                  selectedReferralForDetail = ref
                },
              )
            }
          }
        }
      }
    }
  }

  if (rejectWithdrawalTargetId != null || rejectDepositTargetId != null) {
    val isWithdrawal = rejectWithdrawalTargetId != null
    AlertDialog(
      onDismissRequest = {
        rejectWithdrawalTargetId = null
        rejectDepositTargetId = null
      },
      containerColor = TurqCardWhite,
      titleContentColor = TurqTextPrimary,
      textContentColor = TurqTextSecondary,
      title = {
        Text(
          if (isWithdrawal) t("Reject Withdrawal", "निकासी अस्वीकार करें")
          else t("Reject Deposit", "जमा अस्वीकार करें"),
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = t("Provide a clear rejection reason for the audit record:", "ऑडिट रिकॉर्ड के लिए स्पष्ट अस्वीकृति कारण दर्ज करें:"),
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = rejectReasonInput,
            onValueChange = {
              rejectReasonInput = it
              rejectDialogError = null
            },
            label = { Text(t("Rejection Reason", "अस्वीकृति का कारण")) },
            singleLine = false,
            modifier = Modifier.fillMaxWidth().testTag("admin_reject_reason_input"),
          )
          if (!rejectDialogError.isNullOrBlank()) {
            Text(
              localizeRuntimeMessage(rejectDialogError!!, LocalAppLanguage.current),
              color = PnpError,
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val clean = rejectReasonInput.trim()
            if (clean.isEmpty()) {
              rejectDialogError = "Rejection reason is required."
              return@Button
            }
            val wId = rejectWithdrawalTargetId
            val dId = rejectDepositTargetId
            rejectWithdrawalTargetId = null
            rejectDepositTargetId = null
            if (wId != null) {
              onRejectWithdrawal(wId, clean) { _, msg -> onShowMessage(msg) }
            } else if (dId != null) {
              onRejectDeposit(dId, clean) { _, msg -> onShowMessage(msg) }
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = PnpError, contentColor = PnpWhite),
          modifier = Modifier.heightIn(min = 48.dp).testTag("admin_reject_confirm_button"),
        ) {
          Text(t("Reject", "अस्वीकार करें"))
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            rejectWithdrawalTargetId = null
            rejectDepositTargetId = null
          },
        ) {
          Text(t("Cancel", "रद्द करें"))
        }
      },
    )
  }

  if (completeWithdrawalTargetId != null) {
    AlertDialog(
      onDismissRequest = { completeWithdrawalTargetId = null },
      containerColor = TurqCardWhite,
      titleContentColor = TurqTextPrimary,
      textContentColor = TurqTextSecondary,
      title = { Text(t("Mark Withdrawal Completed", "निकासी को पूर्ण चिह्नित करें")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = t("Enter the verified payout Transaction Confirmation ID to complete this withdrawal.", "इस निकासी को पूरा करने के लिए सत्यापित पेआउट लेनदेन पुष्टि ID दर्ज करें।"),
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = completeTxInput,
            onValueChange = {
              completeTxInput = it
              completeDialogError = null
            },
            label = { Text(t("Transaction Confirmation ID", "लेनदेन पुष्टि ID")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_complete_tx_input"),
          )
          if (!completeDialogError.isNullOrBlank()) {
            Text(
              localizeRuntimeMessage(completeDialogError!!, LocalAppLanguage.current),
              color = PnpError,
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val cleanTx = completeTxInput.trim()
            if (cleanTx.isEmpty()) {
              completeDialogError = "Transaction Confirmation ID is required."
              return@Button
            }
            val targetId = completeWithdrawalTargetId ?: return@Button
            completeWithdrawalTargetId = null
            onCompleteWithdrawal(targetId, cleanTx) { _, msg -> onShowMessage(msg) }
          },
          colors = ButtonDefaults.buttonColors(containerColor = PnpSuccess, contentColor = PnpWhite),
          modifier = Modifier.heightIn(min = 48.dp).testTag("admin_complete_confirm_button"),
        ) {
          Text(t("Mark Completed", "पूर्ण चिह्नित करें"))
        }
      },
      dismissButton = {
        TextButton(onClick = { completeWithdrawalTargetId = null }) {
          Text(t("Cancel", "रद्द करें"))
        }
      },
    )
  }

  selectedReferralForDetail?.let { detail ->
    val liveDetail =
      state.allReferralRecordsForAdmin.firstOrNull { it.referralId == detail.referralId } ?: detail
    val bonusCreditedAtLabel =
      liveDetail.bonusCreditedAtEpochMs?.takeIf { it > 0L }?.let { ms ->
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(ms))
      } ?: if (liveDetail.bonusCredited) t("Credited", "क्रेडिट") else t("Not Credited Yet", "अभी क्रेडिट नहीं हुआ")
    AlertDialog(
      onDismissRequest = { selectedReferralForDetail = null },
      modifier = Modifier.testTag("admin_ref_hist_detail_dialog"),
      containerColor = TurqCardWhite,
      titleContentColor = TurqTextPrimary,
      textContentColor = TurqTextSecondary,
      title = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = t("Referral Audit Details", "रेफरल ऑडिट विवरण"),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = liveDetail.referralId,
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
              color = TurqTextSecondary,
            )
          }
          AdminStatusPill(
            label = if (liveDetail.suspiciousFlag) t("Flagged", "संदिग्ध") else liveDetail.status.localizedLabel(),
            rawStatus = if (liveDetail.suspiciousFlag) "Flagged" else liveDetail.status.label,
          )
        }
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AdminKeyValueRow(
            t("Referrer", "रेफरर"),
            listOf(liveDetail.referrerName.ifBlank { t("Member", "सदस्य") }, liveDetail.referrerUserId)
              .filter { it.isNotBlank() }
              .joinToString(" • "),
          )
          if (liveDetail.referrerNormalizedMobile.isNotBlank()) {
            AdminKeyValueRow(t("Referrer Mobile", "रेफरर मोबाइल"), liveDetail.referrerNormalizedMobile, mono = true)
          }
          AdminKeyValueRow(t("Referral Code", "रेफरल कोड"), liveDetail.referrerCode.ifBlank { "-" }, mono = true)
          AdminKeyValueRow(
            t("Referred User", "रेफर किया गया उपयोगकर्ता"),
            listOf(liveDetail.referredDisplayName.ifBlank { t("Member", "सदस्य") }, liveDetail.referredUserId)
              .filter { it.isNotBlank() }
              .joinToString(" • "),
          )
          if (liveDetail.referredNormalizedMobile.isNotBlank()) {
            AdminKeyValueRow(t("Referred Mobile", "रेफर किया गया मोबाइल"), liveDetail.referredNormalizedMobile, mono = true)
          }
          AdminKeyValueRow(t("Referral Type", "रेफरल प्रकार"), liveDetail.referralType)
          AdminKeyValueRow(t("Referral Date", "रेफरल तिथि"), liveDetail.referralDate.ifBlank { "-" })
          AdminKeyValueRow(t("Attribution Source", "स्रोत"), liveDetail.attributionSource.localizedLabel())
          AdminKeyValueRow(t("APK Downloaded", "APK डाउनलोड"), if (liveDetail.apkDownloaded) t("Yes", "हाँ") else t("No", "नहीं"))

          HorizontalDivider(color = TurqBorder)
          Text(
            text = t("Qualification & Bonus Payout", "योग्यता और बोनस भुगतान"),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TurqTextPrimary,
          )
          AdminKeyValueRow(
            t("Verified Deposit", "सत्यापित जमा"),
            "${formatInr(liveDetail.verifiedCumulativeDepositInr)} / ${formatInr(liveDetail.targetDepositInr)}",
            mono = true,
          )
          LinearProgressIndicator(
            progress = { liveDetail.progressFraction },
            color = TurqPrimary,
            trackColor = TurqSoft,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
          )
          AdminKeyValueRow(
            t("Deposit TXIDs", "जमा TXID"),
            if (liveDetail.creditedDepositTxIds.isEmpty()) t("None", "कोई नहीं") else liveDetail.creditedDepositTxIds.joinToString(", "),
            mono = true,
          )
          AdminKeyValueRow(t("Bonus Amount", "बोनस राशि"), formatInr(liveDetail.bonusAmountInr), mono = true)
          AdminKeyValueRow(
            t("Bonus Credited", "बोनस क्रेडिट"),
            if (liveDetail.bonusCredited) t("Yes ($bonusCreditedAtLabel)", "हाँ ($bonusCreditedAtLabel)") else t("No", "नहीं"),
          )
          AdminKeyValueRow(
            t("Bonus TXN ID", "बोनस TXN ID"),
            liveDetail.bonusTransactionId?.takeIf { it.isNotBlank() } ?: t("Not Issued", "जारी नहीं"),
            mono = true,
          )

          HorizontalDivider(color = TurqBorder)
          Text(
            text = t("Compliance & Audit Trail", "अनुपालन और ऑडिट ट्रेल"),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TurqTextPrimary,
          )
          AdminKeyValueRow(
            t("Compliance Status", "अनुपालन स्थिति"),
            if (liveDetail.complianceVerified) t("Verified", "सत्यापित") else t("Hold / Review Required", "होल्ड / समीक्षा आवश्यक"),
          )
          AdminKeyValueRow(t("Reviewed By", "समीक्षाकर्ता"), liveDetail.reviewedByAdminId?.ifBlank { "-" } ?: "-")
          if (liveDetail.suspiciousFlag) {
            AdminKeyValueRow(
              t("Suspicious Flag", "संदिग्ध फ्लैग"),
              liveDetail.suspiciousReason.ifBlank { t("Flagged for admin review", "एडमिन समीक्षा के लिए चिह्नित") },
            )
          }
          if (liveDetail.rejectionReason.isNotBlank()) {
            AdminKeyValueRow(t("Rejection Reason", "अस्वीकृति का कारण"), liveDetail.rejectionReason)
          }

          if (liveDetail.reviewHistory.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            liveDetail.reviewHistory.forEach { entry ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = TurqSoft,
                border = BorderStroke(1.dp, TurqBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = entry.action,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = TurqDeep,
                    )
                    Text(
                      text = entry.timestampLabel,
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                      color = TurqTextSecondary,
                    )
                  }
                  if (entry.note.isNotBlank() || entry.actorEmail.isNotBlank()) {
                    Text(
                      text = listOfNotNull(
                        entry.actorEmail.takeIf { it.isNotBlank() },
                        entry.note.takeIf { it.isNotBlank() },
                      ).joinToString(" • "),
                      style = MaterialTheme.typography.bodySmall,
                      color = TurqTextSecondary,
                    )
                  }
                }
              }
            }
          }

          if (state.isOwnerAdmin && !liveDetail.bonusCredited) {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
              value = referralReviewNoteInput,
              onValueChange = { referralReviewNoteInput = it },
              label = { Text(t("Admin Audit Note / Reason (Optional)", "एडमिन ऑडिट नोट / कारण (वैकल्पिक)")) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("admin_ref_hist_note_input"),
            )
          }
        }
      },
      confirmButton = {
        if (state.isOwnerAdmin && !liveDetail.bonusCredited) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
              onClick = {
                val note = referralReviewNoteInput.trim()
                onReviewReferral(liveDetail.referralId, true, note) { ok, msg ->
                  onShowMessage(msg)
                  if (ok) selectedReferralForDetail = null
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = PnpSuccess, contentColor = PnpWhite),
              modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ref_hist_approve_${liveDetail.referralId}"),
            ) {
              Text(t("Approve", "स्वीकृत करें"))
            }
            OutlinedButton(
              onClick = {
                val note = referralReviewNoteInput.trim().ifBlank { "Flagged in Referral History audit" }
                onFlagReferral(liveDetail.referralId, note) { ok, msg ->
                  onShowMessage(msg)
                  if (ok) selectedReferralForDetail = null
                }
              },
              border = BorderStroke(1.dp, PnpPending),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpPending),
              modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ref_hist_flag_${liveDetail.referralId}"),
            ) {
              Text(t("Flag", "फ्लैग"))
            }
            OutlinedButton(
              onClick = {
                val note = referralReviewNoteInput.trim().ifBlank { "Rejected by Admin" }
                onReviewReferral(liveDetail.referralId, false, note) { ok, msg ->
                  onShowMessage(msg)
                  if (ok) selectedReferralForDetail = null
                }
              },
              border = BorderStroke(1.dp, PnpError),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpError),
              modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ref_hist_reject_${liveDetail.referralId}"),
            ) {
              Text(t("Reject", "अस्वीकार करें"))
            }
          }
        } else {
          TextButton(onClick = { selectedReferralForDetail = null }) {
            Text(t("Close", "बंद करें"))
          }
        }
      },
      dismissButton = {
        if (state.isOwnerAdmin && !liveDetail.bonusCredited) {
          TextButton(onClick = { selectedReferralForDetail = null }) {
            Text(t("Close", "बंद करें"))
          }
        }
      },
    )
  }
}

@Composable
private fun AdminOrderResultCard(
  result: AdminOrderSearchResult,
  onCopyCode: (String) -> Unit,
) {
  PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("admin_order_result_card")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(t("Order ID", "ऑर्डर ID"), style = MaterialTheme.typography.labelSmall, color = TurqTextSecondary)
        Text(
          text = result.orderCode,
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
          color = TurqDeep,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AdminStatusPill(
          label = localizeRuntimeMessage(result.currentStatus, LocalAppLanguage.current),
          rawStatus = result.currentStatus,
        )
        IconButton(
          onClick = { onCopyCode(result.orderCode) },
          modifier = Modifier.size(48.dp).testTag("admin_order_copy_code"),
        ) {
          Icon(Icons.Default.ContentCopy, contentDescription = t("Copy Order ID", "ऑर्डर ID कॉपी करें"), tint = TurqPrimary)
        }
      }
    }
    HorizontalDivider(color = TurqBorder, modifier = Modifier.padding(vertical = 8.dp))
    AdminKeyValueRow(t("User Name", "उपयोगकर्ता नाम"), result.userName.ifBlank { t("Member", "सदस्य") })
    AdminKeyValueRow(t("User ID", "उपयोगकर्ता ID"), result.userId.ifBlank { "-" }, mono = true)
    AdminKeyValueRow(t("Amount", "राशि"), formatInr(result.amountInr), mono = true)
    AdminKeyValueRow(t("Order Date", "ऑर्डर तिथि"), result.orderDate.ifBlank { "-" })
    AdminKeyValueRow(t("Order Time", "ऑर्डर समय"), result.orderTime.ifBlank { "-" })
    AdminKeyValueRow(t("Payment Method", "भुगतान विधि"), result.paymentMethod.ifBlank { "-" })
    AdminKeyValueRow(t("Payout Wallet", "पेआउट वॉलेट"), result.payoutWallet.ifBlank { t("Not Configured", "सेट नहीं") })
    AdminKeyValueRow(t("Payout UPI", "पेआउट UPI"), result.payoutUpi.ifBlank { t("Not Configured", "सेट नहीं") }, mono = true)
    AdminKeyValueRow(t("Transaction ID", "लेनदेन ID"), result.transactionId.ifBlank { t("Pending", "लंबित") }, mono = true)

    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = t("Status Change History", "स्थिति परिवर्तन इतिहास"),
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = TurqTextPrimary,
    )
    Spacer(modifier = Modifier.height(6.dp))
    if (result.statusHistory.isEmpty()) {
      Text(t("No status transitions recorded yet.", "अभी तक कोई स्थिति परिवर्तन दर्ज नहीं हुआ है।"), style = MaterialTheme.typography.bodySmall, color = TurqTextSecondary)
    } else {
      result.statusHistory.forEach { entry ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = TurqSoft,
          border = BorderStroke(1.dp, TurqBorder),
          modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = entry.status,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TurqDeep,
              )
              Text(
                text = entry.changedAtLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                color = TurqTextSecondary,
              )
            }
            if (entry.changedBy.isNotBlank() || entry.note.isNotBlank()) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = listOfNotNull(
                  entry.changedBy.takeIf { it.isNotBlank() }?.let { t("By: $it", "द्वारा: $it") },
                  entry.note.takeIf { it.isNotBlank() },
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = TurqTextSecondary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminRewardCard(reward: RewardHistoryRecord) {
  PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("admin_reward_card_${reward.rewardTxId}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = reward.rewardType,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TurqTextPrimary,
        )
        Text(
          text = reward.rewardDateTime,
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
          color = TurqTextSecondary,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = formatInr(reward.amountInr),
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
          color = PnpSuccess,
        )
        AdminStatusPill(
          label = localizeRuntimeMessage(reward.status, LocalAppLanguage.current),
          rawStatus = reward.status,
        )
      }
    }
    HorizontalDivider(color = TurqBorder, modifier = Modifier.padding(vertical = 8.dp))
    AdminKeyValueRow(t("User Name", "उपयोगकर्ता नाम"), reward.userName.ifBlank { t("Member", "सदस्य") })
    AdminKeyValueRow(t("User ID", "उपयोगकर्ता ID"), reward.userId.ifBlank { "-" }, mono = true)
    AdminKeyValueRow(t("Reward TXN ID", "इनाम TXN ID"), reward.rewardTxId.ifBlank { reward.id }, mono = true)
    if (reward.note.isNotBlank()) {
      AdminKeyValueRow(t("Details", "विवरण"), reward.note)
    }
  }
}

@Composable
private fun AdminWithdrawalCard(
  withdrawal: ManagedWithdrawalRequest,
  canManageFinancials: Boolean,
  onApprove: () -> Unit,
  onRejectClick: () -> Unit,
  onCompleteClick: () -> Unit,
) {
  PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("admin_wdr_card_${withdrawal.id}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = formatInr(withdrawal.amountInr),
          style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
          color = TurqDeep,
        )
        Text(
          text = "${withdrawal.method.label} • ${withdrawal.createdAt}",
          style = MaterialTheme.typography.labelSmall,
          color = TurqTextSecondary,
        )
      }
      AdminStatusPill(label = withdrawal.status.localizedLabel(), rawStatus = withdrawal.status.label)
    }
    HorizontalDivider(color = TurqBorder, modifier = Modifier.padding(vertical = 8.dp))
    AdminKeyValueRow(t("Withdrawal ID", "निकासी ID"), withdrawal.id, mono = true)
    AdminKeyValueRow(t("User Name", "उपयोगकर्ता नाम"), withdrawal.userName.ifBlank { t("Member", "सदस्य") })
    AdminKeyValueRow(t("User ID", "उपयोगकर्ता ID"), withdrawal.userId, mono = true)
    AdminKeyValueRow(
      t("Payout Destination", "पेआउट गंतव्य"),
      withdrawal.upiId.ifBlank {
        listOf(withdrawal.bankName, withdrawal.bankAccountNumber, withdrawal.ifscCode)
          .filter { it.isNotBlank() }
          .joinToString(" • ")
          .ifBlank { withdrawal.payoutWallet.ifBlank { t("Not Configured", "सेट नहीं") } }
      },
      mono = true,
    )
    if (withdrawal.payoutWallet.isNotBlank()) {
      AdminKeyValueRow(t("Payout Wallet", "पेआउट वॉलेट"), withdrawal.payoutWallet)
    }
    AdminKeyValueRow(t("Transaction ID", "लेनदेन ID"), withdrawal.transactionId.ifBlank { t("Pending", "लंबित") }, mono = true)
    if (withdrawal.rejectionReason.isNotBlank()) {
      AdminKeyValueRow(t("Rejection Reason", "अस्वीकृति का कारण"), withdrawal.rejectionReason)
    }

    if (withdrawal.statusHistory.isNotEmpty()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(t("Status History", "स्थिति इतिहास"), style = MaterialTheme.typography.labelMedium, color = TurqTextPrimary)
      withdrawal.statusHistory.forEach { hist ->
        Text(
          text = "${hist.changedAtLabel} • ${hist.status} (${hist.note.ifBlank { hist.changedBy }})",
          style = MaterialTheme.typography.labelSmall,
          color = TurqTextSecondary,
        )
      }
    }

    val canApprove = withdrawal.status == ManagedWithdrawalStatus.PENDING
    val canReject =
      withdrawal.status != ManagedWithdrawalStatus.SUCCESS &&
        withdrawal.status != ManagedWithdrawalStatus.REJECTED &&
        withdrawal.status != ManagedWithdrawalStatus.EXPIRED
    val canComplete =
      withdrawal.status != ManagedWithdrawalStatus.SUCCESS &&
        withdrawal.status != ManagedWithdrawalStatus.REJECTED

    if (canManageFinancials && (canApprove || canReject || canComplete)) {
      Spacer(modifier = Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canApprove) {
          Button(
            onClick = onApprove,
            colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_wdr_approve_${withdrawal.id}"),
          ) {
            Text(t("Approve", "स्वीकृत"))
          }
        }
        if (canComplete) {
          Button(
            onClick = onCompleteClick,
            colors = ButtonDefaults.buttonColors(containerColor = PnpSuccess, contentColor = PnpWhite),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_wdr_complete_${withdrawal.id}"),
          ) {
            Text(t("Complete", "पूर्ण"))
          }
        }
        if (canReject) {
          OutlinedButton(
            onClick = onRejectClick,
            border = BorderStroke(1.dp, PnpError),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpError),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_wdr_reject_${withdrawal.id}"),
          ) {
            Text(t("Reject", "अस्वीकार"))
          }
        }
      }
    }
  }
}

@Composable
private fun AdminDepositOperationCard(
  deposit: DepositRequest,
  canManageFinancials: Boolean,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("admin_dep_card_${deposit.id}")) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(
        text = "${deposit.depositCode} • ${formatInr(deposit.amountInr)}",
        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
        color = TurqTextPrimary,
      )
      AdminStatusPill(label = deposit.status.localizedLabel(), rawStatus = deposit.status.label)
    }
    Spacer(modifier = Modifier.height(6.dp))
    AdminKeyValueRow(t("User", "उपयोगकर्ता"), "${deposit.userName} (${deposit.userId})")
    AdminKeyValueRow(t("Method", "विधि"), deposit.paymentMethod)
    AdminKeyValueRow("TXN ID", deposit.transactionId, mono = true)
    if (canManageFinancials) {
      Spacer(modifier = Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onApprove,
          colors = ButtonDefaults.buttonColors(containerColor = PnpSuccess, contentColor = PnpWhite),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_dep_approve_${deposit.id}"),
        ) {
          Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(t("Approve", "स्वीकृत"))
        }
        OutlinedButton(
          onClick = onReject,
          border = BorderStroke(1.dp, PnpError),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpError),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_dep_reject_${deposit.id}"),
        ) {
          Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(t("Reject", "अस्वीकार"))
        }
      }
    }
  }
}

@Composable
private fun AdminPublicPaymentCard(
  tx: OrderPaymentTransaction,
  canManageFinancials: Boolean,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  PnpCard(useTurquoiseTheme = true) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(
        text = "${t("Order", "ऑर्डर")} ${tx.orderId} • ${formatInr(tx.amountInr)}",
        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
        color = TurqTextPrimary,
      )
      AdminStatusPill(label = tx.status.localizedLabel(), rawStatus = tx.status.label)
    }
    Spacer(modifier = Modifier.height(6.dp))
    AdminKeyValueRow(t("Payer", "भुगतानकर्ता"), "${tx.payerUserName} (${tx.payerUserId})")
    AdminKeyValueRow(t("Receiver", "प्राप्तकर्ता"), "${tx.receiverUserName} (${tx.receiverUserId})")
    AdminKeyValueRow("TXN ID", tx.transactionId, mono = true)
    if (canManageFinancials) {
      Spacer(modifier = Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onApprove,
          colors = ButtonDefaults.buttonColors(containerColor = PnpSuccess, contentColor = PnpWhite),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_ptx_approve_${tx.id}"),
        ) {
          Text(t("Verify & Settle", "सत्यापित करें और निपटान करें"))
        }
        OutlinedButton(
          onClick = onReject,
          border = BorderStroke(1.dp, PnpError),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpError),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_ptx_reject_${tx.id}"),
        ) {
          Text(t("Reject", "अस्वीकार"))
        }
      }
    }
  }
}

@Composable
private fun AdminReferralOperationCard(
  referral: ReferralRecord,
  canManageFinancials: Boolean,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  PnpCard(useTurquoiseTheme = true) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(
        text = "${referral.referredDisplayName} (${referral.referredUserId})",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = TurqTextPrimary,
      )
      AdminStatusPill(label = referral.status.localizedLabel(), rawStatus = referral.status.label)
    }
    Spacer(modifier = Modifier.height(6.dp))
    AdminKeyValueRow(t("Referrer ID", "रेफरर ID"), referral.referrerUserId, mono = true)
    AdminKeyValueRow(t("Progress", "प्रगति"), "${formatInr(referral.verifiedCumulativeDepositInr)} / ${formatInr(referral.targetDepositInr)}", mono = true)
    if (referral.suspiciousFlag) {
      AdminKeyValueRow(t("Flagged", "फ्लैग्ड"), referral.suspiciousReason.ifBlank { t("Flagged", "फ्लैग्ड") })
    }
    if (canManageFinancials) {
      Spacer(modifier = Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onApprove,
          colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_ref_approve_${referral.referralId}"),
        ) {
          Text(t("Approve Bonus", "बोनस स्वीकृत करें"))
        }
        OutlinedButton(
          onClick = onReject,
          border = BorderStroke(1.dp, PnpError),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpError),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_ref_reject_${referral.referralId}"),
        ) {
          Text(t("Reject", "अस्वीकार"))
        }
      }
    }
  }
}

@Composable
private fun AdminReferralHistoryCard(
  referral: ReferralRecord,
  onOpenDetails: () -> Unit,
) {
  PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("admin_ref_hist_card_${referral.referralId}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${referral.referredDisplayName.ifBlank { t("Member", "सदस्य") }} (${referral.referredUserId})",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TurqTextPrimary,
        )
        Text(
          text = "${t("Referrer:", "रेफरर:")} ${referral.referrerName.ifBlank { referral.referrerUserId }} • ${referral.referrerCode}",
          style = MaterialTheme.typography.labelSmall,
          color = TurqTextSecondary,
        )
      }
      AdminStatusPill(
        label = if (referral.suspiciousFlag && referral.status != ReferralStatus.REJECTED) t("Flagged", "फ्लैग्ड") else referral.status.localizedLabel(),
        rawStatus = if (referral.suspiciousFlag && referral.status != ReferralStatus.REJECTED) "Flagged" else referral.status.label,
      )
    }
    HorizontalDivider(color = TurqBorder, modifier = Modifier.padding(vertical = 8.dp))
    AdminKeyValueRow(t("Date", "तिथि"), referral.referralDate.ifBlank { "-" })
    AdminKeyValueRow(t("Source", "स्रोत"), "${referral.attributionSource.localizedLabel()} • APK: ${if (referral.apkDownloaded) t("Yes", "हाँ") else t("No", "नहीं")}")
    AdminKeyValueRow(
      t("Verified Deposit", "सत्यापित जमा"),
      "${formatInr(referral.verifiedCumulativeDepositInr)} / ${formatInr(referral.targetDepositInr)}",
      mono = true,
    )
    Spacer(modifier = Modifier.height(6.dp))
    LinearProgressIndicator(
      progress = { referral.progressFraction },
      color = TurqPrimary,
      trackColor = TurqSoft,
      modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
    )
    Spacer(modifier = Modifier.height(6.dp))
    AdminKeyValueRow(
      t("Bonus", "बोनस"),
      if (referral.bonusCredited) {
        "${formatInr(referral.bonusAmountInr)} (${referral.bonusTransactionId ?: t("Credited", "क्रेडिट")})"
      } else {
        "${formatInr(referral.bonusAmountInr)} (${t("Pending", "लंबित")})"
      },
      mono = true,
    )
    if (referral.suspiciousFlag && referral.suspiciousReason.isNotBlank()) {
      AdminKeyValueRow(t("Compliance Note", "अनुपालन नोट"), referral.suspiciousReason)
    } else if (referral.rejectionReason.isNotBlank()) {
      AdminKeyValueRow(t("Rejection Reason", "अस्वीकृति का कारण"), referral.rejectionReason)
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
      onClick = onOpenDetails,
      border = BorderStroke(1.dp, RedBorder),
      colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_ref_hist_open_${referral.referralId}"),
    ) {
      Text(t("View Full Audit Details", "पूर्ण ऑडिट विवरण देखें"))
    }
  }
}

@Composable
private fun AdminOwnerOnlyNoticeCard() {
  PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("admin_owner_only_notice")) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Default.Lock, contentDescription = t("Owner permission required", "मालिक की अनुमति आवश्यक"), tint = PnpPending)
      Text(
        text = t("Owner-Only Financial Controls", "केवल मालिक वित्तीय नियंत्रण"),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = TurqTextPrimary,
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = t("Wallet balance adjustments, payout approvals, money deductions, and crypto controls require Owner privileges.", "वॉलेट बैलेंस समायोजन, पेआउट स्वीकृति, राशि कटौती और क्रिप्टो नियंत्रण के लिए मालिक विशेषाधिकार आवश्यक हैं।"),
      style = MaterialTheme.typography.bodySmall,
      color = TurqTextSecondary,
    )
  }
}

@Composable
private fun AdminStatusPill(
  label: String,
  rawStatus: String = label,
) {
  val lower = rawStatus.lowercase()
  val (bg, fg) =
    when {
      lower.contains("success") || lower.contains("completed") || lower.contains("credited") || lower.contains("approved") ->
        PnpSuccessBg to PnpSuccess
      lower.contains("reject") || lower.contains("fail") || lower.contains("expired") || lower.contains("cancel") ->
        PnpErrorBg to PnpError
      else -> PnpPendingBg to PnpPending
    }
  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
  ) {
    Text(
      text = label,
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun AdminKeyValueRow(
  label: String,
  value: String,
  mono: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = TurqTextSecondary,
      modifier = Modifier.padding(end = 8.dp),
    )
    Text(
      text = value,
      style =
        if (mono) MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium)
        else MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
      color = TurqTextPrimary,
    )
  }
}

@Composable
private fun AdminEmptyCard(message: String) {
  PnpCard(useTurquoiseTheme = true) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = TurqTextSecondary,
    )
  }
}
