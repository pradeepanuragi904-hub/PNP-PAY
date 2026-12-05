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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.OrderStatus
import com.example.model.PnpUiState
import com.example.model.resolveOrderPayoutDisplay
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpConfirmDialog
import com.example.ui.components.YourMoneyIsSafeAlertDialog
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatInr
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpCardWhite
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

private val PRESET_UPI_APP_NAMES =
  listOf(
    "PhonePe",
    "Paytm Business",
    "Google Pay Business",
    "Google Pay",
    "MobiKwik",
    "Freecharge",
    "PhonePe Business",
    "Navi",
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderScreen(
  state: PnpUiState,
  onSelectOrder: (Int) -> Unit,
  onCreateOrder: ((Double) -> Unit)? = null,
  onAttachReceipt: (String, String?, Boolean) -> Unit,
  onCancelOrder: (String) -> Unit,
  onContinueOrder: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: (() -> Unit)? = null,
  initialShowMoneySafeDialog: Boolean = false,
  onMoneySafeAlertShown: () -> Unit = {},
  onUpdatePayoutWallet: ((String, String, (Boolean, String) -> Unit) -> Unit)? = null,
  onUploadScreenshot: ((String, Uri, (Boolean, String) -> Unit) -> Unit)? = null,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val order = state.activeOrder
  @Suppress("UNUSED_VARIABLE")
  val unusedCreate = onCreateOrder

  var showCancelDialog by remember { mutableStateOf(false) }
  var showContinueDialog by remember { mutableStateOf(false) }
  var showReceiptChooser by remember { mutableStateOf(false) }
  var showEditWalletDialog by remember { mutableStateOf(false) }
  var draftWalletName by remember { mutableStateOf("") }
  var showMoneySafeAlert by remember { mutableStateOf(initialShowMoneySafeDialog) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
      if (uri != null && order != null) {
        val expiredOrClosed =
          order.status == OrderStatus.CANCELLED ||
            order.status == OrderStatus.COMPLETED ||
            (order.status == OrderStatus.AWAITING_PAYMENT && order.expirySecondsRemaining <= 0)
        when {
          order.isScreenshotLocked() -> {
            onShowMessage("Screenshot already uploaded for ${order.orderCode}.")
          }
          expiredOrClosed -> {
            onShowMessage("Order ${order.orderCode} has expired or closed. Upload disabled.")
          }
          onUploadScreenshot != null -> {
            onUploadScreenshot(order.orderCode, uri) { _, msg ->
              onShowMessage(msg)
            }
          }
          else -> {
            onAttachReceipt(order.orderCode, uri.toString(), true)
            onShowMessage("Voucher uploaded. Waiting for payment verification.")
          }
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

        IconButton(
          onClick = { showMoneySafeAlert = true },
          modifier = Modifier.size(48.dp).testTag("order_money_safe_button"),
        ) {
          Icon(
            imageVector = Icons.Default.VerifiedUser,
            contentDescription = "Your Money Is Safe",
            tint = OrderEmerald,
          )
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
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                "Select an order from Payment Section or Orders to view order details.",
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )
            }
          }
        }
      } else {
        val payoutDisplay = resolveOrderPayoutDisplay(state, order)

        // Mint Amount & Countdown Header Box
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

        // Main Order Details Card with Copy Icons, IFSC Note, Payout Details & Upload Voucher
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

              // Payout Wallet row: user can edit ONLY the UPI application name strictly before screenshot upload
              Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Payout Wallet:",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color(0xFF738091),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.End,
                ) {
                  val walletLabel = payoutDisplay.payoutWallet.trim()
                  if (walletLabel.isNotBlank()) {
                    Box(
                      modifier =
                        Modifier
                          .size(24.dp)
                          .clip(RoundedCornerShape(6.dp))
                          .background(Color(0xFF1D4ED8)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = walletLabel.take(1).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                      )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                  }
                  Text(
                    text = walletLabel.ifBlank { "Not Configured" },
                    style =
                      MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (walletLabel.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
                        fontStyle = if (walletLabel.isBlank()) FontStyle.Italic else FontStyle.Normal,
                      ),
                    color = if (walletLabel.isBlank()) Color(0xFFAAB3B8) else Color(0xFF202532),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  if (order.canEditPayoutWallet()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                      onClick = {
                        draftWalletName = walletLabel
                        showEditWalletDialog = true
                      },
                      modifier = Modifier.size(48.dp).testTag("order_edit_payout_wallet_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit UPI application name",
                        tint = OrderEmerald,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  } else if (order.isScreenshotLocked()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = Color(0xFFF1F5F9),
                      modifier = Modifier.testTag("order_payout_wallet_locked_badge"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Default.Lock,
                          contentDescription = "Payout wallet locked",
                          tint = Color(0xFF64748B),
                          modifier = Modifier.size(12.dp),
                        )
                        Text(
                          text = "Locked",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                          color = Color(0xFF64748B),
                        )
                      }
                    }
                  }
                }
              }
              HorizontalDivider(color = OrderDivider)

              OrderKeyValueCopyRow(
                label = "Payout Account:",
                value = payoutDisplay.payoutAccount,
                testTag = "copy_payout_account",
                onCopy = {
                  if (payoutDisplay.payoutAccount.isNotBlank()) {
                    clipboard.setText(AnnotatedString(payoutDisplay.payoutAccount))
                    onShowMessage("Payout Account copied")
                  } else {
                    onShowMessage("No withdrawal wallet enabled. Enable a wallet in My Wallet.")
                  }
                },
              )

              // Read-only Payout UPI: strictly mirrors withdrawal-enabled wallet's UPI ID from Firebase (never editable)
              OrderKeyValueCopyRow(
                label = "Payout UPI:",
                value = payoutDisplay.payoutUpi,
                testTag = "copy_payout_upi",
                onCopy = {
                  if (payoutDisplay.payoutUpi.isNotBlank()) {
                    clipboard.setText(AnnotatedString(payoutDisplay.payoutUpi))
                    onShowMessage("Payout UPI copied")
                  } else {
                    onShowMessage("No withdrawal wallet enabled. Enable a wallet in My Wallet.")
                  }
                },
              )

              // Status row with inline Cancel pill button
              val isTerminal =
                order.status == OrderStatus.CANCELLED || order.status == OrderStatus.COMPLETED
              val isClosedOrExpired =
                isTerminal ||
                  (order.status == OrderStatus.AWAITING_PAYMENT && order.expirySecondsRemaining <= 0)
              val screenshotLocked = order.isScreenshotLocked()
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

              // Upload Voucher > Outlined Pill (permanently locked per Order ID after one successful screenshot upload)
              val uploadEnabled = !isClosedOrExpired && !screenshotLocked
              OutlinedButton(
                onClick = { showReceiptChooser = true },
                enabled = uploadEnabled,
                shape = RoundedCornerShape(28.dp),
                border =
                  BorderStroke(
                    1.5.dp,
                    if (uploadEnabled) Color(0xFF1565D8) else Color(0xFFD1D5DB),
                  ),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = OrderEmerald,
                    disabledContainerColor = Color(0xFFF8FAFC),
                    disabledContentColor = Color(0xFF94A3B8),
                  ),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("order_upload_voucher_button"),
              ) {
                Icon(
                  imageVector = if (screenshotLocked) Icons.Default.CheckCircle else Icons.Default.Upload,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (screenshotLocked) "Screenshot Uploaded (Locked)" else "Upload Voucher",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                if (!screenshotLocked) {
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text =
                  if (screenshotLocked) {
                    "Payment screenshot locked for order ${order.orderCode}. Awaiting verification."
                  } else {
                    "Please upload the correct Transaction Proof immediately after payment, otherwise the recharge may fail."
                  },
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 17.sp),
                color = if (screenshotLocked) OrderEmeraldLabel else OrderRedNote,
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
                  val upi = payoutDisplay.payoutUpi.trim()
                  if (upi.isEmpty()) {
                    onShowMessage("No withdrawal-enabled UPI configured. Enable one in My Wallet.")
                  } else {
                    val upiUri =
                      "upi://pay?pa=${Uri.encode(upi)}" +
                        "&pn=${Uri.encode(order.payeeName.ifBlank { "PNP Merchant" })}" +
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

  if (showEditWalletDialog && order != null) {
    AlertDialog(
      onDismissRequest = { showEditWalletDialog = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text("Edit UPI App Name") },
      text = {
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.testTag("order_edit_payout_wallet_dialog"),
        ) {
          Text(
            "Update your UPI application name for order ${order.orderCode}. This cannot be changed after uploading a screenshot.",
            style = MaterialTheme.typography.bodySmall,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PRESET_UPI_APP_NAMES.forEach { preset ->
              val selected = draftWalletName.trim().equals(preset, ignoreCase = true)
              FilterChip(
                selected = selected,
                onClick = { draftWalletName = preset },
                label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = Color.White,
                    labelColor = PnpTextPrimary,
                    selectedContainerColor = OrderEmerald,
                    selectedLabelColor = Color.White,
                  ),
              )
            }
          }
          OutlinedTextField(
            value = draftWalletName,
            onValueChange = { draftWalletName = it.take(128) },
            singleLine = true,
            label = { Text("UPI Application Name") },
            placeholder = { Text("e.g., PhonePe, Paytm Business, Google Pay Business") },
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = OrderEmerald,
                focusedLabelColor = OrderEmerald,
              ),
            modifier = Modifier.fillMaxWidth().testTag("order_payout_wallet_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val cleaned = draftWalletName.trim()
            if (cleaned.isEmpty()) {
              onShowMessage("Please enter a UPI application name.")
            } else {
              showEditWalletDialog = false
              onUpdatePayoutWallet?.invoke(order.orderCode, cleaned) { _, msg ->
                onShowMessage(msg)
              }
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = OrderEmerald, contentColor = Color.White),
          modifier = Modifier.testTag("order_save_payout_wallet_button"),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showEditWalletDialog = false },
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
      title = { Text("Upload Payment Screenshot") },
      text = {
        Text(
          "Select your payment screenshot for order ${order.orderCode}. Only one successful screenshot upload is permitted per Order ID.",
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
          modifier = Modifier.testTag("order_choose_photo_button"),
        ) {
          Text("Choose Photo")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showReceiptChooser = false },
          border = BorderStroke(1.dp, OrderEmerald),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = OrderEmerald),
        ) {
          Text("Cancel")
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

  if (showMoneySafeAlert) {
    YourMoneyIsSafeAlertDialog(
      onDismiss = {
        showMoneySafeAlert = false
        onMoneySafeAlertShown()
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
          text = if (value.isBlank()) "Not Configured" else value,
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
