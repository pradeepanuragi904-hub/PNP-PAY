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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.model.IndianBankEntry
import com.example.model.OrderStatus
import com.example.model.PnpUiState
import com.example.model.resolveOrderPayoutDisplay
import com.example.model.searchIndianBanks
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpConfirmDialog
import com.example.ui.components.YourMoneyIsSafeAlertDialog
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatInr
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.t
import com.example.ui.theme.BlackCard
import com.example.ui.theme.BlackPremium
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightRedBackground
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary
import com.example.ui.theme.PrimaryTextDark
import com.example.ui.theme.RedBorder
import com.example.ui.theme.RedBright
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPremium
import com.example.ui.theme.SecondaryTextGray
import com.example.ui.theme.WhiteBackground
import com.example.ui.theme.WhiteText

private val OrderPageBg = WhiteBackground
private val OrderMintBg = LightRedBackground
private val OrderEmerald = RedPremium
private val OrderEmeraldLabel = RedDark
private val OrderDivider = LightPink
private val OrderNoticeOrange = Color(0xFFDB761E)
private val OrderRedNote = RedDark
private val OrderIfscBg = LightRedBackground
private val OrderIfscText = RedDark
private val OrderMintPillBg = LightPink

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
  var bankSearchQuery by rememberSaveable { mutableStateOf("") }
  var selectedIndianBank by remember { mutableStateOf<IndianBankEntry?>(null) }
  val matchingBanks =
    remember(bankSearchQuery, state.customBankNames) {
      if (bankSearchQuery.isBlank()) emptyList()
      else searchIndianBanks(bankSearchQuery, state.customBankNames)
    }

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
    // Premium Black -> Dark Red Order Header
    Surface(
      color = Color.Transparent,
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(
              androidx.compose.ui.graphics.Brush.horizontalGradient(
                listOf(BlackPremium, RedDark),
              )
            )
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
                contentDescription = t("Back", "वापस"),
                tint = WhiteText,
              )
            }
          } else {
            Spacer(modifier = Modifier.width(8.dp))
          }

          Text(
            text = t("Order", "ऑर्डर"),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = WhiteText,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )

          IconButton(
            onClick = { showMoneySafeAlert = true },
            modifier = Modifier.size(48.dp).testTag("order_money_safe_button"),
          ) {
            Icon(
              imageVector = Icons.Default.VerifiedUser,
              contentDescription = t("Your Money Is Safe", "आपका पैसा सुरक्षित है"),
              tint = RedBright,
            )
          }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(RedBright.copy(alpha = 0.7f)))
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

      // Indian Bank Search Card right above Mint Amount & Countdown Header Box
      item {
        OrderBankSearchCard(
          query = bankSearchQuery,
          onQueryChange = { bankSearchQuery = it },
          matchingBanks = matchingBanks,
          selectedBank = selectedIndianBank,
          onSelectBank = { bank ->
            selectedIndianBank = bank
            bankSearchQuery = ""
          },
          onClearSelection = { selectedIndianBank = null },
        )
      }

      if (order == null) {
        item {
          Box(modifier = Modifier.padding(16.dp)) {
            PnpCard {
              Text(
                t("No active orders available.", "कोई सक्रिय ऑर्डर उपलब्ध नहीं है।"),
                style = MaterialTheme.typography.titleMedium,
                color = PnpTextPrimary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                t(
                  "Select an order from Payment Section or Orders to view order details.",
                  "ऑर्डर विवरण देखने के लिए भुगतान अनुभाग या ऑर्डर से कोई ऑर्डर चुनें।",
                ),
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
                    withStyle(SpanStyle(color = PrimaryTextDark, fontWeight = FontWeight.ExtraBold)) {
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
                border = BorderStroke(1.dp, RedBorder.copy(alpha = 0.45f)),
              ) {
                Text(
                  text =
                    t("Expire: ", "समाप्ति: ") +
                      if (order.status == OrderStatus.AWAITING_PAYMENT) {
                        formatCountdown(order.expirySecondsRemaining)
                      } else {
                        "--:--"
                      },
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = PrimaryTextDark,
                  modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                )
              }

              Text(
                text =
                  t(
                    "Notice: If you have already paid, please wait patiently for the transaction review, please do not cancel the order.",
                    "सूचना: यदि आप पहले ही भुगतान कर चुके हैं, तो कृपया लेनदेन समीक्षा की प्रतीक्षा करें और ऑर्डर रद्द न करें।",
                  ),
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
                label = t("PayeeAccount:", "प्राप्तकर्ता खाता:"),
                value = order.payeeAccount,
                testTag = "copy_payee_account",
                onCopy = {
                  clipboard.setText(AnnotatedString(order.payeeAccount))
                  onShowMessage("Payee account copied")
                },
              )

              OrderKeyValueCopyRow(
                label = t("PayeeName:", "प्राप्तकर्ता नाम:"),
                value = order.payeeName,
                testTag = "copy_payee_name",
                onCopy = {
                  clipboard.setText(AnnotatedString(order.payeeName))
                  onShowMessage("Payee name copied")
                },
              )

              OrderKeyValueCopyRow(
                label = t("IFSC:", "IFSC कोड:"),
                value = order.ifscCode,
                testTag = "copy_ifsc",
                showBottomDivider = false,
                onCopy = {
                  clipboard.setText(AnnotatedString(order.ifscCode))
                  onShowMessage("IFSC code copied")
                },
              )
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = OrderIfscBg,
                modifier = Modifier.align(Alignment.End).padding(bottom = 10.dp),
              ) {
                Text(
                  text = t("Note : IF IFSC Mismatched , Do Not Pay", "नोट: यदि IFSC मेल न खाए तो भुगतान न करें"),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = OrderIfscText,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              HorizontalDivider(color = OrderDivider)

              OrderKeyValueCopyRow(
                label = t("Type:", "प्रकार:"),
                value = order.paymentType,
                testTag = "copy_payment_type",
                showBottomDivider = false,
                onCopy = {
                  clipboard.setText(AnnotatedString(order.paymentType))
                  onShowMessage("Payment Type copied")
                },
              )
              Text(
                text = t(
                  "If the payment fails, please do not attempt to pay again.",
                  "यदि भुगतान विफल हो जाता है, तो कृपया दोबारा भुगतान करने का प्रयास न करें।",
                ),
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
                  text = t("Payout Wallet:", "भुगतान वॉलेट:"),
                  style = MaterialTheme.typography.bodyMedium,
                  color = SecondaryTextGray,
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
                          .background(RedDark),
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
                    text = walletLabel.ifBlank { t("Not Configured", "सेट नहीं") },
                    style =
                      MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (walletLabel.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
                        fontStyle = if (walletLabel.isBlank()) FontStyle.Italic else FontStyle.Normal,
                      ),
                    color = if (walletLabel.isBlank()) SecondaryTextGray else PrimaryTextDark,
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
                        contentDescription = t("Edit UPI application name", "UPI ऐप नाम संपादित करें"),
                        tint = OrderEmerald,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  } else if (order.isScreenshotLocked()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = LightRedBackground,
                      modifier = Modifier.testTag("order_payout_wallet_locked_badge"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Default.Lock,
                          contentDescription = t("Payout wallet locked", "भुगतान वॉलेट लॉक"),
                          tint = SecondaryTextGray,
                          modifier = Modifier.size(12.dp),
                        )
                        Text(
                          text = t("Locked", "लॉक"),
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                          color = SecondaryTextGray,
                        )
                      }
                    }
                  }
                }
              }
              HorizontalDivider(color = OrderDivider)

              OrderKeyValueCopyRow(
                label = t("Order ID:", "ऑर्डर आईडी:"),
                value = order.orderCode,
                testTag = "copy_order_id",
                onCopy = {
                  clipboard.setText(AnnotatedString(order.orderCode))
                  onShowMessage("Order ID ${order.orderCode} copied")
                },
              )

              // Read-only Payout UPI: strictly mirrors withdrawal-enabled wallet's UPI ID from Firebase (never editable)
              OrderKeyValueCopyRow(
                label = t("Payout UPI:", "भुगतान UPI:"),
                value = payoutDisplay.payoutUpi,
                testTag = "copy_payout_upi",
                onCopy = {
                  if (payoutDisplay.payoutUpi.isNotBlank()) {
                    clipboard.setText(AnnotatedString(payoutDisplay.payoutUpi))
                    onShowMessage("Payee UPI ID copied")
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
                  text = t("Status:", "स्थिति:"),
                  style = MaterialTheme.typography.bodyMedium,
                  color = SecondaryTextGray,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text =
                      when (order.status) {
                        OrderStatus.AWAITING_PAYMENT ->
                          if (isClosedOrExpired) t("Expired", "समाप्त") else t("Pending", "लंबित")
                        OrderStatus.PENDING_REVIEW -> t("Under Review", "समीक्षाधीन")
                        OrderStatus.COMPLETED -> t("Completed", "पूर्ण")
                        OrderStatus.CANCELLED -> t("Cancelled", "रद्द")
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
                      text = t("Cancel", "रद्द करें"),
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = if (isClosedOrExpired) Color(0xFF9CA3AF) else OrderEmeraldLabel,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                  }
                }
              }
              HorizontalDivider(color = OrderDivider)

              OrderKeyValueCopyRow(
                label = t("NO:", "क्रम संख्या:"),
                value = order.orderCode,
                testTag = "copy_order_reference",
                showBottomDivider = false,
                onCopy = {
                  clipboard.setText(AnnotatedString(order.orderCode))
                  onShowMessage("Order ID ${order.orderCode} copied")
                },
              )

              Spacer(modifier = Modifier.height(6.dp))

              if (order.voucherUri != null) {
                AsyncImage(
                  model = order.voucherUri,
                  contentDescription = t("Uploaded voucher preview", "अपलोड वाउचर पूर्वावलोकन"),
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
                    text = t("Voucher attached for ${order.orderCode}", "${order.orderCode} के लिए वाउचर संलग्न"),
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
                    if (uploadEnabled) RedBorder else Color(0xFFD1D5DB),
                  ),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = BlackCard,
                    contentColor = WhiteText,
                    disabledContainerColor = LightRedBackground,
                    disabledContentColor = SecondaryTextGray,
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
                  text =
                    if (screenshotLocked) t("Screenshot Uploaded (Locked)", "स्क्रीनशॉट अपलोड (लॉक)")
                    else t("Upload Voucher", "वाउचर अपलोड करें"),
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
                    t(
                      "Payment screenshot locked for order ${order.orderCode}. Awaiting verification.",
                      "ऑर्डर ${order.orderCode} के लिए भुगतान स्क्रीनशॉट लॉक है। सत्यापन की प्रतीक्षा है।",
                    )
                  } else {
                    t(
                      "Please upload the correct Transaction Proof immediately after payment, otherwise the recharge may fail.",
                      "कृपया भुगतान के तुरंत बाद सही लेनदेन प्रमाण अपलोड करें, अन्यथा रिचार्ज विफल हो सकता है।",
                    )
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
                  text = t("go pay", "भुगतान करें"),
                  style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                )
              }
            }

            if (!isClosedOrExpired) {
              OutlinedButton(
                onClick = { showContinueDialog = true },
                shape = RoundedCornerShape(30.dp),
                border = BorderStroke(1.2.dp, RedBorder),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = BlackCard,
                    contentColor = WhiteText,
                  ),
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("order_continue_button"),
              ) {
                Text(
                  text = t("Submit Order for Verification", "सत्यापन के लिए ऑर्डर सबमिट करें"),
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
      title = { Text(t("Edit UPI App Name", "UPI ऐप नाम संपादित करें")) },
      text = {
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.testTag("order_edit_payout_wallet_dialog"),
        ) {
          Text(
            t(
              "Update your UPI application name for order ${order.orderCode}. This cannot be changed after uploading a screenshot.",
              "ऑर्डर ${order.orderCode} के लिए अपना UPI ऐप नाम अपडेट करें। स्क्रीनशॉट अपलोड करने के बाद इसे बदला नहीं जा सकता।",
            ),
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
            label = { Text(t("UPI Application Name", "UPI एप्लिकेशन का नाम")) },
            placeholder = { Text("PhonePe, Paytm Business, Google Pay") },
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
          Text(t("Save", "सहेजें"))
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showEditWalletDialog = false },
          border = BorderStroke(1.dp, RedBorder),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
        ) {
          Text(t("Cancel", "रद्द करें"))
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
      title = { Text(t("Upload Payment Screenshot", "भुगतान स्क्रीनशॉट अपलोड करें")) },
      text = {
        Text(
          t(
            "Select your payment screenshot for order ${order.orderCode}. Only one successful screenshot upload is permitted per Order ID.",
            "ऑर्डर ${order.orderCode} के लिए अपना भुगतान स्क्रीनशॉट चुनें। प्रति ऑर्डर केवल एक सफल स्क्रीनशॉट अपलोड की अनुमति है।",
          ),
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
          Text(t("Choose Photo", "फ़ोटो चुनें"))
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showReceiptChooser = false },
          border = BorderStroke(1.dp, RedBorder),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
        ) {
          Text(t("Cancel", "रद्द करें"))
        }
      },
    )
  }

  if (showCancelDialog && order != null) {
    PnpConfirmDialog(
      title = t("Cancel Order?", "ऑर्डर रद्द करें?"),
      message = t(
        "Cancel order ${order.orderCode} for ${formatInr(order.inrAmount)}?",
        "${formatInr(order.inrAmount)} का ऑर्डर ${order.orderCode} रद्द करें?",
      ),
      confirmLabel = t("Cancel Order", "ऑर्डर रद्द करें"),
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
      title = t("Continue to Verification", "सत्यापन के लिए आगे बढ़ें"),
      message =
        t(
          "Move order ${order.orderCode} (${formatInr(order.inrAmount)}) to Pending Verification. Actual payment verification requires an authorized payment provider.",
          "ऑर्डर ${order.orderCode} (${formatInr(order.inrAmount)}) को सत्यापन लंबित में ले जाएं। वास्तविक भुगतान सत्यापन के लिए अधिकृत प्रदाता आवश्यक है।",
        ),
      confirmLabel = t("Continue", "जारी रखें"),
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
private fun OrderBankSearchCard(
  query: String,
  onQueryChange: (String) -> Unit,
  matchingBanks: List<IndianBankEntry>,
  selectedBank: IndianBankEntry?,
  onSelectBank: (IndianBankEntry) -> Unit,
  onClearSelection: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color.White,
    shadowElevation = 3.dp,
    border = BorderStroke(1.dp, OrderDivider),
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp)
        .testTag("order_bank_search_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.AccountBalance,
          contentDescription = t("Bank Search", "बैंक खोज"),
          tint = OrderEmerald,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = t("Select Your Bank", "अपना बैंक चुनें"),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = PnpTextPrimary,
        )
      }

      OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
          Text(
            text = t("Search Your Bank", "अपना बैंक खोजें"),
            color = PnpTextSecondary,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = OrderEmerald,
          )
        },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(
              onClick = { onQueryChange("") },
              modifier = Modifier.size(48.dp).testTag("order_bank_search_clear"),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = t("Clear search", "खोज साफ़ करें"),
                tint = PnpTextSecondary,
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = OrderEmerald,
            unfocusedBorderColor = OrderDivider,
            focusedContainerColor = OrderMintBg.copy(alpha = 0.45f),
            unfocusedContainerColor = OrderMintBg.copy(alpha = 0.25f),
            focusedTextColor = PnpTextPrimary,
            unfocusedTextColor = PnpTextPrimary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("order_bank_search_input"),
      )

      if (selectedBank != null) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = OrderMintBg,
          border = BorderStroke(1.dp, OrderEmerald.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().testTag("order_selected_bank_chip"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = OrderEmerald,
                modifier = Modifier.size(18.dp),
              )
              Column {
                val primaryAlias =
                  selectedBank.aliases.firstOrNull()
                    ?: selectedBank.ifscPrefixes.firstOrNull()
                Text(
                  text = selectedBank.name,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = OrderEmeraldLabel,
                )
                Text(
                  text =
                    if (!primaryAlias.isNullOrBlank()) {
                      "$primaryAlias • ${selectedBank.category.localizedLabel()}"
                    } else {
                      selectedBank.category.localizedLabel()
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = PnpTextSecondary,
                )
              }
            }
            IconButton(
              onClick = onClearSelection,
              modifier = Modifier.size(48.dp).testTag("order_selected_bank_clear"),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = t("Clear selected bank", "चयनित बैंक हटाएं"),
                tint = PnpTextSecondary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      if (query.isNotBlank()) {
        if (matchingBanks.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = LightRedBackground,
            border = BorderStroke(1.dp, OrderDivider),
            modifier = Modifier.fillMaxWidth().testTag("order_bank_search_empty"),
          ) {
            Text(
              text = t("No Banks Found", "कोई बैंक नहीं मिला"),
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = PnpTextSecondary,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(14.dp),
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, OrderDivider),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .heightIn(max = 200.dp)
                  .verticalScroll(rememberScrollState())
                  .testTag("order_bank_search_results"),
            ) {
              matchingBanks.forEachIndexed { idx, bank ->
                val isSelected = selectedBank?.name == bank.name
                val bankShortCode =
                  bank.aliases.firstOrNull()
                    ?: bank.ifscPrefixes.firstOrNull()
                val bankTagKey = (bankShortCode ?: bank.name).replace(" ", "_")
                Row(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .background(if (isSelected) OrderMintBg else Color.White)
                      .clickable { onSelectBank(bank) }
                      .padding(horizontal = 12.dp, vertical = 10.dp)
                      .testTag("order_bank_option_$bankTagKey"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = bank.name,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = PnpTextPrimary,
                    )
                    Text(
                      text =
                        if (!bankShortCode.isNullOrBlank()) {
                          "$bankShortCode • ${bank.category.localizedLabel()}"
                        } else {
                          bank.category.localizedLabel()
                        },
                      style = MaterialTheme.typography.labelSmall,
                      color = PnpTextSecondary,
                    )
                  }
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = t("Selected", "चयनित"),
                      tint = OrderEmerald,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                if (idx < matchingBanks.lastIndex) {
                  HorizontalDivider(color = OrderDivider.copy(alpha = 0.6f))
                }
              }
            }
          }
        }
      }
    }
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
        color = SecondaryTextGray,
      )
      Spacer(modifier = Modifier.width(8.dp))
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
      ) {
        Text(
          text = if (value.isBlank()) t("Not Configured", "सेट नहीं") else value,
          style =
            MaterialTheme.typography.bodyMedium.copy(
              fontFamily = if (value.isBlank()) MaterialTheme.typography.bodyMedium.fontFamily else JetBrainsMono,
              fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.Medium,
              fontStyle = if (value.isBlank()) FontStyle.Italic else FontStyle.Normal,
            ),
          color = if (value.isBlank()) SecondaryTextGray else PrimaryTextDark,
          textAlign = TextAlign.End,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(
          onClick = onCopy,
          modifier = Modifier.size(48.dp).testTag(testTag),
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "${t("Copy", "कॉपी करें")} $label",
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
