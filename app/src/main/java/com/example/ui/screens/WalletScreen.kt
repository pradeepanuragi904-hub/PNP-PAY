package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MINIMUM_WITHDRAWAL_ERROR
import com.example.model.PnpUiState
import com.example.model.UpiAccount
import com.example.model.UpiProvider
import com.example.model.WalletTransactionRecord
import com.example.model.WalletTxType
import com.example.model.isValidUpiId
import com.example.model.isValidWithdrawalAmount
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpConfirmDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatUsdt
import androidx.compose.ui.draw.shadow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
import com.example.ui.theme.TurqBackground
import com.example.ui.theme.TurqBackgroundSecondary
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardShadow
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqHeaderEnd
import com.example.ui.theme.TurqHeaderStart
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqLight
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqSuccess
import com.example.ui.theme.TurqSuccessBg
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary
import com.example.ui.theme.TurqWalletEnd
import com.example.ui.theme.TurqWalletStart

private val PayoutAccentTurquoise = TurqIcon
private val PayoutSoftBg = TurqSoft
private val PayoutSoftBorder = TurqBorder

private enum class WalletModalType {
  UPI,
  DEPOSIT,
  PAYOUT,
}

@Composable
fun WalletScreen(
  state: PnpUiState,
  onRefreshWallet: ((Boolean, String) -> Unit) -> Unit,
  onSaveUpi: (UpiProvider, String, (Boolean, String) -> Unit) -> Unit,
  onDeleteUpi: (String, (Boolean, String) -> Unit) -> Unit,
  onToggleUpiEnabled: (String, Boolean, (Boolean, String) -> Unit) -> Unit = { _, _, cb ->
    cb(false, "UPI status toggle unavailable.")
  },
  onVerifyUpi: (String, (Boolean, String) -> Unit) -> Unit = { _, cb ->
    cb(false, "UPI verification unavailable.")
  },
  onSubmitDeposit: (Double, (Boolean, String) -> Unit) -> Unit,
  onSubmitPayout: (Double, String, (Boolean, String) -> Unit) -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenFullHistory: () -> Unit,
  onOpenUsdtDeposit: () -> Unit,
  onOpenWithdrawal: (() -> Unit)? = null,
  onBack: () -> Unit,
) {
  var activeModal by remember { mutableStateOf<WalletModalType?>(null) }
  var selectedProvider by remember { mutableStateOf(UpiProvider.PHONEPE) }
  var upiInput by remember { mutableStateOf("") }
  var amountInput by remember { mutableStateOf("") }
  var selectedUpiId by remember(state.upiAccounts) {
    mutableStateOf(
      state.upiAccounts.firstOrNull { it.isActiveAndVerified() }?.id
        ?: state.upiAccounts.firstOrNull()?.id.orEmpty()
    )
  }
  var modalError by remember { mutableStateOf<String?>(null) }
  var modalLoading by remember { mutableStateOf(false) }

  var statusMessage by remember { mutableStateOf<String?>(null) }
  var statusIsError by remember { mutableStateOf(false) }
  var pendingDeleteUpi by remember { mutableStateOf<UpiAccount?>(null) }

  fun openModal(type: WalletModalType, provider: UpiProvider = selectedProvider) {
    modalError = null
    statusMessage = null
    statusIsError = false
    selectedProvider = provider
    if (type == WalletModalType.UPI) {
      upiInput = ""
    } else {
      amountInput = ""
      if (type == WalletModalType.PAYOUT && selectedUpiId.isBlank()) {
        selectedUpiId = state.upiAccounts.firstOrNull()?.id.orEmpty()
      }
    }
    activeModal = type
  }

  Column(modifier = Modifier.fillMaxSize().background(TurqBackground)) {
    // Brand Header matching PNP Pay Wallet layout
    Surface(
      color = Color.Transparent,
      shadowElevation = 0.dp,
      modifier =
        Modifier
          .fillMaxWidth()
          .shadow(
            elevation = 8.dp,
            ambientColor = TurqCardShadow.copy(alpha = 0.28f),
            spotColor = TurqCardShadow.copy(alpha = 0.28f),
          ),
    ) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(TurqHeaderStart, TurqHeaderEnd)))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.size(48.dp).testTag("wallet_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
            modifier = Modifier.size(30.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "P",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "My Wallet",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "PNP Pay",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.85f),
            )
          }
        }

        IconButton(
          onClick = onOpenNotifications,
          modifier = Modifier.size(48.dp).testTag("wallet_notifications_button"),
        ) {
          BadgedBox(
            badge = {
              if (state.unreadMessageCount > 0) {
                Badge(containerColor = PnpError) {
                  Text(
                    text = state.unreadMessageCount.toString(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                  )
                }
              }
            }
          ) {
            Icon(
              imageVector = Icons.Default.Notifications,
              contentDescription = "Notifications",
              tint = Color.White,
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Available Balance Card
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.Transparent,
          shadowElevation = 0.dp,
          modifier =
            Modifier
              .fillMaxWidth()
              .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = TurqCardShadow.copy(alpha = 0.36f),
                spotColor = TurqCardShadow.copy(alpha = 0.36f),
              )
              .testTag("wallet_balance_card"),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(TurqWalletStart, TurqWalletEnd)))
                .padding(18.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                modifier = Modifier.size(56.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = TurqIcon,
                    modifier = Modifier.size(30.dp),
                  )
                }
              }

              Box(
                modifier =
                  Modifier
                    .width(1.dp)
                    .height(48.dp)
                    .background(Color.White.copy(alpha = 0.3f))
              )

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Available Balance",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.9f),
                )
                Text(
                  text = formatInr(state.previewBalanceInr),
                  style =
                    MaterialTheme.typography.headlineSmall.copy(
                      fontFamily = JetBrainsMono,
                      fontWeight = FontWeight.Bold,
                    ),
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.testTag("wallet_balance_amount"),
                )
                Text(
                  text = "≈ ${formatUsdt(state.previewBalanceUsdt)}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                  color = Color.White.copy(alpha = 0.85f),
                )
              }

              OutlinedButton(
                onClick = {
                  statusMessage = null
                  onRefreshWallet { ok, msg ->
                    statusIsError = !ok
                    statusMessage = msg
                  }
                },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                  ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("wallet_refresh_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = "Refresh wallet",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Refresh", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }

      // Status Feedback Banner (Save UPI / Delete / Pay In / Payout)
      if (!statusMessage.isNullOrBlank()) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (statusIsError) PnpErrorBg else TurqSuccessBg,
            border =
              BorderStroke(
                1.dp,
                if (statusIsError) PnpError.copy(alpha = 0.45f) else TurqBorder,
              ),
            modifier = Modifier.fillMaxWidth().testTag("wallet_status_banner"),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (statusIsError) Icons.Default.Info else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (statusIsError) PnpError else TurqSuccess,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = statusMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = if (statusIsError) PnpError else TurqSuccess,
              )
            }
          }
        }
      }

      // Add UPI Account Section
      item {
        PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("wallet_upi_section")) {
          Text(
            text = "Add UPI Account",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TurqTextPrimary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Select your UPI app and click Add UPI",
            style = MaterialTheme.typography.bodySmall,
            color = TurqTextSecondary,
          )
          Spacer(modifier = Modifier.height(12.dp))

          UpiProvider.entries.forEachIndexed { index, provider ->
            val savedForProvider = state.upiAccounts.filter { it.provider == provider }
            if (index > 0) {
              HorizontalDivider(
                color = TurqBorder.copy(alpha = 0.8f),
                modifier = Modifier.padding(vertical = 8.dp),
              )
            }
            UpiProviderRow(
              provider = provider,
              savedAccounts = savedForProvider,
              onAddClick = { openModal(WalletModalType.UPI, provider) },
              onDeleteClick = { account -> pendingDeleteUpi = account },
              onToggleEnabled = { account, enabled ->
                onToggleUpiEnabled(account.id, enabled) { ok, msg ->
                  statusIsError = !ok
                  statusMessage = msg
                }
              },
              onVerifyClick = { account ->
                onVerifyUpi(account.id) { ok, msg ->
                  statusIsError = !ok
                  statusMessage = msg
                }
              },
            )
          }
        }
      }

      // Pay In / Add Money & Payout / Withdraw Action Cards
      item {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val sideBySide = maxWidth >= 340.dp
          if (sideBySide) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              PayInActionCard(
                modifier = Modifier.weight(1f),
                onClick = { openModal(WalletModalType.DEPOSIT) },
              )
              PayoutActionCard(
                modifier = Modifier.weight(1f),
                onClick = { onOpenWithdrawal?.invoke() ?: openModal(WalletModalType.PAYOUT) },
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              PayInActionCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { openModal(WalletModalType.DEPOSIT) },
              )
              PayoutActionCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpenWithdrawal?.invoke() ?: openModal(WalletModalType.PAYOUT) },
              )
            }
          }
        }
      }

      // USDT Deposit quick link card
      item {
        PnpCard(
          containerColor = TurqBackgroundSecondary,
          borderColor = TurqBorder,
          useTurquoiseTheme = true,
          onClick = onOpenUsdtDeposit,
          modifier = Modifier.testTag("wallet_usdt_shortcut"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = TurqLight,
                border = BorderStroke(1.dp, TurqBorder),
              ) {
                Icon(
                  imageVector = Icons.Default.CurrencyExchange,
                  contentDescription = null,
                  tint = TurqIcon,
                  modifier = Modifier.padding(8.dp).size(20.dp),
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "USDT Deposit (BEP20 / TRC20)",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = TurqTextPrimary,
                )
                Text(
                  text = "Minimum deposit 10 USDT • 1 USDT = ₹114 INR",
                  style = MaterialTheme.typography.bodySmall,
                  color = TurqTextSecondary,
                )
              }
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Open USDT Deposit",
              tint = TurqIcon,
            )
          }
        }
      }

      // Transaction History Section
      item {
        PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("wallet_history_section")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = TurqIcon,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Transaction History",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TurqTextPrimary,
              )
            }
            TextButton(
              onClick = onOpenFullHistory,
              modifier = Modifier.testTag("wallet_see_all_history"),
            ) {
              Text("Full Ledger", color = TurqPrimary, style = MaterialTheme.typography.labelLarge)
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open full payment history",
                tint = TurqIcon,
              )
            }
          }

          if (state.walletTransactions.isEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "No transactions yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = TurqTextSecondary,
              modifier = Modifier.testTag("wallet_empty_history"),
            )
          }
        }
      }

      if (state.walletTransactions.isNotEmpty()) {
        items(state.walletTransactions, key = { it.id }) { tx ->
          WalletTransactionRowCard(tx = tx)
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  // Modal Dialogs
  when (activeModal) {
    WalletModalType.UPI -> {
      AlertDialog(
        onDismissRequest = { if (!modalLoading) activeModal = null },
        containerColor = TurqCardWhite,
        title = {
          Text(
            text = "Add ${selectedProvider.displayName} UPI",
            style = MaterialTheme.typography.titleLarge,
            color = TurqTextPrimary,
          )
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Enter your ${selectedProvider.displayName} UPI ID",
              style = MaterialTheme.typography.bodySmall,
              color = TurqTextSecondary,
            )
            OutlinedTextField(
              value = upiInput,
              onValueChange = {
                upiInput = it
                modalError = null
              },
              label = { Text("UPI ID") },
              placeholder = { Text("example@upi") },
              singleLine = true,
              isError = modalError != null,
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = TurqPrimary,
                  unfocusedBorderColor = TurqBorder,
                  focusedContainerColor = TurqBackgroundSecondary,
                  unfocusedContainerColor = TurqBackgroundSecondary,
                  focusedLabelColor = TurqIcon,
                  unfocusedLabelColor = TurqTextSecondary,
                  focusedTextColor = TurqTextPrimary,
                  unfocusedTextColor = TurqTextPrimary,
                ),
              modifier = Modifier.fillMaxWidth().testTag("wallet_upi_input"),
            )
            if (modalError != null) {
              Text(
                text = modalError!!,
                color = PnpError,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("wallet_modal_error"),
              )
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              val trimmed = upiInput.trim()
              if (!isValidUpiId(trimmed)) {
                modalError = "Enter a valid UPI ID (example: name@upi)."
                return@Button
              }
              modalLoading = true
              modalError = null
              onSaveUpi(selectedProvider, trimmed) { ok, msg ->
                modalLoading = false
                if (ok) {
                  activeModal = null
                  statusIsError = false
                  statusMessage = msg
                } else {
                  modalError = msg
                }
              }
            },
            enabled = !modalLoading,
            colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = Color.White),
            modifier = Modifier.heightIn(min = 48.dp).testTag("wallet_save_upi_button"),
          ) {
            Text(if (modalLoading) "Saving..." else "Save UPI")
          }
        },
        dismissButton = {
          OutlinedButton(
            onClick = { activeModal = null },
            enabled = !modalLoading,
            border = BorderStroke(1.dp, TurqPrimary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TurqIcon),
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Cancel")
          }
        },
      )
    }

    WalletModalType.DEPOSIT -> {
      AlertDialog(
        onDismissRequest = { if (!modalLoading) activeModal = null },
        containerColor = TurqCardWhite,
        title = {
          Text(
            text = "Add Money",
            style = MaterialTheme.typography.titleLarge,
            color = TurqTextPrimary,
          )
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Enter deposit amount (minimum ₹1). Verified deposits require a live payment gateway backend.",
              style = MaterialTheme.typography.bodySmall,
              color = TurqTextSecondary,
            )
            OutlinedTextField(
              value = amountInput,
              onValueChange = {
                amountInput = it
                modalError = null
              },
              label = { Text("Amount (₹)") },
              placeholder = { Text("Enter amount in ₹") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              isError = modalError != null,
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = TurqPrimary,
                  unfocusedBorderColor = TurqBorder,
                  focusedContainerColor = TurqBackgroundSecondary,
                  unfocusedContainerColor = TurqBackgroundSecondary,
                  focusedLabelColor = TurqIcon,
                  unfocusedLabelColor = TurqTextSecondary,
                  focusedTextColor = TurqTextPrimary,
                  unfocusedTextColor = TurqTextPrimary,
                ),
              modifier = Modifier.fillMaxWidth().testTag("wallet_deposit_amount_input"),
            )
            OutlinedButton(
              onClick = {
                activeModal = null
                onOpenUsdtDeposit()
              },
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TurqPrimary),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = TurqSoft,
                  contentColor = TurqIcon,
                ),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
              Text(
                "Deposit USDT (BEP20 / ERC20 / TON / TRC20) • $10–$1,000",
                style = MaterialTheme.typography.labelMedium,
              )
            }
            if (modalError != null) {
              Text(
                text = modalError!!,
                color = PnpError,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("wallet_modal_error"),
              )
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              val parsed = amountInput.trim().toDoubleOrNull()
              if (parsed == null || !parsed.isFinite() || parsed < 1.0) {
                modalError = "Enter a valid amount of at least ₹1."
                return@Button
              }
              modalLoading = true
              modalError = null
              onSubmitDeposit(parsed) { ok, msg ->
                modalLoading = false
                if (ok) {
                  activeModal = null
                  statusIsError = false
                  statusMessage = msg
                } else {
                  modalError = msg
                }
              }
            },
            enabled = !modalLoading,
            colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = Color.White),
            modifier = Modifier.heightIn(min = 48.dp).testTag("wallet_submit_deposit_button"),
          ) {
            Text(if (modalLoading) "Please wait..." else "Continue to Pay")
          }
        },
        dismissButton = {
          OutlinedButton(
            onClick = { activeModal = null },
            enabled = !modalLoading,
            border = BorderStroke(1.dp, TurqPrimary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TurqIcon),
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Cancel")
          }
        },
      )
    }

    WalletModalType.PAYOUT -> {
      var upiMenuExpanded by remember { mutableStateOf(false) }
      val selectedAccount = state.upiAccounts.firstOrNull { it.id == selectedUpiId }

      AlertDialog(
        onDismissRequest = { if (!modalLoading) activeModal = null },
        containerColor = TurqCardWhite,
        title = {
          Text(
            text = "Withdraw Money",
            style = MaterialTheme.typography.titleLarge,
            color = TurqTextPrimary,
          )
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Minimum withdrawal: more than ₹500 (e.g. ₹501 or higher). Choose a saved UPI ID.",
              style = MaterialTheme.typography.bodySmall,
              color = TurqTextSecondary,
            )
            OutlinedTextField(
              value = amountInput,
              onValueChange = {
                amountInput = it
                modalError = null
              },
              label = { Text("Amount (₹)") },
              placeholder = { Text("Enter amount in ₹") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              isError = modalError != null,
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = TurqPrimary,
                  unfocusedBorderColor = TurqBorder,
                  focusedContainerColor = TurqBackgroundSecondary,
                  unfocusedContainerColor = TurqBackgroundSecondary,
                  focusedLabelColor = TurqIcon,
                  unfocusedLabelColor = TurqTextSecondary,
                  focusedTextColor = TurqTextPrimary,
                  unfocusedTextColor = TurqTextPrimary,
                ),
              modifier = Modifier.fillMaxWidth().testTag("wallet_payout_amount_input"),
            )

            if (state.upiAccounts.isEmpty()) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = PayoutSoftBg,
                border = BorderStroke(1.dp, PayoutSoftBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "No saved UPI ID found.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TurqTextPrimary,
                    modifier = Modifier.weight(1f),
                  )
                  TextButton(onClick = { openModal(WalletModalType.UPI, UpiProvider.PHONEPE) }) {
                    Text("Add UPI", color = TurqIcon)
                  }
                }
              }
            } else {
              Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = TurqBackgroundSecondary,
                  border = BorderStroke(1.dp, TurqBorder),
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .clickable { upiMenuExpanded = true }
                      .testTag("wallet_payout_upi_selector"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text =
                        selectedAccount?.let { "${it.provider.displayName} - ${it.upiId}" }
                          ?: "Select saved UPI ID",
                      style = MaterialTheme.typography.bodyMedium,
                      color = if (selectedAccount != null) TurqTextPrimary else TurqTextSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    Icon(
                      imageVector = Icons.Default.ArrowDropDown,
                      contentDescription = "Choose saved UPI ID",
                      tint = TurqTextSecondary,
                    )
                  }
                }

                DropdownMenu(
                  expanded = upiMenuExpanded,
                  onDismissRequest = { upiMenuExpanded = false },
                  containerColor = TurqCardWhite,
                ) {
                  state.upiAccounts.forEach { item ->
                    DropdownMenuItem(
                      text = { Text("${item.provider.displayName} - ${item.upiId}", color = TurqTextPrimary) },
                      onClick = {
                        selectedUpiId = item.id
                        upiMenuExpanded = false
                        modalError = null
                      },
                    )
                  }
                }
              }
            }

            if (modalError != null) {
              Text(
                text = modalError!!,
                color = PnpError,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("wallet_modal_error"),
              )
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              val parsed = amountInput.trim().toDoubleOrNull()
              if (parsed == null || !parsed.isFinite() || parsed <= 0.0) {
                modalError = "Enter a valid payout amount."
                return@Button
              }
              if (!isValidWithdrawalAmount(parsed)) {
                modalError = MINIMUM_WITHDRAWAL_ERROR
                return@Button
              }
              val selectedTarget = state.upiAccounts.firstOrNull { it.id == selectedUpiId }
              if (selectedTarget == null) {
                modalError = "Please select a saved UPI ID first."
                return@Button
              }
              if (!selectedTarget.isEnabled) {
                modalError = "Selected UPI ID is disabled. Enable it before withdrawing."
                return@Button
              }
              if (selectedTarget.isExpired()) {
                modalError = "UPI verification has expired. Please re-verify before withdrawing."
                return@Button
              }
              if (!selectedTarget.isVerified) {
                modalError = "Selected UPI ID must be verified before withdrawing."
                return@Button
              }
              modalLoading = true
              modalError = null
              onSubmitPayout(parsed, selectedUpiId) { ok, msg ->
                modalLoading = false
                if (ok) {
                  activeModal = null
                  statusIsError = false
                  statusMessage = msg
                } else {
                  modalError = msg
                }
              }
            },
            enabled = !modalLoading,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = TurqPrimary,
                contentColor = Color.White,
              ),
            modifier = Modifier.heightIn(min = 48.dp).testTag("wallet_submit_payout_button"),
          ) {
            Text(if (modalLoading) "Please wait..." else "Submit Payout")
          }
        },
        dismissButton = {
          OutlinedButton(
            onClick = { activeModal = null },
            enabled = !modalLoading,
            border = BorderStroke(1.dp, TurqPrimary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TurqIcon),
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Cancel")
          }
        },
      )
    }

    null -> Unit
  }

  pendingDeleteUpi?.let { target ->
    PnpConfirmDialog(
      title = "Remove UPI ID?",
      message = "Delete ${target.upiId} (${target.provider.displayName}) from your saved UPI accounts?",
      confirmLabel = "Delete",
      isDestructive = true,
      useTurquoiseTheme = true,
      onConfirm = {
        val toDelete = target
        pendingDeleteUpi = null
        onDeleteUpi(toDelete.id) { ok, msg ->
          statusIsError = !ok
          statusMessage = msg
        }
      },
      onDismiss = { pendingDeleteUpi = null },
    )
  }
}

@Composable
private fun UpiProviderRow(
  provider: UpiProvider,
  savedAccounts: List<UpiAccount>,
  onAddClick: () -> Unit,
  onDeleteClick: (UpiAccount) -> Unit,
  onToggleEnabled: (UpiAccount, Boolean) -> Unit,
  onVerifyClick: (UpiAccount) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().testTag("wallet_provider_row_${provider.id}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    UpiProviderBadge(provider = provider)

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = provider.displayName,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = TurqTextPrimary,
      )

      savedAccounts.forEach { account ->
        val expired = account.isExpired()
        val verifiedAndActive = account.isActiveAndVerified()
        val statusLabel =
          when {
            !account.isEnabled -> "Disabled"
            expired -> "Expired"
            account.isVerified -> "Verified"
            else -> "Unverified"
          }
        val statusColor =
          when {
            verifiedAndActive -> TurqSuccess
            !account.isEnabled -> TurqTextSecondary
            expired -> PnpError
            else -> Color(0xFFB45309)
          }
        val statusBg =
          when {
            verifiedAndActive -> TurqSuccessBg
            !account.isEnabled -> TurqBackgroundSecondary
            expired -> PnpErrorBg
            else -> Color(0xFFFEF3C7)
          }

        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(TurqSoft)
              .border(1.dp, TurqBorder, RoundedCornerShape(8.dp))
              .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = account.upiId,
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
              color = TurqTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Surface(shape = RoundedCornerShape(50), color = statusBg) {
              Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = statusColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            IconButton(
              onClick = { onDeleteClick(account) },
              modifier = Modifier.size(32.dp).testTag("wallet_delete_upi_${account.id}"),
            ) {
              Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Delete ${account.upiId}",
                tint = PnpError,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = if (account.isEnabled) "Enabled" else "Disabled",
                style = MaterialTheme.typography.labelSmall,
                color = TurqTextSecondary,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Switch(
                checked = account.isEnabled,
                onCheckedChange = { checked -> onToggleEnabled(account, checked) },
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = TurqPrimary,
                  ),
                modifier = Modifier.testTag("wallet_toggle_upi_${account.id}"),
              )
            }
            if (!account.isVerified || expired) {
              OutlinedButton(
                onClick = { onVerifyClick(account) },
                border = BorderStroke(1.dp, TurqPrimary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TurqIcon),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 34.dp).testTag("wallet_verify_upi_${account.id}"),
              ) {
                Text(
                  text = if (expired) "Re-verify" else "Verify",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
              }
            }
          }

          if (account.verificationMessage.isNotBlank() && (!account.isVerified || expired)) {
            Text(
              text = account.verificationMessage,
              style = MaterialTheme.typography.labelSmall,
              color = if (expired) PnpError else TurqTextSecondary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Button(
      onClick = onAddClick,
      shape = RoundedCornerShape(50),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = TurqPrimary,
          contentColor = Color.White,
        ),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
      modifier = Modifier.heightIn(min = 48.dp).testTag("wallet_add_upi_${provider.id}"),
    ) {
      Icon(
        imageVector = Icons.Default.Add,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text("Add UPI", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
    }
  }
}

@Composable
private fun UpiProviderBadge(provider: UpiProvider) {
  val bgColor = Color(provider.accentHex)
  if (provider == UpiProvider.GOOGLE_PAY) {
    Surface(
      shape = CircleShape,
      color = Color.White,
      border = BorderStroke(1.dp, TurqBorder),
      modifier = Modifier.size(42.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(26.dp)) {
          val stroke = size.width * 0.2f
          drawArc(
            color = Color(0xFFEA4335),
            startAngle = -140f,
            sweepAngle = 100f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
          )
          drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 80f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
          )
          drawArc(
            color = Color(0xFF34A853),
            startAngle = 40f,
            sweepAngle = 100f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
          )
          drawArc(
            color = Color(0xFF4285F4),
            startAngle = -40f,
            sweepAngle = 80f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
          )
          drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.9f, size.height * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
          )
        }
      }
    }
  } else {
    Surface(
      shape = if (provider == UpiProvider.MOBIKWIK || provider == UpiProvider.NAVI) RoundedCornerShape(10.dp) else CircleShape,
      color = bgColor,
      modifier = Modifier.size(42.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = provider.mark,
          style =
            MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.ExtraBold,
              fontSize = 18.sp,
            ),
          color = if (provider == UpiProvider.NAVI) Color(0xFF22C55E) else Color.White,
        )
      }
    }
  }
}

@Composable
private fun PayInActionCard(
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  PnpCard(
    containerColor = TurqCardWhite,
    borderColor = TurqBorder,
    useTurquoiseTheme = true,
    modifier = modifier.testTag("wallet_payin_card"),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Surface(
        shape = CircleShape,
        color = TurqIcon,
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.ArrowDownward,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Text(
        text = "Pay In / Add Money",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = TurqTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "Add money to your wallet",
        style = MaterialTheme.typography.bodySmall,
        color = TurqTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = TurqPrimary,
            contentColor = Color.White,
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wallet_payin_button"),
      ) {
        Text("Add Money", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
      }
    }
  }
}

@Composable
private fun PayoutActionCard(
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  PnpCard(
    containerColor = TurqCardWhite,
    borderColor = TurqBorder,
    useTurquoiseTheme = true,
    modifier = modifier.testTag("wallet_payout_card"),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Surface(
        shape = CircleShape,
        color = PayoutAccentTurquoise,
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.ArrowUpward,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Text(
        text = "Payout / Withdraw",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = TurqTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "Transfer money to your UPI",
        style = MaterialTheme.typography.bodySmall,
        color = TurqTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = TurqPrimary,
            contentColor = Color.White,
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wallet_payout_button"),
      ) {
        Text("Withdraw Money", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
      }
    }
  }
}

@Composable
private fun WalletTransactionRowCard(tx: WalletTransactionRecord) {
  PnpCard(useTurquoiseTheme = true, modifier = Modifier.testTag("wallet_tx_${tx.id}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = tx.type.label,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TurqTextPrimary,
        )
        if (tx.note.isNotBlank()) {
          Text(
            text = tx.note,
            style = MaterialTheme.typography.bodySmall,
            color = TurqTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = tx.createdAt,
          style = MaterialTheme.typography.labelSmall,
          color = TurqTextSecondary,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = formatInr(tx.amount),
          style =
            MaterialTheme.typography.titleSmall.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
          color = if (tx.type == WalletTxType.DEPOSIT) TurqIcon else TurqTextPrimary,
        )
        StatusPill(status = tx.status, useTurquoiseTheme = true)
      }
    }
  }
}
