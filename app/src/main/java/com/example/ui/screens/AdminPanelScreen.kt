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
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
import com.example.ui.theme.PnpPending
import com.example.ui.theme.PnpPendingBg
import com.example.ui.theme.PnpSuccess
import com.example.ui.theme.PnpSuccessBg
import com.example.ui.theme.PnpWhite
import com.example.ui.theme.TurqBackground
import com.example.ui.theme.TurqBackgroundSecondary
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqDeep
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

private enum class AdminReferralHistoryDateFilter(val label: String, val daysWindow: Long?) {
  ALL("All Dates", null),
  TODAY("Today", 1L),
  LAST_7_DAYS("Last 7 Days", 7L),
  LAST_30_DAYS("Last 30 Days", 30L),
}

private enum class AdminWithdrawalStatusFilter(val label: String) {
  ALL("All"),
  PENDING("Pending"),
  APPROVED("Approved"),
  REJECTED("Rejected"),
  COMPLETED("Completed"),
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
    PnpTopBar(title = "Admin Panel", onBack = onBack, useTurquoiseTheme = true)

    if (!state.isReferralAdminAuthorized) {
      Box(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        contentAlignment = Alignment.Center,
      ) {
        PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("admin_unauthorized_card")) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.Lock, contentDescription = "Unauthorized", tint = PnpError)
            Text(
              text = "Unauthorized Access",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = PnpError,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Admin privileges are required to view order lookups, reward logs, and payout operations.",
            style = MaterialTheme.typography.bodySmall,
            color = TurqTextSecondary,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_unauthorized_back"),
          ) {
            Text("Go Back")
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
          label = { Text(tab.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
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
                  text = "Search by 8-Character Order ID",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TurqTextPrimary,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Enter an exact 8-character alphanumeric Order ID (A-Z, 0-9) to view user details, payout destination, transaction ID, and complete status history.",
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
                label = { Text("Order ID (e.g. A7K9M2P4)") },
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
                Icon(Icons.Default.Search, contentDescription = "Search Order", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isSearchingOrder) "Searching..." else "Search Order")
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
                  text = orderSearchError!!,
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
              label = { Text("Filter by User ID, Name, or Reward TXN ID") },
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
              AdminEmptyCard("No real reward history records found.")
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
              label = { Text("Filter by User ID, Withdrawal ID, or TXN ID") },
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
                  label = { Text(filter.label) },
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
              AdminEmptyCard("No withdrawal records match the current filter.")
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
              text = "Pending Deposits (${pendingDeposits.size})",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TurqTextPrimary,
            )
          }
          if (pendingDeposits.isEmpty()) {
            item { AdminEmptyCard("No pending deposits requiring approval.") }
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
              text = "Public Order Payment Proofs (${pendingPublicPayments.size})",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TurqTextPrimary,
            )
          }
          if (pendingPublicPayments.isEmpty()) {
            item { AdminEmptyCard("No pending public order payment verifications.") }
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
              text = "Referral Verifications (${reviewableReferrals.size})",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TurqTextPrimary,
            )
          }
          if (reviewableReferrals.isEmpty()) {
            item { AdminEmptyCard("No referrals awaiting admin review.") }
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
              label = { Text("Search Referrer, Referred, Code, Mobile, or TXID") },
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
                  label = { Text(filter.label) },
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
                  label = { Text(dateFilter.label) },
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
              text = "Showing ${filteredHistory.size} of ${state.allReferralRecordsForAdmin.size} referrals",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = TurqTextSecondary,
            )
          }
          if (filteredHistory.isEmpty()) {
            item {
              AdminEmptyCard("No referral history records match your current search or filter criteria.")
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
      title = { Text(if (isWithdrawal) "Reject Withdrawal" else "Reject Deposit") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Provide a clear rejection reason for the audit record:",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = rejectReasonInput,
            onValueChange = {
              rejectReasonInput = it
              rejectDialogError = null
            },
            label = { Text("Rejection Reason") },
            singleLine = false,
            modifier = Modifier.fillMaxWidth().testTag("admin_reject_reason_input"),
          )
          if (!rejectDialogError.isNullOrBlank()) {
            Text(rejectDialogError!!, color = PnpError, style = MaterialTheme.typography.labelSmall)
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
          Text("Reject")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            rejectWithdrawalTargetId = null
            rejectDepositTargetId = null
          },
        ) {
          Text("Cancel")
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
      title = { Text("Mark Withdrawal Completed") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Enter the verified payout Transaction Confirmation ID to complete this withdrawal.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = completeTxInput,
            onValueChange = {
              completeTxInput = it
              completeDialogError = null
            },
            label = { Text("Transaction Confirmation ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_complete_tx_input"),
          )
          if (!completeDialogError.isNullOrBlank()) {
            Text(completeDialogError!!, color = PnpError, style = MaterialTheme.typography.labelSmall)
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
          Text("Mark Completed")
        }
      },
      dismissButton = {
        TextButton(onClick = { completeWithdrawalTargetId = null }) {
          Text("Cancel")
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
      } ?: if (liveDetail.bonusCredited) "Credited" else "Not Credited Yet"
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
              text = "Referral Audit Details",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = liveDetail.referralId,
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
              color = TurqTextSecondary,
            )
          }
          AdminStatusPill(
            label = if (liveDetail.suspiciousFlag) "Flagged" else liveDetail.status.label,
          )
        }
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AdminKeyValueRow(
            "Referrer",
            listOf(liveDetail.referrerName.ifBlank { "Member" }, liveDetail.referrerUserId)
              .filter { it.isNotBlank() }
              .joinToString(" • "),
          )
          if (liveDetail.referrerNormalizedMobile.isNotBlank()) {
            AdminKeyValueRow("Referrer Mobile", liveDetail.referrerNormalizedMobile, mono = true)
          }
          AdminKeyValueRow("Referral Code", liveDetail.referrerCode.ifBlank { "-" }, mono = true)
          AdminKeyValueRow(
            "Referred User",
            listOf(liveDetail.referredDisplayName.ifBlank { "Member" }, liveDetail.referredUserId)
              .filter { it.isNotBlank() }
              .joinToString(" • "),
          )
          if (liveDetail.referredNormalizedMobile.isNotBlank()) {
            AdminKeyValueRow("Referred Mobile", liveDetail.referredNormalizedMobile, mono = true)
          }
          AdminKeyValueRow("Referral Type", liveDetail.referralType)
          AdminKeyValueRow("Referral Date", liveDetail.referralDate.ifBlank { "-" })
          AdminKeyValueRow("Attribution Source", liveDetail.attributionSource.label)
          AdminKeyValueRow("APK Downloaded", if (liveDetail.apkDownloaded) "Yes" else "No")

          HorizontalDivider(color = TurqBorder)
          Text(
            text = "Qualification & Bonus Payout",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TurqTextPrimary,
          )
          AdminKeyValueRow(
            "Verified Deposit",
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
            "Deposit TXIDs",
            if (liveDetail.creditedDepositTxIds.isEmpty()) "None" else liveDetail.creditedDepositTxIds.joinToString(", "),
            mono = true,
          )
          AdminKeyValueRow("Bonus Amount", formatInr(liveDetail.bonusAmountInr), mono = true)
          AdminKeyValueRow(
            "Bonus Credited",
            if (liveDetail.bonusCredited) "Yes ($bonusCreditedAtLabel)" else "No",
          )
          AdminKeyValueRow(
            "Bonus TXN ID",
            liveDetail.bonusTransactionId?.takeIf { it.isNotBlank() } ?: "Not Issued",
            mono = true,
          )

          HorizontalDivider(color = TurqBorder)
          Text(
            text = "Compliance & Audit Trail",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TurqTextPrimary,
          )
          AdminKeyValueRow(
            "Compliance Status",
            if (liveDetail.complianceVerified) "Verified" else "Hold / Review Required",
          )
          AdminKeyValueRow("Reviewed By", liveDetail.reviewedByAdminId?.ifBlank { "-" } ?: "-")
          if (liveDetail.suspiciousFlag) {
            AdminKeyValueRow(
              "Suspicious Flag",
              liveDetail.suspiciousReason.ifBlank { "Flagged for admin review" },
            )
          }
          if (liveDetail.rejectionReason.isNotBlank()) {
            AdminKeyValueRow("Rejection Reason", liveDetail.rejectionReason)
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
              label = { Text("Admin Audit Note / Reason (Optional)") },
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
              Text("Approve")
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
              Text("Flag")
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
              Text("Reject")
            }
          }
        } else {
          TextButton(onClick = { selectedReferralForDetail = null }) {
            Text("Close")
          }
        }
      },
      dismissButton = {
        if (state.isOwnerAdmin && !liveDetail.bonusCredited) {
          TextButton(onClick = { selectedReferralForDetail = null }) {
            Text("Close")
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
        Text("Order ID", style = MaterialTheme.typography.labelSmall, color = TurqTextSecondary)
        Text(
          text = result.orderCode,
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
          color = TurqDeep,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AdminStatusPill(label = result.currentStatus)
        IconButton(
          onClick = { onCopyCode(result.orderCode) },
          modifier = Modifier.size(48.dp).testTag("admin_order_copy_code"),
        ) {
          Icon(Icons.Default.ContentCopy, contentDescription = "Copy Order ID", tint = TurqPrimary)
        }
      }
    }
    HorizontalDivider(color = TurqBorder, modifier = Modifier.padding(vertical = 8.dp))
    AdminKeyValueRow("User Name", result.userName.ifBlank { "Member" })
    AdminKeyValueRow("User ID", result.userId.ifBlank { "-" }, mono = true)
    AdminKeyValueRow("Amount", formatInr(result.amountInr), mono = true)
    AdminKeyValueRow("Order Date", result.orderDate.ifBlank { "-" })
    AdminKeyValueRow("Order Time", result.orderTime.ifBlank { "-" })
    AdminKeyValueRow("Payment Method", result.paymentMethod.ifBlank { "-" })
    AdminKeyValueRow("Payout Wallet", result.payoutWallet.ifBlank { "Not Configured" })
    AdminKeyValueRow("Payout UPI", result.payoutUpi.ifBlank { "Not Configured" }, mono = true)
    AdminKeyValueRow("Transaction ID", result.transactionId.ifBlank { "Pending" }, mono = true)

    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = "Status Change History",
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = TurqTextPrimary,
    )
    Spacer(modifier = Modifier.height(6.dp))
    if (result.statusHistory.isEmpty()) {
      Text("No status transitions recorded yet.", style = MaterialTheme.typography.bodySmall, color = TurqTextSecondary)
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
                  entry.changedBy.takeIf { it.isNotBlank() }?.let { "By: $it" },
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
        AdminStatusPill(label = reward.status)
      }
    }
    HorizontalDivider(color = TurqBorder, modifier = Modifier.padding(vertical = 8.dp))
    AdminKeyValueRow("User Name", reward.userName.ifBlank { "Member" })
    AdminKeyValueRow("User ID", reward.userId.ifBlank { "-" }, mono = true)
    AdminKeyValueRow("Reward TXN ID", reward.rewardTxId.ifBlank { reward.id }, mono = true)
    if (reward.note.isNotBlank()) {
      AdminKeyValueRow("Details", reward.note)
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
      AdminStatusPill(label = withdrawal.status.label)
    }
    HorizontalDivider(color = TurqBorder, modifier = Modifier.padding(vertical = 8.dp))
    AdminKeyValueRow("Withdrawal ID", withdrawal.id, mono = true)
    AdminKeyValueRow("User Name", withdrawal.userName.ifBlank { "Member" })
    AdminKeyValueRow("User ID", withdrawal.userId, mono = true)
    AdminKeyValueRow(
      "Payout Destination",
      withdrawal.upiId.ifBlank {
        listOf(withdrawal.bankName, withdrawal.bankAccountNumber, withdrawal.ifscCode)
          .filter { it.isNotBlank() }
          .joinToString(" • ")
          .ifBlank { withdrawal.payoutWallet.ifBlank { "Not Configured" } }
      },
      mono = true,
    )
    if (withdrawal.payoutWallet.isNotBlank()) {
      AdminKeyValueRow("Payout Wallet", withdrawal.payoutWallet)
    }
    AdminKeyValueRow("Transaction ID", withdrawal.transactionId.ifBlank { "Pending" }, mono = true)
    if (withdrawal.rejectionReason.isNotBlank()) {
      AdminKeyValueRow("Rejection Reason", withdrawal.rejectionReason)
    }

    if (withdrawal.statusHistory.isNotEmpty()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text("Status History", style = MaterialTheme.typography.labelMedium, color = TurqTextPrimary)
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
            Text("Approve")
          }
        }
        if (canComplete) {
          Button(
            onClick = onCompleteClick,
            colors = ButtonDefaults.buttonColors(containerColor = PnpSuccess, contentColor = PnpWhite),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_wdr_complete_${withdrawal.id}"),
          ) {
            Text("Complete")
          }
        }
        if (canReject) {
          OutlinedButton(
            onClick = onRejectClick,
            border = BorderStroke(1.dp, PnpError),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpError),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_wdr_reject_${withdrawal.id}"),
          ) {
            Text("Reject")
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
      AdminStatusPill(label = deposit.status.label)
    }
    Spacer(modifier = Modifier.height(6.dp))
    AdminKeyValueRow("User", "${deposit.userName} (${deposit.userId})")
    AdminKeyValueRow("Method", deposit.paymentMethod)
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
          Text("Approve")
        }
        OutlinedButton(
          onClick = onReject,
          border = BorderStroke(1.dp, PnpError),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpError),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_dep_reject_${deposit.id}"),
        ) {
          Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Reject")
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
        text = "Order ${tx.orderId} • ${formatInr(tx.amountInr)}",
        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
        color = TurqTextPrimary,
      )
      AdminStatusPill(label = tx.status.label)
    }
    Spacer(modifier = Modifier.height(6.dp))
    AdminKeyValueRow("Payer", "${tx.payerUserName} (${tx.payerUserId})")
    AdminKeyValueRow("Receiver", "${tx.receiverUserName} (${tx.receiverUserId})")
    AdminKeyValueRow("TXN ID", tx.transactionId, mono = true)
    if (canManageFinancials) {
      Spacer(modifier = Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onApprove,
          colors = ButtonDefaults.buttonColors(containerColor = PnpSuccess, contentColor = PnpWhite),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_ptx_approve_${tx.id}"),
        ) {
          Text("Verify & Settle")
        }
        OutlinedButton(
          onClick = onReject,
          border = BorderStroke(1.dp, PnpError),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpError),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_ptx_reject_${tx.id}"),
        ) {
          Text("Reject")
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
      AdminStatusPill(label = referral.status.label)
    }
    Spacer(modifier = Modifier.height(6.dp))
    AdminKeyValueRow("Referrer ID", referral.referrerUserId, mono = true)
    AdminKeyValueRow("Progress", "${formatInr(referral.verifiedCumulativeDepositInr)} / ${formatInr(referral.targetDepositInr)}", mono = true)
    if (referral.suspiciousFlag) {
      AdminKeyValueRow("Flagged", referral.suspiciousReason.ifBlank { "Flagged" })
    }
    if (canManageFinancials) {
      Spacer(modifier = Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onApprove,
          colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_ref_approve_${referral.referralId}"),
        ) {
          Text("Approve Bonus")
        }
        OutlinedButton(
          onClick = onReject,
          border = BorderStroke(1.dp, PnpError),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpError),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_ref_reject_${referral.referralId}"),
        ) {
          Text("Reject")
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
          text = "${referral.referredDisplayName.ifBlank { "Member" }} (${referral.referredUserId})",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TurqTextPrimary,
        )
        Text(
          text = "Referrer: ${referral.referrerName.ifBlank { referral.referrerUserId }} • ${referral.referrerCode}",
          style = MaterialTheme.typography.labelSmall,
          color = TurqTextSecondary,
        )
      }
      AdminStatusPill(
        label = if (referral.suspiciousFlag && referral.status != ReferralStatus.REJECTED) "Flagged" else referral.status.label,
      )
    }
    HorizontalDivider(color = TurqBorder, modifier = Modifier.padding(vertical = 8.dp))
    AdminKeyValueRow("Date", referral.referralDate.ifBlank { "-" })
    AdminKeyValueRow("Source", "${referral.attributionSource.label} • APK: ${if (referral.apkDownloaded) "Yes" else "No"}")
    AdminKeyValueRow(
      "Verified Deposit",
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
      "Bonus",
      if (referral.bonusCredited) {
        "${formatInr(referral.bonusAmountInr)} (${referral.bonusTransactionId ?: "Credited"})"
      } else {
        "${formatInr(referral.bonusAmountInr)} (Pending)"
      },
      mono = true,
    )
    if (referral.suspiciousFlag && referral.suspiciousReason.isNotBlank()) {
      AdminKeyValueRow("Compliance Note", referral.suspiciousReason)
    } else if (referral.rejectionReason.isNotBlank()) {
      AdminKeyValueRow("Rejection Reason", referral.rejectionReason)
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
      onClick = onOpenDetails,
      border = BorderStroke(1.dp, TurqPrimary),
      colors = ButtonDefaults.outlinedButtonColors(contentColor = TurqDeep),
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_ref_hist_open_${referral.referralId}"),
    ) {
      Text("View Full Audit Details")
    }
  }
}

@Composable
private fun AdminOwnerOnlyNoticeCard() {
  PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("admin_owner_only_notice")) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Default.Lock, contentDescription = "Owner permission required", tint = PnpPending)
      Text(
        text = "Owner-Only Financial Controls",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = TurqTextPrimary,
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "Wallet balance adjustments, payout approvals, money deductions, and crypto controls require Owner privileges.",
      style = MaterialTheme.typography.bodySmall,
      color = TurqTextSecondary,
    )
  }
}

@Composable
private fun AdminStatusPill(label: String) {
  val lower = label.lowercase()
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
