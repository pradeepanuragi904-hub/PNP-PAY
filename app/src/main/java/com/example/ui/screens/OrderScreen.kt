package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.OrderStatus
import com.example.model.PAYMENT_SECTION_GROUPS
import com.example.model.PnpUiState
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpConfirmDialog
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatInr
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackgroundSecondary
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary

private val OrderPageBg = Color(0xFFFFFFFF)
private val OrderMintBg = Color(0xFFEFF6FF)
private val OrderEmerald = Color(0xFF1565D8)
private val OrderEmeraldLabel = Color(0xFF0D47A1)
private val OrderDivider = Color(0xFFBFDBFE)
private val OrderNoticeOrange = Color(0xFFDB761E)
private val OrderRedNote = Color(0xFFC0392B)
private val OrderIfscBg = Color(0xFFFFF8DC)
private val OrderIfscText = Color(0xFFB37A00)
private val OrderMintPillBg = Color(0xFFDBEAFE)

private val SUPPORTED_PAYOUT_WALLETS =
  listOf("Mobikwik", "PhonePe", "Freecharge", "Paytm", "MoneyView")

@Composable
fun OrderScreen(
  state: PnpUiState,
  onSelectOrder: (Int) -> Unit,
  onCreateOrder: (Double) -> Unit,
  onAttachReceipt: (String, String?, Boolean) -> Unit,
  onCancelOrder: (String) -> Unit,
  onContinueOrder: (String) -> Unit,
  onUpdateOrderPaymentDetails: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
  onShowMessage: (String) -> Unit,
  onBack: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val order = state.activeOrder

  var showCreateOrderDialog by remember { mutableStateOf(false) }
  var showCancelDialog by remember { mutableStateOf(false) }
  var showContinueDialog by remember { mutableStateOf(false) }
  var showReceiptChooser by remember { mutableStateOf(false) }
  var showWalletPicker by remember { mutableStateOf(false) }
  var showPaymentSettingsDialog by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
      if (uri != null && order != null) {
        val expiredOrClosed =
          order.status == OrderStatus.CANCELLED ||
            order.status == OrderStatus.COMPLETED ||
            (order.status == OrderStatus.AWAITING_PAYMENT && order.expirySecondsRemaining <= 0)
        if (expiredOrClosed) {
          onShowMessage("Order ${order.orderCode} has expired or closed. Upload disabled.")
        } else {
          onAttachReceipt(order.orderCode, uri.toString(), true)
          onShowMessage("Voucher uploaded. Waiting for payment verification.")
        }
      }
    }

  Column(modifier = Modifier.fillMaxSize().background(OrderPageBg)) {
    // Clean Mint-White Order Header matching screenshot
    Surface(
      color = Color.White,
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (onBack != null) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).testTag("back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = OrderEmerald,
            )
          }
        } else {
          Spacer(modifier = Modifier.width(8.dp))
        }

        Text(
          text = "Order",
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
          color = OrderEmerald,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f),
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (order != null) {
            IconButton(
              onClick = { showPaymentSettingsDialog = true },
              modifier = Modifier.size(40.dp).testTag("order_edit_details_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Configure Payment Details",
                tint = OrderEmerald,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          OutlinedButton(
            onClick = { showCreateOrderDialog = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, OrderEmerald),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = OrderEmerald,
              ),
            modifier = Modifier.height(36.dp).testTag("order_create_new_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("New Order", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (state.orders.size > 1) {
        item {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            itemsIndexed(state.orders) { index, item ->
              val selected = index == state.activeOrderIndex
              FilterChip(
                selected = selected,
                onClick = { onSelectOrder(index) },
                label = { Text(item.orderCode, fontFamily = JetBrainsMono) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = Color.White,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = OrderEmerald,
                    selectedLabelColor = Color.White,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = OrderDivider,
                    selectedBorderColor = OrderEmerald,
                  ),
              )
            }
          }
        }
      }

      if (order == null) {
        item {
          Box(modifier = Modifier.padding(16.dp)) {
            PnpCard {
              Text(
                "No active orders available.",
                style = MaterialTheme.typography.titleMedium,
                color = PnpTextPrimary,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Button(
                onClick = { showCreateOrderDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = OrderEmerald, contentColor = Color.White),
              ) {
                Text("Create Order")
              }
            }
          }
        }
      } else {
        // Mint Amount & Countdown Header Box (matching right panel of screenshot)
        item {
          Surface(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = OrderMintBg,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text =
                  buildAnnotatedString {
                    withStyle(SpanStyle(color = OrderEmeraldLabel, fontWeight = FontWeight.ExtraBold)) {
                      append("INR ")
                    }
                    withStyle(SpanStyle(color = Color(0xFF111827), fontWeight = FontWeight.ExtraBold)) {
                      append(String.format("%,.2f", order.inrAmount))
                    }
                  },
                style = MaterialTheme.typography.headlineLarge.copy(
                  fontFamily = JetBrainsMono,
                  fontSize = 32.sp,
                ),
                textAlign = TextAlign.Center,
              )

              Surface(
                shape = RoundedCornerShape(25.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFDDDDDD)),
              ) {
                Text(
                  text =
                    "Expire: " +
                      if (order.status == OrderStatus.AWAITING_PAYMENT) {
                        formatCountdown(order.expirySecondsRemaining)
                      } else {
                        "--:--"
                      },
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = Color(0xFF333333),
                  modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                )
              }

              Text(
                text =
                  "Notice: If you have already paid, please wait patiently for the transaction review, please do not cancel the order.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = OrderNoticeOrange,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        // Main Order Details Card with Copy Icons, IFSC Note, Wallet Selector & Upload Voucher
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
          ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
              OrderKeyValueCopyRow(
                label = "PayeeAccount:",
                value = order.payeeAccount,
                testTag = "copy_payee_account",
                onCopy = {
                  clipboard.setText(AnnotatedString(order.payeeAccount))
                  onShowMessage("PayeeAccount copied")
                },
              )

              OrderKeyValueCopyRow(
                label = "PayeeName:",
                value = order.payeeName,
                testTag = "copy_payee_name",
                onCopy = {
                  clipboard.setText(AnnotatedString(order.payeeName))
                  onShowMessage("PayeeName copied")
                },
              )

              OrderKeyValueCopyRow(
                label = "IFSC:",
                value = order.ifscCode,
                testTag = "copy_ifsc",
                showBottomDivider = false,
                onCopy = {
                  clipboard.setText(AnnotatedString(order.ifscCode))
                  onShowMessage("IFSC copied")
                },
              )
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = OrderIfscBg,
                modifier = Modifier.align(Alignment.End).padding(bottom = 10.dp),
              ) {
                Text(
                  text = "Note : IF IFSC Mismatched , Do Not Pay",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = OrderIfscText,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              HorizontalDivider(color = OrderDivider)

              OrderKeyValueCopyRow(
                label = "Type:",
                value = order.paymentType,
                testTag = "copy_payment_type",
                showBottomDivider = false,
                onCopy = {
                  clipboard.setText(AnnotatedString(order.paymentType))
                  onShowMessage("Payment Type copied")
                },
              )
              Text(
                text = "If the payment fails, please do not attempt to pay again.",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = OrderRedNote,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
              )
              HorizontalDivider(color = OrderDivider)

              // Payout Wallet row with wallet badge + Change button
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Payout Wallet:",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color(0xFF738091),
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier =
                      Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1D4ED8)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = order.payoutWallet.take(1).uppercase().ifBlank { "M" },
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = Color.White,
                    )
                  }
                  Text(
                    text = order.payoutWallet.ifBlank { "Mobikwik" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF202532),
                  )
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = OrderMintPillBg,
                    modifier =
                      Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showWalletPicker = true }
                        .testTag("copy_payout_wallet"),
                  ) {
                    Text(
                      text = "Change",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = OrderEmerald,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                  }
                }
              }
              HorizontalDivider(color = OrderDivider)

              OrderKeyValueCopyRow(
                label = "Payout Account:",
                value = order.payoutAccount,
                testTag = "copy_payout_account",
                onCopy = {
                  clipboard.setText(AnnotatedString(order.payoutAccount))
                  onShowMessage("Payout Account copied")
                },
              )

              OrderKeyValueCopyRow(
                label = "Payout UPI:",
                value = order.payoutUpi,
                testTag = "copy_payout_upi",
                onCopy = {
                  clipboard.setText(AnnotatedString(order.payoutUpi))
                  onShowMessage("Payout UPI copied")
                },
              )

              // Status row with inline Cancel pill button
              val isTerminal =
                order.status == OrderStatus.CANCELLED || order.status == OrderStatus.COMPLETED
              val isClosedOrExpired =
                isTerminal ||
                  (order.status == OrderStatus.AWAITING_PAYMENT && order.expirySecondsRemaining <= 0)
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Status:",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color(0xFF738091),
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text =
                      when (order.status) {
                        OrderStatus.AWAITING_PAYMENT -> if (isClosedOrExpired) "Expired" else "Pending"
                        OrderStatus.PENDING_REVIEW -> "Under Review"
                        OrderStatus.COMPLETED -> "Completed"
                        OrderStatus.CANCELLED -> "Cancelled"
                      },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color =
                      when (order.status) {
                        OrderStatus.CANCELLED -> OrderRedNote
                        OrderStatus.COMPLETED -> Color(0xFF16A34A)
                        OrderStatus.AWAITING_PAYMENT -> if (isClosedOrExpired) OrderRedNote else Color(0xFFEA580C)
                        OrderStatus.PENDING_REVIEW -> Color(0xFFEA580C)
                      },
                  )
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isClosedOrExpired) Color(0xFFEEEEEE) else OrderMintPillBg,
                    modifier =
                      Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = !isClosedOrExpired) { showCancelDialog = true }
                        .testTag("order_cancel_button"),
                  ) {
                    Text(
                      text = "Cancel",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = if (isClosedOrExpired) Color(0xFF9CA3AF) else OrderEmerald,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                  }
                }
              }
              HorizontalDivider(color = OrderDivider)

              OrderKeyValueCopyRow(
                label = "NO:",
                value = order.orderCode,
                testTag = "copy_order_reference",
                showBottomDivider = false,
                onCopy = {
                  clipboard.setText(AnnotatedString(order.orderCode))
                  onShowMessage("Order NO copied")
                },
              )

              Spacer(modifier = Modifier.height(6.dp))

              if (order.voucherUri != null) {
                AsyncImage(
                  model = order.voucherUri,
                  contentDescription = "Uploaded voucher preview",
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .height(140.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .border(1.dp, OrderEmerald, RoundedCornerShape(12.dp)),
                )
                Spacer(modifier = Modifier.height(8.dp))
              } else if (order.hasSampleVoucher) {
                Row(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(OrderMintBg)
                      .padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = OrderEmerald,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Voucher attached for ${order.orderCode}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OrderEmerald,
                  )
                }
                Spacer(modifier = Modifier.height(8.dp))
              }

              // Upload Voucher > Outlined Pill
              OutlinedButton(
                onClick = { showReceiptChooser = true },
                enabled = !isClosedOrExpired,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.5.dp, if (isClosedOrExpired) Color(0xFFD1D5DB) else Color(0xFF1565D8)),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = OrderEmerald,
                  ),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("order_upload_voucher_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Upload,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Upload Voucher",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
              }

              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text =
                  "Please upload the correct Transaction Proof immediately after payment, otherwise the recharge may fail.",
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 17.sp),
                color = OrderRedNote,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
              )
            }
          }
        }

        // Bottom CTA: "go pay" (UPI Intent) + Continue to Verification
        item {
          val isPending = order.status == OrderStatus.AWAITING_PAYMENT && order.expirySecondsRemaining > 0
          val isClosedOrExpired =
            order.status == OrderStatus.CANCELLED ||
              order.status == OrderStatus.COMPLETED ||
              (order.status == OrderStatus.AWAITING_PAYMENT && order.expirySecondsRemaining <= 0)

          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (isPending) {
              Button(
                onClick = {
                  val upi = order.payoutUpi.trim()
                  if (upi.isEmpty()) {
                    onShowMessage("UPI ID has not been configured yet. Tap Edit to configure.")
                  } else {
                    val upiUri =
                      "upi://pay?pa=${Uri.encode(upi)}" +
                        "&pn=${Uri.encode(order.payeeName.ifBlank { "PNP Escrow Merchant" })}" +
                        "&am=${String.format(java.util.Locale.US, "%.2f", order.inrAmount)}" +
                        "&cu=INR"
                    runCatching {
                      val intent =
                        Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)).apply {
                          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                      context.startActivity(intent)
                    }.onFailure {
                      onShowMessage("No UPI app detected. Use Payout UPI ($upi) to transfer and upload voucher.")
                    }
                  }
                },
                shape = RoundedCornerShape(40.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = OrderEmerald,
                    contentColor = Color.White,
                  ),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("order_go_pay_button"),
              ) {
                Text(
                  text = "go pay",
                  style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                )
              }
            }

            if (!isClosedOrExpired) {
              OutlinedButton(
                onClick = { showContinueDialog = true },
                shape = RoundedCornerShape(30.dp),
                border = BorderStroke(1.dp, OrderEmerald),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = OrderEmerald,
                  ),
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("order_continue_button"),
              ) {
                Text(
                  text = "Submit Order for Verification",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
              }
            }
          }
        }
      }
    }
  }

  // Payout Wallet Picker Dialog
  if (showWalletPicker && order != null) {
    AlertDialog(
      onDismissRequest = { showWalletPicker = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      title = { Text("Select Payout Wallet") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SUPPORTED_PAYOUT_WALLETS.forEach { walletName ->
            val selected = order.payoutWallet.equals(walletName, ignoreCase = true)
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (selected) OrderMintBg else PnpBackgroundSecondary,
              border = BorderStroke(1.dp, if (selected) OrderEmerald else OrderDivider),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    showWalletPicker = false
                    onUpdateOrderPaymentDetails(
                      order.payeeAccount,
                      order.payeeName,
                      order.ifscCode,
                      walletName,
                      order.payoutAccount,
                      order.payoutUpi,
                    )
                    onShowMessage("Payout wallet updated to $walletName")
                  },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = walletName,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = PnpTextPrimary,
                )
                if (selected) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = OrderEmerald,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = {
        OutlinedButton(
          onClick = { showWalletPicker = false },
          border = BorderStroke(1.dp, OrderEmerald),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = OrderEmerald),
        ) {
          Text("Close")
        }
      },
    )
  }

  // Payment Details Settings Dialog (PayeeAccount, PayeeName, IFSC, Payout Wallet, Account, UPI)
  if (showPaymentSettingsDialog && order != null) {
    var payeeAccount by remember(order.orderCode) { mutableStateOf(order.payeeAccount) }
    var payeeName by remember(order.orderCode) { mutableStateOf(order.payeeName) }
    var ifsc by remember(order.orderCode) { mutableStateOf(order.ifscCode) }
    var wallet by remember(order.orderCode) { mutableStateOf(order.payoutWallet) }
    var payoutAccount by remember(order.orderCode) { mutableStateOf(order.payoutAccount) }
    var payoutUpi by remember(order.orderCode) { mutableStateOf(order.payoutUpi) }

    AlertDialog(
      onDismissRequest = { showPaymentSettingsDialog = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      title = { Text("Payment & Payout Details") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = payeeAccount,
            onValueChange = { payeeAccount = it },
            label = { Text("Payee Account") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = payeeName,
            onValueChange = { payeeName = it },
            label = { Text("Payee Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = ifsc,
            onValueChange = { ifsc = it },
            label = { Text("IFSC") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = wallet,
            onValueChange = { wallet = it },
            label = { Text("Payout Wallet") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = payoutAccount,
            onValueChange = { payoutAccount = it },
            label = { Text("Payout Account") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = payoutUpi,
            onValueChange = { payoutUpi = it },
            label = { Text("Payout UPI ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showPaymentSettingsDialog = false
            onUpdateOrderPaymentDetails(
              payeeAccount,
              payeeName,
              ifsc,
              wallet,
              payoutAccount,
              payoutUpi,
            )
            onShowMessage("Payment details saved")
          },
          colors = ButtonDefaults.buttonColors(containerColor = OrderEmerald, contentColor = Color.White),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showPaymentSettingsDialog = false },
          border = BorderStroke(1.dp, OrderEmerald),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = OrderEmerald),
        ) {
          Text("Cancel")
        }
      },
    )
  }

  if (showReceiptChooser && order != null) {
    AlertDialog(
      onDismissRequest = { showReceiptChooser = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text("Upload Voucher") },
      text = {
        Text(
          "Pick an image from your device using Android Photo Picker, or attach a reference voucher.",
          style = MaterialTheme.typography.bodySmall,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showReceiptChooser = false
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = OrderEmerald, contentColor = Color.White),
        ) {
          Text("Choose Photo")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = {
            showReceiptChooser = false
            onAttachReceipt(order.orderCode, null, true)
            onShowMessage("Voucher attached. Waiting for payment verification.")
          },
          border = BorderStroke(1.dp, OrderEmerald),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = OrderEmerald),
        ) {
          Text("Attach Reference")
        }
      },
    )
  }

  if (showCancelDialog && order != null) {
    PnpConfirmDialog(
      title = "Cancel Order?",
      message = "Cancel order ${order.orderCode} for ${formatInr(order.inrAmount)}?",
      confirmLabel = "Cancel Order",
      isDestructive = true,
      onConfirm = {
        showCancelDialog = false
        onCancelOrder(order.orderCode)
      },
      onDismiss = { showCancelDialog = false },
    )
  }

  if (showContinueDialog && order != null) {
    PnpConfirmDialog(
      title = "Continue to Verification",
      message =
        "Move order ${order.orderCode} (${formatInr(order.inrAmount)}) to Pending Verification. Actual payment verification requires an authorized payment provider.",
      confirmLabel = "Continue",
      onConfirm = {
        showContinueDialog = false
        onContinueOrder(order.orderCode)
      },
      onDismiss = { showContinueDialog = false },
    )
  }

  if (showCreateOrderDialog) {
    var selectedGroupIndex by remember { mutableStateOf(0) }
    val currentGroup = PAYMENT_SECTION_GROUPS[selectedGroupIndex.coerceIn(0, PAYMENT_SECTION_GROUPS.lastIndex)]
    var selectedAmount by remember(selectedGroupIndex) { mutableStateOf(currentGroup.amounts.first()) }

    AlertDialog(
      onDismissRequest = { showCreateOrderDialog = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text("Create New Order") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Select an available INR deposit amount to start a 15-minute order.",
            style = MaterialTheme.typography.bodySmall,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(PAYMENT_SECTION_GROUPS) { idx, group ->
              val selected = idx == selectedGroupIndex
              FilterChip(
                selected = selected,
                onClick = { selectedGroupIndex = idx },
                label = { Text("₹${group.name}", style = MaterialTheme.typography.labelSmall) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = Color.White,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = OrderEmerald,
                    selectedLabelColor = Color.White,
                  ),
              )
            }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(currentGroup.amounts) { _, amt ->
              val selected = selectedAmount == amt
              FilterChip(
                selected = selected,
                onClick = { selectedAmount = amt },
                label = {
                  Text(
                    "₹${amt.toInt()}",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = PnpBackgroundSecondary,
                    labelColor = PnpTextPrimary,
                    selectedContainerColor = OrderEmerald,
                    selectedLabelColor = Color.White,
                  ),
              )
            }
          }
          Text(
            text = "Selected Amount: ${formatInr(selectedAmount)}",
            style = MaterialTheme.typography.labelLarge.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
            color = OrderEmerald,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showCreateOrderDialog = false
            onCreateOrder(selectedAmount)
          },
          colors = ButtonDefaults.buttonColors(containerColor = OrderEmerald, contentColor = Color.White),
        ) {
          Text("Create")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showCreateOrderDialog = false },
          border = BorderStroke(1.dp, PnpGreen),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpGreen),
        ) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun OrderKeyValueCopyRow(
  label: String,
  value: String,
  testTag: String,
  showBottomDivider: Boolean = true,
  onCopy: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFF738091),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
      ) {
        Text(
          text = if (value.isBlank()) "Not configured" else value,
          style =
            MaterialTheme.typography.bodyMedium.copy(
              fontFamily = if (value.isBlank()) MaterialTheme.typography.bodyMedium.fontFamily else JetBrainsMono,
              fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.Medium,
              fontStyle = if (value.isBlank()) FontStyle.Italic else FontStyle.Normal,
            ),
          color = if (value.isBlank()) Color(0xFFAAB3B8) else Color(0xFF202532),
          textAlign = TextAlign.End,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(
          onClick = onCopy,
          modifier = Modifier.size(36.dp).testTag(testTag),
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy $label",
            tint = OrderEmeraldLabel,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
    if (showBottomDivider) {
      HorizontalDivider(color = OrderDivider)
    }
  }
}
