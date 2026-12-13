package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tag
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppLanguage
import com.example.model.MAXIMUM_USDT_DEPOSIT
import com.example.model.MAXIMUM_USDT_DEPOSIT_ERROR
import com.example.model.MINIMUM_USDT_DEPOSIT
import com.example.model.MINIMUM_USDT_DEPOSIT_ERROR
import com.example.model.PnpUiState
import com.example.model.TxStatus
import com.example.model.USDT_TO_INR_RATE
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.model.convertUsdtToInr
import com.example.ui.components.QrCodeCard
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatInr
import com.example.ui.components.formatUsdt
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizeRuntimeMessage
import com.example.ui.i18n.t
import com.example.ui.theme.BlackCard
import com.example.ui.theme.BlackPremium
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightRedBackground
import com.example.ui.theme.PrimaryTextDark
import com.example.ui.theme.RedBorder
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedGradEnd
import com.example.ui.theme.RedGradStart
import com.example.ui.theme.RedPremium
import com.example.ui.theme.SecondaryTextGray
import com.example.ui.theme.WhiteBackground
import com.example.ui.theme.WhiteText
import kotlinx.coroutines.delay

// Red + Black + White Premium Palette for Deposit USDT
private val CyberBgTop = WhiteBackground
private val CyberBgMid = Color(0xFFFFF8F9)
private val CyberBgBottom = LightRedBackground
private val CyberCardBg = WhiteBackground
private val CyberCardInset = LightRedBackground
private val CyberCardSelected = LightPink
private val CyberBorder = LightPink
private val CyberBorderActive = RedBorder
private val CyberCyan = RedPremium
private val CyberBlueStart = RedGradStart
private val CyberBlueEnd = RedGradEnd
private val CyberGreen = Color(0xFF16A34A)
private val CyberGold = RedDark
private val CyberRed = Color(0xFFDC2626)
private val CyberTextPrimary = PrimaryTextDark
private val CyberTextSecondary = SecondaryTextGray
private val CyberDarkNavyInk = BlackCard

@Composable
fun UsdtDepositScreen(
  state: PnpUiState,
  onSelectNetwork: (UsdtNetwork) -> Unit,
  onCreateOrder: (UsdtNetwork, Double, (Boolean, String, UsdtDepositRecord?) -> Unit) -> Unit = { _, _, cb ->
    cb(false, "Order creation unavailable", null)
  },
  onSubmitDepositWithProof: (String?, UsdtNetwork, Double, String, String?, (Boolean, String) -> Unit) -> Unit =
    { _, _, _, _, _, cb -> cb(false, "Submission unavailable") },
  onSubmitDeposit: (UsdtNetwork, Double, String, (Boolean, String) -> Unit) -> Unit,
  onRecheckStatus: (String, (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
  onOpenNotifications: () -> Unit = {},
  onOpenUsdtHistory: () -> Unit,
  onLanguagePreferenceChange: (AppLanguage) -> Unit = {},
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  val activeLanguage = LocalAppLanguage.current
  val isHindi = activeLanguage == AppLanguage.HINDI
  val selectedNetwork = state.selectedUsdtNetwork
  var amountInput by remember { mutableStateOf("100") }
  var txHashInput by remember { mutableStateOf("") }
  var screenshotUri by remember { mutableStateOf<String?>(null) }
  var screenshotLabel by remember { mutableStateOf<String?>(null) }
  var activeOrderId by remember { mutableStateOf<String?>(state.selectedUsdtDepositId) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var submissionFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
  var copiedAddress by remember(selectedNetwork) { mutableStateOf<String?>(null) }
  var selectedStatusTab by remember { mutableStateOf(TxStatus.PENDING) }
  var showLangMenu by remember { mutableStateOf(false) }
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(state.selectedUsdtDepositId) {
    val selectedId = state.selectedUsdtDepositId
    activeOrderId = selectedId
    if (selectedId != null) {
      val opened = state.usdtDeposits.firstOrNull { it.id == selectedId }
      if (opened != null) {
        val amt = opened.verifiedAmountUsdt ?: opened.requestedAmountUsdt
        amountInput =
          if (amt % 1.0 == 0.0) amt.toInt().toString()
          else String.format(java.util.Locale.US, "%.2f", amt)
        txHashInput = opened.txHash.orEmpty()
        screenshotUri = opened.screenshotUri
        screenshotLabel =
          opened.screenshotUri?.substringAfterLast('/')?.ifBlank { "payment_screenshot.jpg" }
        selectedStatusTab = opened.status
        validationError = null
        submissionFeedback = null
        if (state.selectedUsdtNetwork != opened.network) {
          onSelectNetwork(opened.network)
        }
      }
    }
  }

  val pendingDeposits = remember(state.usdtDeposits) {
    state.usdtDeposits.filter { it.status == TxStatus.PENDING }
  }
  val successfulDeposits = remember(state.usdtDeposits) {
    state.usdtDeposits.filter { it.status == TxStatus.SUCCESS }
  }
  val failedDeposits = remember(state.usdtDeposits) {
    state.usdtDeposits.filter { it.status == TxStatus.FAILED }
  }

  val boundOrder =
    remember(state.usdtDeposits, activeOrderId) {
      activeOrderId?.let { id -> state.usdtDeposits.firstOrNull { it.id == id } }
    }

  val activeOrder =
    remember(state.usdtDeposits, boundOrder) {
      boundOrder ?: state.usdtDeposits.firstOrNull()
    }

  val isBoundOrderLocked = boundOrder != null
  val isBoundOrderExpired =
    boundOrder != null &&
      (boundOrder.status == TxStatus.FAILED ||
        (boundOrder.isAwaitingPayment &&
          boundOrder.paymentExpiresAtEpochMs != null &&
          nowMillis >= boundOrder.paymentExpiresAtEpochMs))
  val canUploadScreenshot =
    boundOrder == null ||
      (boundOrder.status == TxStatus.PENDING &&
        boundOrder.isAwaitingPayment &&
        !isBoundOrderExpired)
  val displayedNetwork = boundOrder?.network ?: selectedNetwork
  val displayedAddress =
    boundOrder?.recipientAddress?.ifBlank { displayedNetwork.walletAddress }
      ?: displayedNetwork.walletAddress

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
      if (uri != null) {
        if (!canUploadScreenshot) {
          val msg = "Payment window expired or order closed. Screenshot upload is disabled."
          validationError = msg
          onShowMessage(msg)
        } else {
          screenshotUri = uri.toString()
          screenshotLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "payment_screenshot.jpg"
          validationError = null
          onShowMessage("Payment screenshot attached")
        }
      }
    }

  LaunchedEffect(copiedAddress) {
    if (copiedAddress != null) {
      delay(2500L)
      copiedAddress = null
    }
  }

  LaunchedEffect(Unit) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      delay(1000L)
    }
  }

  val filteredTabDeposits =
    when (selectedStatusTab) {
      TxStatus.PENDING -> pendingDeposits
      TxStatus.SUCCESS -> successfulDeposits
      TxStatus.FAILED -> failedDeposits
    }

  val parsedAmount = amountInput.toDoubleOrNull()
  val estimatedInr = if (parsedAmount != null && parsedAmount > 0.0) convertUsdtToInr(parsedAmount) else 0.0

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(CyberBgTop, CyberBgMid, CyberBgBottom)))
        .drawBehind {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0x28FF3333), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.06f),
                radius = size.width * 0.85f,
              ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.5f, size.height * 0.06f),
          )
        }
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top App Header matching mockup
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).testTag("back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = t("Back", "वापस"),
              tint = CyberTextPrimary,
            )
          }

          Image(
            painter = painterResource(id = R.drawable.img_pnp_icon),
            contentDescription = "PNP Pay Logo",
            contentScale = ContentScale.Crop,
            modifier =
              Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
          )
          Spacer(modifier = Modifier.width(8.dp))

          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "PNP ",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = CyberTextPrimary,
              )
              Text(
                text = "PAY",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = CyberCyan,
              )
            }
            Text(
              text = if (isHindi) "तेज़ • सुरक्षित • विश्वसनीय" else "Fast • Secure • Reliable",
              style = MaterialTheme.typography.labelSmall,
              color = CyberTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          IconButton(
            onClick = onOpenNotifications,
            modifier = Modifier.size(48.dp).testTag("usdt_notifications_button"),
          ) {
            BadgedBox(
              badge = {
                if (state.unreadMessageCount > 0) {
                  Badge(containerColor = CyberRed) {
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
                contentDescription = t("Notifications", "सूचनाएं"),
                tint = CyberTextPrimary,
              )
            }
          }

          Box {
            Surface(
              shape = RoundedCornerShape(50),
              color = CyberCardBg.copy(alpha = 0.85f),
              border = BorderStroke(1.dp, CyberBorderActive.copy(alpha = 0.65f)),
              modifier =
                Modifier
                  .heightIn(min = 38.dp)
                  .clip(RoundedCornerShape(50))
                  .clickable { showLangMenu = true }
                  .testTag("usdt_language_selector"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Default.Language,
                  contentDescription = t("Select language", "भाषा चुनें"),
                  tint = CyberTextPrimary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (isHindi) "हिन्दी" else "English",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = CyberTextPrimary,
                )
                Icon(
                  imageVector = Icons.Default.ArrowDropDown,
                  contentDescription = null,
                  tint = CyberTextPrimary,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            DropdownMenu(
              expanded = showLangMenu,
              onDismissRequest = { showLangMenu = false },
              containerColor = CyberCardBg,
            ) {
              DropdownMenuItem(
                text = { Text("English", color = CyberTextPrimary) },
                onClick = {
                  onLanguagePreferenceChange(AppLanguage.ENGLISH)
                  showLangMenu = false
                },
              )
              DropdownMenuItem(
                text = { Text("हिन्दी (Hindi)", color = CyberTextPrimary) },
                onClick = {
                  onLanguagePreferenceChange(AppLanguage.HINDI)
                  showLangMenu = false
                },
              )
            }
          }
        }
      }

      // Centered Deposit USDT Title Pill + Subtitle
      item {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = CyberCardBg.copy(alpha = 0.9f),
            border = BorderStroke(1.5.dp, CyberBorderActive),
            shadowElevation = 6.dp,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CyberCyan.copy(alpha = 0.18f))
                    .border(1.dp, CyberCyan, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.ArrowDownward,
                  contentDescription = null,
                  tint = CyberCyan,
                  modifier = Modifier.size(14.dp),
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isHindi) "USDT जमा करें" else "Deposit USDT",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = CyberTextPrimary,
              )
            }
          }

          Text(
            text =
              if (isHindi) "ब्लॉकचेन नेटवर्क के माध्यम से USDT जमा करें"
              else "Deposit USDT via Blockchain Network",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
          )
        }
      }

      // Network Selector (3-column row matching mockup: BNB Smart Chain, Ethereum, TON Network + TRON option)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CyberNetworkChip(
              network = UsdtNetwork.BSC_BEP20,
              title = "BNB Smart Chain",
              code = "(BEP20)",
              badgeColor = Color(0xFFF3BA2F),
              selected = displayedNetwork == UsdtNetwork.BSC_BEP20,
              tag = "network_option_bsc",
              modifier = Modifier.weight(1f),
              onClick = {
                if (isBoundOrderLocked) {
                  onShowMessage("Order #${boundOrder.orderCode} network is locked.")
                } else {
                  onSelectNetwork(UsdtNetwork.BSC_BEP20)
                  validationError = null
                }
              },
            )
            CyberNetworkChip(
              network = UsdtNetwork.ETH_ERC20,
              title = "Ethereum",
              code = "(ERC20)",
              badgeColor = Color(0xFF94A3FF),
              selected = displayedNetwork == UsdtNetwork.ETH_ERC20,
              tag = "network_option_eth",
              modifier = Modifier.weight(1f),
              onClick = {
                if (isBoundOrderLocked) {
                  onShowMessage("Order #${boundOrder.orderCode} network is locked.")
                } else {
                  onSelectNetwork(UsdtNetwork.ETH_ERC20)
                  validationError = null
                }
              },
            )
            CyberNetworkChip(
              network = UsdtNetwork.TON,
              title = "TON Network",
              code = "(TON)",
              badgeColor = Color(0xFF0098EA),
              selected = displayedNetwork == UsdtNetwork.TON,
              tag = "network_option_ton",
              modifier = Modifier.weight(1f),
              onClick = {
                if (isBoundOrderLocked) {
                  onShowMessage("Order #${boundOrder.orderCode} network is locked.")
                } else {
                  onSelectNetwork(UsdtNetwork.TON)
                  validationError = null
                }
              },
            )
          }

          // Compact TRON (TRC20) pill so existing TRC20 functionality remains directly accessible
          Surface(
            shape = RoundedCornerShape(10.dp),
            color =
              if (displayedNetwork == UsdtNetwork.TRON_TRC20) CyberCardSelected
              else CyberCardBg.copy(alpha = 0.72f),
            border =
              BorderStroke(
                width = if (displayedNetwork == UsdtNetwork.TRON_TRC20) 1.5.dp else 1.dp,
                color = if (displayedNetwork == UsdtNetwork.TRON_TRC20) CyberBorderActive else CyberBorder,
              ),
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  if (isBoundOrderLocked) {
                    onShowMessage("Order #${boundOrder.orderCode} network is locked.")
                  } else {
                    onSelectNetwork(UsdtNetwork.TRON_TRC20)
                    validationError = null
                  }
                }
                .testTag("network_option_trc20"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier.size(20.dp).clip(CircleShape).background(Color(0xFFEF0027)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "T",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "TRON Network (TRC20)",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = CyberTextPrimary,
                )
              }
              Text(
                text = if (displayedNetwork == UsdtNetwork.TRON_TRC20) t("Selected", "चयनित") else t("Alternative", "वैकल्पिक"),
                style = MaterialTheme.typography.labelSmall,
                color = if (displayedNetwork == UsdtNetwork.TRON_TRC20) CyberCyan else CyberTextSecondary,
              )
            }
          }
        }
      }

      // Main Glassmorphic Deposit Card: QR + Address + Copy + Amount + TXID + Screenshot + Submit
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = CyberCardBg.copy(alpha = 0.94f),
          border = BorderStroke(1.5.dp, CyberBorderActive.copy(alpha = 0.85f)),
          shadowElevation = 8.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // QR Code (left) + Network Info, Address & Copy Button (right)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
              val isCompactWidth = maxWidth < 340.dp
              if (isCompactWidth) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  ScannableUsdtQrBox(address = displayedAddress, size = 152.dp)
                  AddressDetailsBlock(
                    selectedNetwork = displayedNetwork,
                    walletAddress = displayedAddress,
                    isCopied = copiedAddress == displayedAddress,
                    onCopy = {
                      clipboard.setText(AnnotatedString(displayedAddress))
                      copiedAddress = displayedAddress
                      onShowMessage("Wallet address copied!")
                    },
                  )
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  ScannableUsdtQrBox(address = displayedAddress, size = 132.dp)
                  Box(modifier = Modifier.weight(1f)) {
                    AddressDetailsBlock(
                      selectedNetwork = displayedNetwork,
                      walletAddress = displayedAddress,
                      isCopied = copiedAddress == displayedAddress,
                      onCopy = {
                        clipboard.setText(AnnotatedString(displayedAddress))
                        copiedAddress = displayedAddress
                        onShowMessage("Wallet address copied!")
                      },
                    )
                  }
                }
              }
            }

            HorizontalDivider(color = CyberBorder.copy(alpha = 0.85f))

            // Deposit Amount ($10 - $1,000 USD) + Live 1 USDT = ₹114 INR Conversion
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (isHindi) "जमा राशि (USDT)" else "Deposit Amount (USDT)",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = CyberTextPrimary,
                )
                Text(
                  text = t("Min \$10 • Max \$1,000", "न्यूनतम \$10 • अधिकतम \$1,000"),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = CyberGold,
                )
              }

              OutlinedTextField(
                value = amountInput,
                onValueChange = {
                  if (!isBoundOrderLocked) {
                    amountInput = it
                    validationError = null
                    submissionFeedback = null
                  }
                },
                readOnly = isBoundOrderLocked,
                placeholder = {
                  Text(t("Enter USDT amount (\$10 - \$1,000)", "USDT राशि दर्ज करें (\$10 - \$1,000)"), color = CyberTextSecondary)
                },
                prefix = {
                  Text(
                    text = "$ ",
                    color = CyberCyan,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  )
                },
                suffix = {
                  Text(
                    text = "USDT",
                    color = CyberTextSecondary,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CyberTextPrimary,
                    unfocusedTextColor = CyberTextPrimary,
                    focusedBorderColor = CyberBorderActive,
                    unfocusedBorderColor = CyberBorder,
                    focusedContainerColor = CyberCardInset,
                    unfocusedContainerColor = CyberCardInset,
                    cursorColor = CyberCyan,
                  ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("usdt_deposit_amount_input"),
              )

              // Quick amount chips
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(10, 50, 100, 500, 1000).forEach { preset ->
                  val chosen = amountInput.toDoubleOrNull() == preset.toDouble()
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (chosen) CyberBlueStart else CyberCardInset,
                    border = BorderStroke(1.dp, if (chosen) CyberBorderActive else CyberBorder),
                    modifier =
                      Modifier
                        .weight(1f)
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !isBoundOrderLocked) {
                          amountInput = preset.toString()
                          validationError = null
                          submissionFeedback = null
                        },
                  ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                      Text(
                        text = "$$preset",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontFamily = JetBrainsMono,
                          fontWeight = FontWeight.Bold,
                        ),
                        color = if (chosen) Color.White else CyberTextPrimary,
                      )
                    }
                  }
                }
              }

              // Conversion summary box + Place Order button
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = CyberCardInset,
                border = BorderStroke(1.dp, CyberBorder),
                modifier = Modifier.fillMaxWidth().testTag("usdt_inr_conversion_box"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(
                      text = "1 USDT = ₹${USDT_TO_INR_RATE.toInt()} INR",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = CyberGold,
                      modifier = Modifier.testTag("usdt_hero_rate_label"),
                    )
                    Text(
                      text = t("You will receive: ${formatInr(estimatedInr)}", "आपको प्राप्त होगा: ${formatInr(estimatedInr)}"),
                      style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                      ),
                      color = CyberGreen,
                    )
                  }

                  Surface(
                    shape = RoundedCornerShape(50),
                    color = BlackCard,
                    border = BorderStroke(1.dp, RedBorder),
                    modifier =
                      Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                          if (
                            boundOrder != null &&
                              boundOrder.status == TxStatus.PENDING &&
                              boundOrder.isAwaitingPayment &&
                              !isBoundOrderExpired
                          ) {
                            onShowMessage("Order #${boundOrder.orderCode} is already active.")
                            return@clickable
                          }
                          val parsed = amountInput.toDoubleOrNull()
                          when {
                            parsed == null || !parsed.isFinite() ->
                              validationError = "Enter a valid deposit amount in USDT."
                            parsed < MINIMUM_USDT_DEPOSIT ->
                              validationError = MINIMUM_USDT_DEPOSIT_ERROR
                            parsed > MAXIMUM_USDT_DEPOSIT ->
                              validationError = MAXIMUM_USDT_DEPOSIT_ERROR
                            else -> {
                              validationError = null
                              onCreateOrder(displayedNetwork, parsed) { ok, msg, created ->
                                if (ok && created != null) {
                                  activeOrderId = created.id
                                  selectedStatusTab = TxStatus.PENDING
                                }
                                submissionFeedback = ok to msg
                                onShowMessage(msg)
                              }
                            }
                          }
                        }
                        .testTag("usdt_create_order_button"),
                  ) {
                    Text(
                      text = t("Place Order", "ऑर्डर दें"),
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = WhiteText,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }

            // Active 15-minute payment countdown banner if awaiting payment
            if (activeOrder != null && activeOrder.status == TxStatus.PENDING && activeOrder.isAwaitingPayment) {
              val remainingSeconds =
                ((activeOrder.paymentExpiresAtEpochMs ?: nowMillis) - nowMillis)
                  .coerceAtLeast(0L)
                  .div(1000L)
                  .toInt()
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = LightRedBackground,
                border = BorderStroke(1.dp, RedBorder.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().testTag("usdt_payment_timer_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Default.Schedule,
                      contentDescription = null,
                      tint = CyberGold,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = t(
                        "Order #${activeOrder.orderCode} • Complete payment",
                        "ऑर्डर #${activeOrder.orderCode} • भुगतान पूरा करें",
                      ),
                      style = MaterialTheme.typography.labelSmall,
                      color = CyberTextPrimary,
                    )
                  }
                  Text(
                    text = formatCountdown(remainingSeconds),
                    style = MaterialTheme.typography.titleSmall.copy(
                      fontFamily = JetBrainsMono,
                      fontWeight = FontWeight.Bold,
                    ),
                    color = CyberGold,
                  )
                }
              }
            }

            // Enter Transaction ID (TXID)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier.size(20.dp).clip(CircleShape).background(CyberCyan),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Default.Tag,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isHindi) "ट्रांज़ैक्शन आईडी (TXID) दर्ज करें:" else "Enter Transaction ID (TXID):",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = CyberTextPrimary,
                )
              }

              OutlinedTextField(
                value = txHashInput,
                onValueChange = {
                  txHashInput = it
                  validationError = null
                  submissionFeedback = null
                },
                placeholder = { Text(t("Enter TXID here", "यहां TXID दर्ज करें"), color = CyberTextSecondary) },
                leadingIcon = {
                  Text(
                    text = "#",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CyberTextSecondary,
                  )
                },
                singleLine = true,
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CyberTextPrimary,
                    unfocusedTextColor = CyberTextPrimary,
                    focusedBorderColor = CyberBorderActive,
                    unfocusedBorderColor = CyberBorder,
                    focusedContainerColor = CyberCardInset,
                    unfocusedContainerColor = CyberCardInset,
                    cursorColor = CyberCyan,
                  ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("usdt_tx_hash_input"),
              )
            }

            // Upload Payment Screenshot (Photo Picker)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier.size(20.dp).clip(CircleShape).background(CyberBlueEnd),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text =
                    if (isHindi) "भुगतान स्क्रीनशॉट अपलोड करें:" else "Upload Payment Screenshot:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = CyberTextPrimary,
                )
              }

              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .minTouchSafeUploadBox()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyberCardInset)
                    .drawBehind {
                      drawRoundRect(
                        color = if (screenshotUri != null) CyberGreen else CyberBorderActive.copy(alpha = 0.7f),
                        style =
                          Stroke(
                            width = 2.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                          ),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                      )
                    }
                    .clickable(enabled = canUploadScreenshot) {
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("usdt_upload_screenshot_button"),
                contentAlignment = Alignment.Center,
              ) {
                if (screenshotUri != null) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                      AsyncImage(
                        model = screenshotUri,
                        contentDescription = t("Selected payment screenshot", "चयनित भुगतान स्क्रीनशॉट"),
                        contentScale = ContentScale.Crop,
                        modifier =
                          Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, CyberGreen, RoundedCornerShape(8.dp)),
                      )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = screenshotLabel ?: t("Screenshot selected", "स्क्रीनशॉट चयनित"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = CyberGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = t("Tap to replace screenshot", "स्क्रीनशॉट बदलने के लिए टैप करें"),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberTextSecondary,
                      )
                    }
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = t("Uploaded", "अपलोड किया गया"),
                      tint = CyberGreen,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                } else {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Default.Image,
                      contentDescription = null,
                      tint = CyberTextPrimary,
                      modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                      Text(
                        text =
                          if (isHindi) "स्क्रीनशॉट अपलोड करने के लिए क्लिक करें"
                          else "Click to upload or select screenshot",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = CyberTextPrimary,
                        textAlign = TextAlign.Center,
                      )
                      Text(
                        text = "(PNG, JPG, JPEG)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberTextSecondary,
                      )
                    }
                  }
                }
              }
            }

            if (validationError != null) {
              Text(
                text = localizeRuntimeMessage(validationError!!, activeLanguage),
                color = CyberRed,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.testTag("usdt_deposit_error"),
              )
            }

            if (submissionFeedback != null) {
              val (ok, msg) = submissionFeedback!!
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (ok) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                border = BorderStroke(1.dp, if (ok) CyberGreen else CyberRed),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = localizeRuntimeMessage(msg, activeLanguage),
                  style = MaterialTheme.typography.bodySmall,
                  color = if (ok) CyberGreen else CyberRed,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            // Submit Deposit Gradient Button
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Brush.horizontalGradient(listOf(CyberBlueStart, CyberBlueEnd)))
                  .clickable {
                    if (boundOrder != null && (!boundOrder.isAwaitingPayment || boundOrder.status != TxStatus.PENDING || isBoundOrderExpired)) {
                      val expiredMsg = "Payment window expired or order closed. Proof upload is disabled."
                      validationError = expiredMsg
                      onShowMessage(expiredMsg)
                      return@clickable
                    }
                    val parsed = amountInput.toDoubleOrNull()
                    val trimmedHash = txHashInput.trim()
                    when {
                      parsed == null || !parsed.isFinite() -> {
                        validationError = "Enter a valid deposit amount in USDT."
                      }
                      parsed < MINIMUM_USDT_DEPOSIT -> {
                        validationError = MINIMUM_USDT_DEPOSIT_ERROR
                        onShowMessage(MINIMUM_USDT_DEPOSIT_ERROR)
                      }
                      parsed > MAXIMUM_USDT_DEPOSIT -> {
                        validationError = MAXIMUM_USDT_DEPOSIT_ERROR
                        onShowMessage(MAXIMUM_USDT_DEPOSIT_ERROR)
                      }
                      trimmedHash.isEmpty() -> {
                        validationError = "Transaction ID (TXID) is required."
                        onShowMessage("Transaction ID (TXID) is required.")
                      }
                      screenshotUri.isNullOrBlank() -> {
                        validationError = "Please upload your payment screenshot."
                        onShowMessage("Please upload your payment screenshot.")
                      }
                      else -> {
                        validationError = null
                        val reusableOrderId =
                          boundOrder
                            ?.takeIf {
                              it.status == TxStatus.PENDING &&
                                it.isAwaitingPayment &&
                                !isBoundOrderExpired
                            }
                            ?.id
                        val submitNetwork = boundOrder?.network ?: displayedNetwork
                        val submitAmount = boundOrder?.requestedAmountUsdt ?: parsed
                        onSubmitDepositWithProof(
                          reusableOrderId,
                          submitNetwork,
                          submitAmount,
                          trimmedHash,
                          screenshotUri,
                        ) { success, msg ->
                          submissionFeedback = success to msg
                          if (success) {
                            activeOrderId = null
                            txHashInput = ""
                            screenshotUri = null
                            screenshotLabel = null
                          }
                          onShowMessage(msg)
                        }
                      }
                    }
                  }
                  .testTag("usdt_deposit_submit_button"),
              contentAlignment = Alignment.Center,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Send,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isHindi) "जमा सबमिट करें" else "Submit Deposit",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                )
              }
            }
          }
        }
      }

      // Two-Column Deposit Rules & Information + Important Rules (matching mockup)
      item {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          if (maxWidth < 330.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              DepositRulesInfoCard(modifier = Modifier.fillMaxWidth())
              ImportantRulesCard(modifier = Modifier.fillMaxWidth())
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              DepositRulesInfoCard(modifier = Modifier.weight(1f).fillMaxHeight())
              ImportantRulesCard(modifier = Modifier.weight(1f).fillMaxHeight())
            }
          }
        }
      }

      // Active Order Review / Progress Card (matching mockup)
      if (activeOrder != null) {
        item {
          ActiveOrderReviewCard(
            record = activeOrder,
            nowMillis = nowMillis,
            onRefreshStatus = {
              onRecheckStatus(activeOrder.id) { _, msg ->
                submissionFeedback = true to msg
                onShowMessage(msg)
              }
            },
          )
        }
      }

      // Bottom 3 Status Filter Tabs: Pending Orders (N), Successful Orders (N), Failed Orders (N)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OrderCountTabPill(
            label = t("Pending Orders", "लंबित ऑर्डर"),
            count = pendingDeposits.size,
            icon = Icons.Default.Description,
            accent = CyberGold,
            selected = selectedStatusTab == TxStatus.PENDING,
            tag = "usdt_pending_orders_tab",
            modifier = Modifier.weight(1f),
            onClick = { selectedStatusTab = TxStatus.PENDING },
          )
          OrderCountTabPill(
            label = t("Successful Orders", "सफल ऑर्डर"),
            count = successfulDeposits.size,
            icon = Icons.Default.CheckCircle,
            accent = CyberGreen,
            selected = selectedStatusTab == TxStatus.SUCCESS,
            tag = "usdt_successful_orders_tab",
            modifier = Modifier.weight(1f),
            onClick = { selectedStatusTab = TxStatus.SUCCESS },
          )
          OrderCountTabPill(
            label = t("Failed Orders", "विफल ऑर्डर"),
            count = failedDeposits.size,
            icon = Icons.Default.Cancel,
            accent = CyberRed,
            selected = selectedStatusTab == TxStatus.FAILED,
            tag = "usdt_failed_orders_tab",
            modifier = Modifier.weight(1f),
            onClick = { selectedStatusTab = TxStatus.FAILED },
          )
        }
      }

      // Filtered Deposit History List for the selected status tab
      if (filteredTabDeposits.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = CyberCardBg.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, CyberBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text =
                when (selectedStatusTab) {
                  TxStatus.PENDING -> t("No pending USDT deposit orders yet.", "अभी तक कोई लंबित USDT जमा ऑर्डर नहीं है।")
                  TxStatus.SUCCESS -> t("No verified USDT deposit orders yet.", "अभी तक कोई सत्यापित USDT जमा ऑर्डर नहीं है।")
                  TxStatus.FAILED -> t("No failed or expired USDT deposit orders.", "कोई विफल या समय-समाप्त USDT जमा ऑर्डर नहीं है।")
                },
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
          }
        }
      } else {
        items(filteredTabDeposits, key = { it.id }) { record ->
          CyberUsdtHistoryCard(
            record = record,
            onSelect = {
              activeOrderId = record.id
              val amt = record.verifiedAmountUsdt ?: record.requestedAmountUsdt
              amountInput =
                if (amt % 1.0 == 0.0) amt.toInt().toString()
                else String.format(java.util.Locale.US, "%.2f", amt)
              txHashInput = record.txHash.orEmpty()
              screenshotUri = record.screenshotUri
              screenshotLabel =
                record.screenshotUri?.substringAfterLast('/')?.ifBlank { "payment_screenshot.jpg" }
              validationError = null
              submissionFeedback = null
              if (state.selectedUsdtNetwork != record.network) {
                onSelectNetwork(record.network)
              }
            },
            onRefresh = {
              onRecheckStatus(record.id) { _, msg -> onShowMessage(msg) }
            },
          )
        }
      }

      // Full Ledger Payment History Shortcut
      item {
        OutlinedButton(
          onClick = onOpenUsdtHistory,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.2.dp, RedBorder),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = BlackCard,
              contentColor = WhiteText,
            ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("usdt_view_history_button"),
        ) {
          Text(t("View Full USDT Payment History", "पूर्ण USDT भुगतान इतिहास देखें"), style = MaterialTheme.typography.labelLarge)
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

private fun Modifier.minTouchSafeUploadBox(): Modifier = this.heightIn(min = 66.dp)

@Composable
private fun CyberNetworkChip(
  network: UsdtNetwork,
  title: String,
  code: String,
  badgeColor: Color,
  selected: Boolean,
  tag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (selected) CyberCardSelected else CyberCardBg.copy(alpha = 0.8f),
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) CyberBorderActive else CyberBorder,
      ),
    shadowElevation = if (selected) 6.dp else 0.dp,
    modifier =
      modifier
        .heightIn(min = 56.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(26.dp).clip(CircleShape).background(badgeColor.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier.size(16.dp).clip(CircleShape).background(badgeColor),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text =
              when (network) {
                UsdtNetwork.BSC_BEP20 -> "B"
                UsdtNetwork.ETH_ERC20 -> "Ξ"
                UsdtNetwork.TON -> "▽"
                UsdtNetwork.TRON_TRC20 -> "T"
              },
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.ExtraBold,
              fontSize = 10.sp,
            ),
            color = if (network == UsdtNetwork.BSC_BEP20) CyberDarkNavyInk else Color.White,
          )
        }
      }
      Spacer(modifier = Modifier.width(6.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            lineHeight = 13.sp,
          ),
          color = CyberTextPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = code,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = if (selected) CyberBlueStart else CyberTextSecondary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun ScannableUsdtQrBox(address: String, size: androidx.compose.ui.unit.Dp) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    QrCodeCard(
      content = address,
      qrSize = size,
      moduleColor = BlackPremium,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Surface(
      shape = RoundedCornerShape(50),
      color = Color(0xFFECFDF5),
      border = BorderStroke(1.dp, CyberGreen),
    ) {
      Text(
        text = "₮ USDT",
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
        ),
        color = CyberGreen,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
      )
    }
  }
}

@Composable
private fun AddressDetailsBlock(
  selectedNetwork: UsdtNetwork,
  walletAddress: String = selectedNetwork.walletAddress,
  isCopied: Boolean,
  onCopy: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = selectedNetwork.fullNetworkName,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = CyberTextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).testTag("usdt_selected_network_label"),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFFDCFCE7),
        border = BorderStroke(1.dp, CyberGreen.copy(alpha = 0.7f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = CyberGreen,
            modifier = Modifier.size(12.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = t("Active", "सक्रिय"),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = CyberGreen,
          )
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = t("Wallet Address:", "वॉलेट पता:"),
        style = MaterialTheme.typography.labelSmall,
        color = CyberTextSecondary,
      )
      Text(
        text = walletAddress,
        style = MaterialTheme.typography.bodySmall.copy(
          fontFamily = JetBrainsMono,
          fontWeight = FontWeight.Bold,
          lineHeight = 17.sp,
        ),
        color = CyberTextPrimary,
        modifier = Modifier.testTag("usdt_selected_address"),
      )
    }

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(42.dp)
          .clip(RoundedCornerShape(50))
          .background(
            if (isCopied) Brush.horizontalGradient(listOf(Color(0xFF159A62), CyberGreen))
            else Brush.horizontalGradient(listOf(CyberBlueStart, CyberBlueEnd))
          )
          .clickable(onClick = onCopy)
          .testTag("usdt_copy_address_button"),
      contentAlignment = Alignment.Center,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = if (isCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
          contentDescription = if (isCopied) t("Address Copied", "पता कॉपी हो गया") else t("Copy Address", "पता कॉपी करें"),
          tint = Color.White,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (isCopied) t("Address Copied", "पता कॉपी हो गया") else t("Copy Address", "पता कॉपी करें"),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
        )
      }
    }
  }
}

@Composable
private fun DepositRulesInfoCard(modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = CyberCardBg.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, CyberBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.Info,
          contentDescription = null,
          tint = CyberCyan,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = t("Deposit Rules & Information", "जमा नियम और जानकारी"),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = CyberTextPrimary,
        )
      }
      RuleNumberedLine("1.", t("Minimum Deposit: \$10 (USD)", "न्यूनतम जमा: \$10 (USD)"))
      RuleNumberedLine("2.", t("Maximum Deposit: \$1,000 (USD)", "अधिकतम जमा: \$1,000 (USD)"))
      RuleNumberedLine("3.", "1 USDT = ₹114 (INR)", highlight = CyberGold)
      RuleNumberedLine("4.", t("After successful verification, your wallet will be credited in INR.", "सफल सत्यापन के बाद, आपका वॉलेट INR में क्रेडिट किया जाएगा।"))
      RuleNumberedLine("5.", t("You must use the correct network and wallet address.", "आपको सही नेटवर्क और वॉलेट पता का उपयोग करना होगा।"))
    }
  }
}

@Composable
private fun RuleNumberedLine(num: String, text: String, highlight: Color = CyberTextSecondary) {
  Row(verticalAlignment = Alignment.Top) {
    Text(
      text = num,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      color = highlight,
      modifier = Modifier.width(18.dp),
    )
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = if (highlight != CyberTextSecondary) FontWeight.Bold else FontWeight.Normal,
        lineHeight = 15.sp,
      ),
      color = highlight,
    )
  }
}

@Composable
private fun ImportantRulesCard(modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = CyberCardBg.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, CyberBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.Shield,
          contentDescription = null,
          tint = CyberGreen,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = t("Important Rules", "महत्वपूर्ण नियम"),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = CyberGreen,
        )
      }
      ImportantRuleItem(t("Deposit Amount must be between \$10 and \$1,000", "जमा राशि \$10 से \$1,000 के बीच होनी चाहिए"))
      ImportantRuleItem(t("Provide correct TXID & screenshot", "सही TXID और स्क्रीनशॉट प्रदान करें"))
      ImportantRuleItem(t("Wait for blockchain confirmation", "ब्लॉकचेन पुष्टि की प्रतीक्षा करें"))
      ImportantRuleItem(t("Failed or expired orders move to Failed History", "विफल या समय-समाप्त ऑर्डर विफल इतिहास में चले जाते हैं"))
    }
  }
}

@Composable
private fun ImportantRuleItem(text: String) {
  Row(verticalAlignment = Alignment.Top) {
    Icon(
      imageVector = Icons.Default.CheckCircle,
      contentDescription = null,
      tint = CyberGreen,
      modifier = Modifier.size(14.dp).padding(top = 1.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
      color = CyberTextPrimary,
    )
  }
}

@Composable
private fun ActiveOrderReviewCard(
  record: UsdtDepositRecord,
  nowMillis: Long,
  onRefreshStatus: () -> Unit,
) {
  val activeLanguage = LocalAppLanguage.current
  val displayUsdt = record.verifiedAmountUsdt ?: record.requestedAmountUsdt
  val inrValue = convertUsdtToInr(displayUsdt)
  val isAwaitingPayment = record.status == TxStatus.PENDING && record.isAwaitingPayment
  val isReviewing = record.status == TxStatus.PENDING && !record.isAwaitingPayment

  val statusTitle =
    when {
      isAwaitingPayment -> t("Payment Pending", "भुगतान लंबित")
      isReviewing -> t("Order Review", "ऑर्डर समीक्षा")
      record.status == TxStatus.SUCCESS -> t("Successful", "सफल")
      else -> t("Failed", "विफल")
    }
  val statusColor =
    when {
      isAwaitingPayment -> CyberCyan
      isReviewing -> CyberGold
      record.status == TxStatus.SUCCESS -> CyberGreen
      else -> CyberRed
    }

  val infiniteTransition = rememberInfiniteTransition(label = "reviewStripe")
  val stripeOffset by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 32f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "stripeOffset",
  )

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = CyberCardBg.copy(alpha = 0.94f),
    border = BorderStroke(1.5.dp, CyberBorderActive.copy(alpha = 0.75f)),
    modifier = Modifier.fillMaxWidth().testTag("usdt_active_order_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1.3f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              tint = CyberGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = t("Order ID", "ऑर्डर आईडी"),
              style = MaterialTheme.typography.labelMedium,
              color = CyberTextPrimary,
            )
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "#${record.orderCode}",
            style = MaterialTheme.typography.bodySmall.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
            color = CyberGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.HourglassBottom,
              contentDescription = null,
              tint = CyberGold,
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text =
                if (isAwaitingPayment && record.paymentExpiresAtEpochMs != null) {
                  val remSec = ((record.paymentExpiresAtEpochMs - nowMillis).coerceAtLeast(0L) / 1000L).toInt()
                  t("Expire: ${formatCountdown(remSec)}", "समाप्ति: ${formatCountdown(remSec)}")
                } else {
                  t("Review Time: 2 Hours", "समीक्षा समय: 2 घंटे")
                },
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline,
              ),
              color = CyberCyan,
            )
          }
        }

        Column(
          modifier = Modifier.weight(0.85f).padding(horizontal = 6.dp),
          horizontalAlignment = Alignment.Start,
        ) {
          Text(
            text = t("Amount", "राशि"),
            style = MaterialTheme.typography.labelSmall,
            color = CyberTextSecondary,
          )
          val usdtNumText =
            if (displayUsdt % 1.0 == 0.0) displayUsdt.toInt().toString()
            else String.format(java.util.Locale.US, "%.2f", displayUsdt)
          Text(
            text = "$$usdtNumText",
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
            color = CyberTextPrimary,
          )
          Text(
            text = formatInr(inrValue),
            style = MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
            color = CyberGreen,
          )
        }

        Column(
          modifier = Modifier.weight(1.05f),
          horizontalAlignment = Alignment.End,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              tint = CyberGold,
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = t("Status", "स्थिति"),
              style = MaterialTheme.typography.labelSmall,
              color = CyberTextSecondary,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Surface(
            shape = RoundedCornerShape(50),
            color = statusColor,
            modifier = Modifier.clickable(enabled = isReviewing, onClick = onRefreshStatus),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (isReviewing) Icons.Default.Search else Icons.Default.Refresh,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = statusTitle,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
              )
            }
          }
        }
      }

      if (isReviewing || isAwaitingPayment) {
        Text(
          text =
            if (isAwaitingPayment) t("Transfer USDT to the address above and upload your proof.", "ऊपर दिए पते पर USDT ट्रांसफर करें और अपना प्रमाण अपलोड करें।")
            else t("Your payment is under review. Please wait...", "आपके भुगतान की समीक्षा हो रही है। कृपया प्रतीक्षा करें..."),
          style = MaterialTheme.typography.labelSmall,
          color = CyberTextSecondary,
          modifier = Modifier.align(Alignment.End),
        )

        val progressFraction =
          if (isAwaitingPayment && record.paymentExpiresAtEpochMs != null) {
            val total = 900_000f
            val rem = (record.paymentExpiresAtEpochMs - nowMillis).coerceIn(0L, 900_000L).toFloat()
            (rem / total).coerceIn(0.08f, 1f)
          } else {
            0.55f
          }

        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(12.dp)
              .clip(RoundedCornerShape(50))
              .background(CyberCardInset)
              .border(1.dp, CyberBorder, RoundedCornerShape(50))
        ) {
          Canvas(
            modifier =
              Modifier
                .fillMaxWidth(progressFraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
          ) {
            drawRect(
              brush = Brush.horizontalGradient(listOf(CyberBlueStart, CyberCyan))
            )
            val stripeW = 16f
            var x = -size.height + stripeOffset
            while (x < size.width + size.height) {
              val path = Path().apply {
                moveTo(x, size.height)
                lineTo(x + stripeW * 0.6f, size.height)
                lineTo(x + size.height + stripeW * 0.6f, 0f)
                lineTo(x + size.height, 0f)
                close()
              }
              drawPath(path, color = Color.White.copy(alpha = 0.22f))
              x += stripeW * 2f
            }
          }
        }
      } else {
        Text(
          text = localizeRuntimeMessage(record.verificationMessage, activeLanguage),
          style = MaterialTheme.typography.bodySmall,
          color = if (record.status == TxStatus.FAILED) CyberRed else CyberGreen,
        )
      }
    }
  }
}

@Composable
private fun OrderCountTabPill(
  label: String,
  count: Int,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: Color,
  selected: Boolean,
  tag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (selected) CyberCardSelected else CyberCardBg.copy(alpha = 0.85f),
    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) CyberBorderActive else CyberBorder),
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(15.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.SemiBold,
          fontSize = 10.sp,
          lineHeight = 12.sp,
        ),
        color = CyberTextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Box(
        modifier = Modifier.size(20.dp).clip(CircleShape).background(accent),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = count.toString(),
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            fontSize = 10.sp,
          ),
          color = Color.White,
        )
      }
    }
  }
}

@Composable
private fun CyberUsdtHistoryCard(
  record: UsdtDepositRecord,
  onSelect: () -> Unit,
  onRefresh: () -> Unit,
) {
  val displayAmount = record.verifiedAmountUsdt ?: record.requestedAmountUsdt
  val accent =
    when (record.status) {
      TxStatus.PENDING -> if (record.isAwaitingPayment) CyberCyan else CyberGold
      TxStatus.SUCCESS -> CyberGreen
      TxStatus.FAILED -> CyberRed
    }
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = CyberCardBg.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, CyberBorder),
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onSelect),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${record.network.displayName} • ${formatUsdt(displayAmount)}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = CyberTextPrimary,
          )
          Text(
            text = "#${record.orderCode} • ${formatInr(convertUsdtToInr(displayAmount))} • ${record.createdAt}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
            color = CyberTextSecondary,
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = accent.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        ) {
          Text(
            text =
              when {
                record.status == TxStatus.PENDING && record.isAwaitingPayment -> t("Payment Pending", "भुगतान लंबित")
                record.status == TxStatus.PENDING -> t("Order Review", "ऑर्डर समीक्षा")
                record.status == TxStatus.SUCCESS -> t("Successful", "सफल")
                else -> t("Failed", "विफल")
              },
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      if (!record.txHash.isNullOrBlank()) {
        Text(
          text = "TXID: ${record.txHash}",
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
          color = CyberCyan,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (!record.screenshotUri.isNullOrBlank()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          AsyncImage(
            model = record.screenshotUri,
            contentDescription = t("Uploaded deposit screenshot", "अपलोड किया गया जमा स्क्रीनशॉट"),
            contentScale = ContentScale.Crop,
            modifier =
              Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, CyberBorderActive, RoundedCornerShape(6.dp)),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = t("Payment proof attached", "भुगतान प्रमाण संलग्न"),
            style = MaterialTheme.typography.labelSmall,
            color = CyberGreen,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = localizeRuntimeMessage(record.verificationMessage, LocalAppLanguage.current),
          style = MaterialTheme.typography.labelSmall,
          color = if (record.status == TxStatus.FAILED) CyberRed else CyberTextSecondary,
          modifier = Modifier.weight(1f),
        )
        if (record.status == TxStatus.PENDING && !record.isAwaitingPayment) {
          Spacer(modifier = Modifier.width(8.dp))
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = CyberCardInset,
            border = BorderStroke(1.dp, CyberBorderActive),
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onRefresh),
          ) {
            Text(
              text = t("Re-check", "पुनः जांचें"),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = CyberCyan,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}
