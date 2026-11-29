package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CurrencyType
import com.example.model.MAXIMUM_USDT_DEPOSIT
import com.example.model.MAXIMUM_USDT_DEPOSIT_ERROR
import com.example.model.MINIMUM_USDT_DEPOSIT
import com.example.model.MINIMUM_USDT_DEPOSIT_ERROR
import com.example.model.convertInrToUsdt
import com.example.model.convertUsdtToInr
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardShadow
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqHeaderEnd
import com.example.ui.theme.TurqHeaderStart
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary

private enum class DepositAppBrand(
  val id: String,
  val label: String,
  val isUsdt: Boolean,
  val tag: String,
) {
  PHONEPE("PhonePe", "PhonePe", false, "deposit_inr_app_phonepe"),
  PAYTM("Paytm", "Paytm", false, "deposit_inr_app_paytm"),
  GOOGLE_PAY("Google Pay", "Google Pay", false, "deposit_inr_app_gpay"),
  MOBIKWIK("MobiKwik", "MobiKwik", false, "deposit_inr_app_mobikwik"),
  INDUSPAY("IndusPay", "IndusPay", false, "deposit_inr_app_induspay"),
  BINANCE("Binance", "Binance", true, "deposit_usdt_app_binance"),
  BYBIT("Bybit", "Bybit", true, "deposit_usdt_app_bybit"),
  TRUST_WALLET("Trust Wallet", "Trust\nWallet", true, "deposit_usdt_app_trust"),
  METAMASK("MetaMask", "MetaMask", true, "deposit_usdt_app_metamask"),
  OKX_WALLET("OKX Wallet", "OKX\nWallet", true, "deposit_usdt_app_okx"),
}

private val INR_DEPOSIT_APPS = DepositAppBrand.entries.filter { !it.isUsdt }
private val USDT_DEPOSIT_APPS = DepositAppBrand.entries.filter { it.isUsdt }

@Composable
fun RequestDepositDialog(
  onOpenUsdtNetworks: () -> Unit,
  onConfirmDeposit: (amountInr: Double, methodLabel: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var activeCurrency by remember { mutableStateOf(CurrencyType.INR) }
  var inrInput by remember { mutableStateOf("") }
  var usdtInput by remember { mutableStateOf("") }
  var selectedBrand by remember { mutableStateOf(DepositAppBrand.PHONEPE) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val inrFocusRequester = remember { FocusRequester() }
  val usdtFocusRequester = remember { FocusRequester() }

  val parsedInr = inrInput.trim().toDoubleOrNull()
  val parsedUsdt = usdtInput.trim().toDoubleOrNull()

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = TurqCardWhite,
      border = BorderStroke(1.dp, TurqBorder),
      shadowElevation = 14.dp,
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 20.dp)
          .widthIn(max = 460.dp)
          .shadow(
            elevation = 16.dp,
            shape = RoundedCornerShape(24.dp),
            ambientColor = TurqCardShadow.copy(alpha = 0.28f),
            spotColor = TurqCardShadow.copy(alpha = 0.28f),
          ),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Header
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Request Deposit",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
            color = TurqTextPrimary,
          )
          Text(
            text = "Select your preferred deposit payment method.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = TurqTextSecondary,
          )
        }

        // Green USDT Deposit Box -> opens existing Network Selection screen
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.Transparent,
          border = BorderStroke(1.2.dp, TurqPrimary),
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(min = 56.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                Brush.horizontalGradient(
                  listOf(Color(0xFFC8FAF0), Color(0xFFE7FDF9))
                )
              )
              .clickable(onClick = onOpenUsdtNetworks)
              .testTag("dialog_switch_usdt_deposit"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            DepositTealWalletIcon(modifier = Modifier.size(30.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "Deposit USDT (BEP20 / ERC20 / TON / TRC20) • $10–$1,000",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp),
              color = TurqTextPrimary,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Select USDT network",
              tint = TurqTextPrimary,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        // Deposit Amount (INR / USDT) Header
        Row(verticalAlignment = Alignment.CenterVertically) {
          DepositTealWalletIcon(modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Deposit Amount (INR / USDT)",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
            color = TurqTextPrimary,
          )
        }

        // Side-by-side INR / USDT Amount Cards
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // INR Box
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF3F8FF),
            border =
              BorderStroke(
                width = if (activeCurrency == CurrencyType.INR) 1.5.dp else 1.dp,
                color = if (activeCurrency == CurrencyType.INR) TurqPrimary else TurqBorder,
              ),
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  activeCurrency = CurrencyType.INR
                  if (selectedBrand.isUsdt) selectedBrand = DepositAppBrand.PHONEPE
                  inrFocusRequester.requestFocus()
                },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IndiaFlagBadge(modifier = Modifier.size(width = 24.dp, height = 18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "INR",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
                  color = TurqTextPrimary,
                )
                Box(contentAlignment = Alignment.CenterStart) {
                  if (inrInput.isEmpty()) {
                    Text(
                      text = "Enter Amount",
                      style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                      color = TurqTextSecondary,
                      maxLines = 1,
                    )
                  }
                  BasicTextField(
                    value = inrInput,
                    onValueChange = { raw ->
                      inrInput = raw
                      activeCurrency = CurrencyType.INR
                      if (selectedBrand.isUsdt) {
                        selectedBrand = DepositAppBrand.PHONEPE
                      }
                      errorText = null
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(TurqPrimary),
                    textStyle =
                      MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = TurqTextPrimary,
                      ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .focusRequester(inrFocusRequester)
                        .testTag("dialog_amount_input"),
                  )
                }
              }
            }
          }

          // USDT Box
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF3F8FF),
            border =
              BorderStroke(
                width = if (activeCurrency == CurrencyType.USDT) 1.5.dp else 1.dp,
                color = if (activeCurrency == CurrencyType.USDT) TurqPrimary else TurqBorder,
              ),
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  activeCurrency = CurrencyType.USDT
                  if (!selectedBrand.isUsdt) selectedBrand = DepositAppBrand.BINANCE
                  usdtFocusRequester.requestFocus()
                },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TetherCircleBadge(modifier = Modifier.size(24.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "USDT",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
                  color = TurqTextPrimary,
                )
                Box(contentAlignment = Alignment.CenterStart) {
                  if (usdtInput.isEmpty()) {
                    Text(
                      text = "Enter Amount",
                      style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                      color = TurqTextSecondary,
                      maxLines = 1,
                    )
                  }
                  BasicTextField(
                    value = usdtInput,
                    onValueChange = { raw ->
                      usdtInput = raw
                      activeCurrency = CurrencyType.USDT
                      if (!selectedBrand.isUsdt) {
                        selectedBrand = DepositAppBrand.BINANCE
                      }
                      errorText = null
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(TurqPrimary),
                    textStyle =
                      MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = TurqTextPrimary,
                      ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .focusRequester(usdtFocusRequester)
                        .testTag("deposit_usdt_amount_input"),
                  )
                }
              }
            }
          }
        }

        // Conversion estimate line when positive input exists
        val conversionHint =
          when {
            activeCurrency == CurrencyType.USDT && parsedUsdt != null && parsedUsdt > 0.0 ->
              "Estimated value: ${formatInr(convertUsdtToInr(parsedUsdt))} • Min \$10 – Max \$1,000"
            activeCurrency == CurrencyType.INR && parsedInr != null && parsedInr > 0.0 ->
              "Estimated value: ${formatUsdt(convertInrToUsdt(parsedInr))}"
            else -> null
          }
        if (conversionHint != null) {
          Text(
            text = conversionHint,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono, fontSize = 11.sp),
            color = TurqIcon,
          )
        }

        // Preferred Method Divider
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HorizontalDivider(modifier = Modifier.weight(1f), color = TurqBorder)
          Text(
            text = "Preferred Method",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
            color = TurqTextPrimary,
          )
          HorizontalDivider(modifier = Modifier.weight(1f), color = TurqBorder)
        }

        // INR Apps Row
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "INR Apps:",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
            color = TurqTextPrimary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            INR_DEPOSIT_APPS.forEach { app ->
              DepositAppTile(
                brand = app,
                selected = selectedBrand == app,
                modifier = Modifier.weight(1f),
                onClick = {
                  selectedBrand = app
                  activeCurrency = CurrencyType.INR
                  errorText = null
                },
              )
            }
          }
        }

        // USDT Apps Row
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "USDT Apps:",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
            color = TurqTextPrimary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            USDT_DEPOSIT_APPS.forEach { app ->
              DepositAppTile(
                brand = app,
                selected = selectedBrand == app,
                modifier = Modifier.weight(1f),
                onClick = {
                  selectedBrand = app
                  activeCurrency = CurrencyType.USDT
                  errorText = null
                },
              )
            }
          }
        }

        if (errorText != null) {
          Text(
            text = errorText!!,
            color = PnpError,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.testTag("deposit_dialog_error"),
          )
        }

        // Bottom Buttons: Cancel + Submit Request
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.2.dp, TurqPrimary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TurqIcon),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
          ) {
            Text(
              text = "Cancel",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
          }

          Button(
            onClick = {
              val useUsdt =
                activeCurrency == CurrencyType.USDT ||
                  (inrInput.isBlank() && usdtInput.isNotBlank())
              if (useUsdt) {
                val usdtAmt = usdtInput.trim().toDoubleOrNull()
                when {
                  usdtAmt == null || !usdtAmt.isFinite() || usdtAmt <= 0.0 ->
                    errorText = "Enter a valid positive USDT amount."
                  usdtAmt < MINIMUM_USDT_DEPOSIT ->
                    errorText = MINIMUM_USDT_DEPOSIT_ERROR
                  usdtAmt > MAXIMUM_USDT_DEPOSIT ->
                    errorText = MAXIMUM_USDT_DEPOSIT_ERROR
                  else -> {
                    val methodTitle =
                      if (selectedBrand.isUsdt) "${selectedBrand.id} • ${formatUsdt(usdtAmt)}"
                      else "${DepositAppBrand.BINANCE.id} • ${formatUsdt(usdtAmt)}"
                    onConfirmDeposit(convertUsdtToInr(usdtAmt), methodTitle)
                  }
                }
              } else {
                val inrAmt = inrInput.trim().toDoubleOrNull()
                when {
                  inrAmt == null || !inrAmt.isFinite() || inrAmt <= 0.0 ->
                    errorText = "Enter a valid positive amount."
                  inrAmt > 50000.0 ->
                    errorText = "Amount exceeds single request limit (₹50,000)."
                  else -> {
                    val methodTitle =
                      if (!selectedBrand.isUsdt) selectedBrand.id
                      else DepositAppBrand.PHONEPE.id
                    onConfirmDeposit(inrAmt, methodTitle)
                  }
                }
              }
            },
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialog_submit_amount"),
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(50))
                  .background(Brush.horizontalGradient(listOf(TurqHeaderStart, TurqHeaderEnd))),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Submit Request",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DepositAppTile(
  brand: DepositAppBrand,
  selected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 2.dp)
        .testTag(brand.tag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = if (selected) TurqSoft else Color.White,
      border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) TurqPrimary else TurqBorder),
      shadowElevation = if (selected) 3.dp else 1.dp,
      modifier = Modifier.size(46.dp),
    ) {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(6.dp)) {
        DepositAppLogoMark(brand = brand, modifier = Modifier.fillMaxSize())
      }
    }
    Text(
      text = brand.label,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontSize = 10.sp,
          lineHeight = 12.sp,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        ),
      color = if (selected) TurqIcon else TurqTextPrimary,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun DepositAppLogoMark(brand: DepositAppBrand, modifier: Modifier = Modifier) {
  when (brand) {
    DepositAppBrand.PHONEPE -> {
      Box(
        modifier = modifier.clip(CircleShape).background(Color(0xFF5F259F)),
        contentAlignment = Alignment.Center,
      ) {
        Text("पे", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
      }
    }
    DepositAppBrand.PAYTM -> {
      Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Text(
          text = "paytm",
          color = Color(0xFF002970),
          fontWeight = FontWeight.ExtraBold,
          fontSize = 9.5.sp,
          maxLines = 1,
        )
      }
    }
    DepositAppBrand.GOOGLE_PAY -> {
      Canvas(modifier = modifier.padding(2.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.22f
        drawArc(
          color = Color(0xFF4285F4),
          startAngle = -35f,
          sweepAngle = 115f,
          useCenter = false,
          style = Stroke(width = stroke),
        )
        drawArc(
          color = Color(0xFF34A853),
          startAngle = 80f,
          sweepAngle = 95f,
          useCenter = false,
          style = Stroke(width = stroke),
        )
        drawArc(
          color = Color(0xFFFBBC05),
          startAngle = 175f,
          sweepAngle = 70f,
          useCenter = false,
          style = Stroke(width = stroke),
        )
        drawArc(
          color = Color(0xFFEA4335),
          startAngle = 245f,
          sweepAngle = 80f,
          useCenter = false,
          style = Stroke(width = stroke),
        )
        drawLine(
          color = Color(0xFF4285F4),
          start = Offset(w * 0.52f, h * 0.50f),
          end = Offset(w * 0.90f, h * 0.50f),
          strokeWidth = stroke * 0.85f,
        )
      }
    }
    DepositAppBrand.MOBIKWIK -> {
      Box(
        modifier = modifier.clip(RoundedCornerShape(7.dp)).background(Color(0xFF0072BC)),
        contentAlignment = Alignment.Center,
      ) {
        Text("M", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
      }
    }
    DepositAppBrand.INDUSPAY -> {
      Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Text(
          text = "d",
          color = Color(0xFFC82829),
          fontWeight = FontWeight.ExtraBold,
          fontSize = 20.sp,
        )
      }
    }
    DepositAppBrand.BINANCE -> {
      Canvas(modifier = modifier.padding(2.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val gold = Color(0xFFF3BA2F)
        val path = Path().apply {
          moveTo(cx, h * 0.08f)
          lineTo(w * 0.72f, h * 0.30f)
          lineTo(w * 0.60f, h * 0.42f)
          lineTo(cx, h * 0.31f)
          lineTo(w * 0.40f, h * 0.42f)
          lineTo(w * 0.28f, h * 0.30f)
          close()
        }
        drawPath(path, gold)
        val bottomPath = Path().apply {
          moveTo(cx, h * 0.92f)
          lineTo(w * 0.72f, h * 0.70f)
          lineTo(w * 0.60f, h * 0.58f)
          lineTo(cx, h * 0.69f)
          lineTo(w * 0.40f, h * 0.58f)
          lineTo(w * 0.28f, h * 0.70f)
          close()
        }
        drawPath(bottomPath, gold)
        val centerPath = Path().apply {
          moveTo(cx, h * 0.38f)
          lineTo(w * 0.62f, cy)
          lineTo(cx, h * 0.62f)
          lineTo(w * 0.38f, cy)
          close()
        }
        drawPath(centerPath, gold)
      }
    }
    DepositAppBrand.BYBIT -> {
      Box(
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF17181C)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "BYB",
          color = Color(0xFFF7A600),
          fontWeight = FontWeight.ExtraBold,
          fontSize = 9.5.sp,
          maxLines = 1,
        )
      }
    }
    DepositAppBrand.TRUST_WALLET -> {
      Canvas(modifier = modifier.padding(3.dp)) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
          moveTo(w * 0.50f, h * 0.08f)
          lineTo(w * 0.88f, h * 0.22f)
          lineTo(w * 0.82f, h * 0.64f)
          lineTo(w * 0.50f, h * 0.92f)
          lineTo(w * 0.18f, h * 0.64f)
          lineTo(w * 0.12f, h * 0.22f)
          close()
        }
        drawPath(shield, color = Color(0xFF0500FF), style = Stroke(width = w * 0.14f))
      }
    }
    DepositAppBrand.METAMASK -> {
      Canvas(modifier = modifier.padding(2.dp)) {
        val w = size.width
        val h = size.height
        val foxOrange = Color(0xFFE2761B)
        val foxDark = Color(0xFF763D16)
        val leftEar = Path().apply {
          moveTo(w * 0.14f, h * 0.14f)
          lineTo(w * 0.44f, h * 0.34f)
          lineTo(w * 0.22f, h * 0.58f)
          close()
        }
        val rightEar = Path().apply {
          moveTo(w * 0.86f, h * 0.14f)
          lineTo(w * 0.56f, h * 0.34f)
          lineTo(w * 0.78f, h * 0.58f)
          close()
        }
        val snout = Path().apply {
          moveTo(w * 0.24f, h * 0.52f)
          lineTo(w * 0.76f, h * 0.52f)
          lineTo(w * 0.50f, h * 0.88f)
          close()
        }
        drawPath(leftEar, foxOrange)
        drawPath(rightEar, foxOrange)
        drawPath(snout, Color(0xFFF6851B))
        drawCircle(foxDark, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.82f))
      }
    }
    DepositAppBrand.OKX_WALLET -> {
      Box(
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF111111)).padding(6.dp),
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val cell = size.width / 3f
          val coords = listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2)
          coords.forEach { (gx, gy) ->
            drawRect(
              color = Color.White,
              topLeft = Offset(gx * cell + 0.5f, gy * cell + 0.5f),
              size = Size(cell - 1f, cell - 1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DepositTealWalletIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    drawRoundRect(
      brush = Brush.linearGradient(listOf(TurqHeaderStart, TurqHeaderEnd)),
      topLeft = Offset(w * 0.08f, h * 0.18f),
      size = Size(w * 0.84f, h * 0.68f),
      cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
    )
    drawRoundRect(
      color = Color(0xFF0D47A1),
      topLeft = Offset(w * 0.56f, h * 0.40f),
      size = Size(w * 0.36f, h * 0.24f),
      cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
    )
    drawCircle(
      color = Color.White,
      radius = w * 0.06f,
      center = Offset(w * 0.68f, h * 0.52f),
    )
  }
}

@Composable
private fun IndiaFlagBadge(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.clip(RoundedCornerShape(3.dp))) {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFFFF9933), topLeft = Offset.Zero, size = Size(w, h / 3f))
    drawRect(Color.White, topLeft = Offset(0f, h / 3f), size = Size(w, h / 3f))
    drawRect(Color(0xFF138808), topLeft = Offset(0f, h * 2f / 3f), size = Size(w, h / 3f))
    drawCircle(
      color = Color(0xFF000080),
      radius = h * 0.13f,
      center = Offset(w / 2f, h / 2f),
      style = Stroke(width = 1.4f),
    )
  }
}

@Composable
private fun TetherCircleBadge(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.clip(CircleShape).background(Color(0xFF26A17B)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "₮",
      color = Color.White,
      fontWeight = FontWeight.Bold,
      fontSize = 14.sp,
    )
  }
}
