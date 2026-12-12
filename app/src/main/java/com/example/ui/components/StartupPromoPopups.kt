package com.example.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.PnpUiState
import com.example.model.USDT_TO_INR_RATE
import com.example.ui.i18n.t
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class StartupPopupStage {
  ACCOUNT_SECURITY,
  HIGHEST_COMMISSION,
  DISMISSED,
}

fun advanceStartupPopup(current: StartupPopupStage): StartupPopupStage =
  when (current) {
    StartupPopupStage.ACCOUNT_SECURITY -> StartupPopupStage.HIGHEST_COMMISSION
    StartupPopupStage.HIGHEST_COMMISSION,
    StartupPopupStage.DISMISSED -> StartupPopupStage.DISMISSED
  }

private val GoldLight = Color(0xFFFFF5B8)
private val GoldBright = Color(0xFFFACC15)
private val GoldDeep = Color(0xFFB45309)
private val GoldRimBrush = Brush.linearGradient(listOf(GoldLight, GoldBright, Color(0xFFEAB308), GoldDeep))

private val RoyalPurpleDeep = Color(0xFF2B0757)
private val RoyalPurpleMid = Color(0xFF5B10A8)
private val RoyalPurpleBright = Color(0xFF8B2CF5)
private val SecurityInk = Color(0xFF1E1B4B)
private val SecurityPurpleText = Color(0xFF6D28D9)
private val TetherGreen = Color(0xFF10B981)
private val TetherGreenDark = Color(0xFF047857)

@Composable
fun AccountSecurityPopupDialog(
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    val cardShape = RoundedCornerShape(24.dp)
    Box(
      modifier =
        Modifier
          .fillMaxWidth(0.92f)
          .widthIn(max = 420.dp)
          .clip(cardShape)
          .background(
            Brush.verticalGradient(
              0.0f to RoyalPurpleDeep,
              0.24f to RoyalPurpleMid,
              0.44f to Color(0xFFAD74F7),
              0.62f to Color(0xFFF6F0FF),
              0.88f to Color(0xFFFFFFFF),
              1.0f to Color(0xFF3E0A7C),
            )
          )
          .border(width = 2.5.dp, brush = GoldRimBrush, shape = cardShape)
          .testTag("popup_account_security"),
    ) {
      // Decorative corner purple-gold waves at the bottom
      Canvas(modifier = Modifier.matchParentSize()) {
        val leftWave = Path().apply {
          moveTo(0f, size.height * 0.84f)
          quadraticTo(size.width * 0.24f, size.height * 0.90f, size.width * 0.36f, size.height)
          lineTo(0f, size.height)
          close()
        }
        drawPath(
          path = leftWave,
          brush = Brush.linearGradient(listOf(Color(0xFF5B10A8), Color(0xFF290652))),
        )
        drawPath(
          path = leftWave,
          brush = GoldRimBrush,
          style = Stroke(width = 3.dp.toPx()),
        )

        val rightWave = Path().apply {
          moveTo(size.width, size.height * 0.84f)
          quadraticTo(size.width * 0.76f, size.height * 0.90f, size.width * 0.64f, size.height)
          lineTo(size.width, size.height)
          close()
        }
        drawPath(
          path = rightWave,
          brush = Brush.linearGradient(listOf(Color(0xFF5B10A8), Color(0xFF290652))),
        )
        drawPath(
          path = rightWave,
          brush = GoldRimBrush,
          style = Stroke(width = 3.dp.toPx()),
        )
      }

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Top Close Row
        Box(modifier = Modifier.fillMaxWidth()) {
          SecurityShieldHeroArtwork(
            modifier =
              Modifier
                .align(Alignment.Center)
                .padding(top = 2.dp)
                .size(width = 210.dp, height = 104.dp)
          )

          Box(
            modifier =
              Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onDismiss)
                .testTag("popup_security_close_button"),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = CircleShape,
              color = Color.White,
              shadowElevation = 4.dp,
              modifier = Modifier.size(34.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = t("Close security popup", "सुरक्षा पॉपअप बंद करें"),
                  tint = RoyalPurpleDeep,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }

        // Curved Purple & Gold Banner Ribbon
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.Transparent,
          border = BorderStroke(2.dp, GoldRimBrush),
          shadowElevation = 6.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  Brush.horizontalGradient(
                    listOf(Color(0xFF3E0A7C), Color(0xFF7E22CE), Color(0xFF3E0A7C))
                  )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Box(
              modifier =
                Modifier
                  .size(26.dp)
                  .clip(CircleShape)
                  .background(GoldBright.copy(alpha = 0.22f))
                  .border(1.dp, GoldBright, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = GoldLight,
                modifier = Modifier.size(16.dp),
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            val moneyPrefix = t("YOUR MONEY IS ", "आपका पैसा ")
            val moneyAccent = t("100% SECURE!", "100% सुरक्षित है!")
            Text(
              text =
                buildAnnotatedString {
                  withStyle(SpanStyle(color = Color.White)) {
                    append(moneyPrefix)
                  }
                  withStyle(SpanStyle(color = GoldBright)) {
                    append(moneyAccent)
                  }
                },
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
              textAlign = TextAlign.Center,
              maxLines = 2,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Cream & Gold Center Highlight Card
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFFFFFBEB),
          border = BorderStroke(1.8.dp, GoldBright),
          shadowElevation = 4.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  Brush.horizontalGradient(listOf(Color(0xFFFEF3C7), Color(0xFFFFFBEB), Color(0xFFFEF9C3)))
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SecurityHundredBadge(modifier = Modifier.size(width = 76.dp, height = 74.dp))

            Spacer(modifier = Modifier.width(12.dp))
            Box(
              modifier =
                Modifier
                  .width(1.5.dp)
                  .height(54.dp)
                  .background(Color(0xFFD97706).copy(alpha = 0.45f))
            )
            Spacer(modifier = Modifier.width(12.dp))

            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = t("NO BANK ACCOUNT", "कोई बैंक खाता"),
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp,
                  ),
                color = SecurityInk,
                textAlign = TextAlign.Center,
              )
              Text(
                text = t("FREEZE!", "फ्रीज़ नहीं!"),
                style =
                  MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                  ),
                color = SecurityPurpleText,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Verified & Accurate Account Security Summary Copy
        val secPart1 = t("Protected with ", "सत्यापित पेआउट नियंत्रण, खाता सुरक्षा नियमों और ")
        val secPart2 = t("encrypted sign-in", "एन्क्रिप्टेड साइन-इन")
        val secPart3 = t(", verified payout controls, and account security rules in ", " के साथ सुरक्षित — ")
        Text(
          text =
            buildAnnotatedString {
              append(secPart1)
              withStyle(SpanStyle(color = SecurityPurpleText, fontWeight = FontWeight.Bold)) {
                append(secPart2)
              }
              append(secPart3)
              withStyle(SpanStyle(color = SecurityPurpleText, fontWeight = FontWeight.ExtraBold)) {
                append("PNP Pay")
              }
              append(".")
            },
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
          color = SecurityInk,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Three Purple Circular Security Feature Badges
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          SecurityMiniFeature(
            icon = Icons.Default.VerifiedUser,
            label = t("Your Account\nSafe", "आपका खाता\nसुरक्षित"),
            modifier = Modifier.weight(1f),
          )
          Box(modifier = Modifier.width(1.dp).height(34.dp).background(Color(0xFFDDD6FE)))
          SecurityMiniFeature(
            icon = Icons.Default.Lock,
            label = t("Verified\nSecurity", "सत्यापित\nसुरक्षा"),
            modifier = Modifier.weight(1f),
          )
          Box(modifier = Modifier.width(1.dp).height(34.dp).background(Color(0xFFDDD6FE)))
          SecurityMiniFeature(
            icon = Icons.Default.Bolt,
            label = t("Smooth\nTransactions", "सुगम\nलेनदेन"),
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Primary CTA Button: OK, GOT IT
        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
          contentPadding = PaddingValues(0.dp),
          modifier =
            Modifier
              .fillMaxWidth(0.86f)
              .heightIn(min = 50.dp)
              .border(2.dp, GoldRimBrush, RoundedCornerShape(50))
              .clip(RoundedCornerShape(50))
              .background(
                Brush.horizontalGradient(
                  listOf(Color(0xFF4C1D95), Color(0xFF9333EA), Color(0xFF5B21B6))
                )
              )
              .testTag("popup_security_ok_button"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
          ) {
            Text(
              text = t("OK, GOT IT", "ठीक है, समझ गया"),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
              color = Color.White,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(24.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}

@Composable
fun HighestCommissionPopupDialog(
  state: PnpUiState = PnpUiState(),
  onDismiss: () -> Unit,
  onOpenDownloadPage: (() -> Unit)? = null,
) {
  val configuredUsdtRate = USDT_TO_INR_RATE.toInt()
  val configuredCashbackPercent =
    state.cashbackOffers.firstOrNull()?.cashbackPercent ?: CASHBACK_RATE_PERCENT
  val cashbackText = String.format(Locale.US, "%.1f%%", configuredCashbackPercent)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    val cardShape = RoundedCornerShape(24.dp)
    Box(
      modifier =
        Modifier
          .fillMaxWidth(0.92f)
          .widthIn(max = 420.dp)
          .clip(cardShape)
          .background(
            Brush.verticalGradient(
              0.0f to Color(0xFF1A053A),
              0.38f to Color(0xFF2E0B66),
              0.72f to Color(0xFF21074C),
              1.0f to Color(0xFF14032E),
            )
          )
          .border(width = 2.5.dp, brush = GoldRimBrush, shape = cardShape)
          .clickable(enabled = onOpenDownloadPage != null) {
            onOpenDownloadPage?.invoke()
          }
          .testTag("popup_highest_commission"),
    ) {
      // Subtle cosmic diagonal glow & bottom golden corner swooshes
      Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0xFF7E22CE).copy(alpha = 0.45f), Color.Transparent),
              center = Offset(size.width * 0.28f, size.height * 0.16f),
              radius = size.width * 0.48f,
            ),
          radius = size.width * 0.48f,
          center = Offset(size.width * 0.28f, size.height * 0.16f),
        )
        drawLine(
          brush = Brush.linearGradient(listOf(GoldBright.copy(alpha = 0.7f), Color.Transparent)),
          start = Offset(0f, size.height * 0.24f),
          end = Offset(size.width * 0.35f, size.height * 0.30f),
          strokeWidth = 4.dp.toPx(),
        )
        drawLine(
          brush = Brush.linearGradient(listOf(Color.Transparent, GoldBright.copy(alpha = 0.7f))),
          start = Offset(size.width * 0.7f, size.height * 0.22f),
          end = Offset(size.width, size.height * 0.17f),
          strokeWidth = 4.dp.toPx(),
        )
        // Bottom corner gold sweeps
        val bottomLeft = Path().apply {
          moveTo(0f, size.height * 0.86f)
          quadraticTo(size.width * 0.22f, size.height * 0.94f, size.width * 0.34f, size.height)
          lineTo(0f, size.height)
          close()
        }
        drawPath(bottomLeft, brush = Brush.linearGradient(listOf(GoldBright, GoldDeep)))
        val bottomRight = Path().apply {
          moveTo(size.width, size.height * 0.86f)
          quadraticTo(size.width * 0.78f, size.height * 0.94f, size.width * 0.66f, size.height)
          lineTo(size.width, size.height)
          close()
        }
        drawPath(bottomRight, brush = Brush.linearGradient(listOf(GoldDeep, GoldBright)))
      }

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Header: Trophy + Special Offer + Close(X) + HIGHEST COMMISSION APP
        Box(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TrophyEmblemArtwork(
              modifier = Modifier.size(width = 112.dp, height = 118.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.Start,
            ) {
              // Special offer badge (leave right margin for X button)
              Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF1F0A44),
                border = BorderStroke(1.2.dp, GoldBright),
                modifier = Modifier.padding(end = 42.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(13.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = t("SPECIAL OFFER", "विशेष ऑफ़र"),
                    style =
                      MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                      ),
                    color = GoldLight,
                    maxLines = 1,
                  )
                }
              }

              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = t("HIGHEST", "सबसे अधिक"),
                style =
                  MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontSize = 27.sp,
                    lineHeight = 29.sp,
                  ),
                color = Color.White,
                maxLines = 1,
              )
              Text(
                text = t("COMMISSION APP", "कमीशन ऐप"),
                style =
                  MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontSize = 20.sp,
                    lineHeight = 23.sp,
                  ),
                color = GoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )

              Spacer(modifier = Modifier.height(6.dp))
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, GoldLight),
              ) {
                Box(
                  modifier =
                    Modifier
                      .background(Brush.horizontalGradient(listOf(Color(0xFFD97706), GoldBright, Color(0xFFD97706))))
                      .padding(horizontal = 10.dp, vertical = 4.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = t("= Earn More with PNP Pay! =", "= PNP Pay के साथ अधिक कमाएं! ="),
                    style =
                      MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontStyle = FontStyle.Italic,
                      ),
                    color = RoyalPurpleDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          // Top-Right Close Button (48dp touch target)
          Box(
            modifier =
              Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onDismiss)
                .testTag("popup_commission_close_button"),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = CircleShape,
              color = Color(0xFF190A3B),
              border = BorderStroke(1.8.dp, Color.White),
              modifier = Modifier.size(34.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = t("Close commission popup", "कमीशन पॉपअप बंद करें"),
                  tint = Color.White,
                  modifier = Modifier.size(19.dp),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Side-by-Side Neon Rate Cards: USDT PRICE ₹114 & INR CASHBACK 5.2%
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val sideBySide = maxWidth >= 280.dp
          if (sideBySide) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              NeonRateCard(
                title = t("USDT PRICE", "USDT मूल्य"),
                value = "₹$configuredUsdtRate",
                borderBrush = Brush.linearGradient(listOf(Color(0xFF93C5FD), Color(0xFF3B82F6), Color(0xFF60A5FA))),
                bgBrush = Brush.verticalGradient(listOf(Color(0xFF1E1B75), Color(0xFF0F174E))),
                glowColor = Color(0xFF3B82F6),
                modifier = Modifier.weight(1f),
                iconContent = { TetherCoinIcon(modifier = Modifier.size(48.dp)) },
              )
              NeonRateCard(
                title = t("INR CASHBACK", "INR कैशबैक"),
                value = cashbackText,
                borderBrush = Brush.linearGradient(listOf(Color(0xFF86EFAC), Color(0xFF22C55E), Color(0xFF4ADE80))),
                bgBrush = Brush.verticalGradient(listOf(Color(0xFF065F46), Color(0xFF022C22))),
                glowColor = Color(0xFF22C55E),
                modifier = Modifier.weight(1f),
                iconContent = { GrowthCoinsIcon(modifier = Modifier.size(48.dp)) },
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              NeonRateCard(
                title = t("USDT PRICE", "USDT मूल्य"),
                value = "₹$configuredUsdtRate",
                borderBrush = Brush.linearGradient(listOf(Color(0xFF93C5FD), Color(0xFF3B82F6))),
                bgBrush = Brush.verticalGradient(listOf(Color(0xFF1E1B75), Color(0xFF0F174E))),
                glowColor = Color(0xFF3B82F6),
                modifier = Modifier.fillMaxWidth(),
                iconContent = { TetherCoinIcon(modifier = Modifier.size(44.dp)) },
              )
              NeonRateCard(
                title = t("INR CASHBACK", "INR कैशबैक"),
                value = cashbackText,
                borderBrush = Brush.linearGradient(listOf(Color(0xFF86EFAC), Color(0xFF22C55E))),
                bgBrush = Brush.verticalGradient(listOf(Color(0xFF065F46), Color(0xFF022C22))),
                glowColor = Color(0xFF22C55E),
                modifier = Modifier.fillMaxWidth(),
                iconContent = { GrowthCoinsIcon(modifier = Modifier.size(44.dp)) },
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // USDT DEPOSIT / USDT WITHDRAW Dual Banner Card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color.Transparent,
          border =
            BorderStroke(
              1.6.dp,
              Brush.horizontalGradient(listOf(GoldBright, Color(0xFFE879F9), GoldBright)),
            ),
          shadowElevation = 6.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  Brush.horizontalGradient(
                    listOf(Color(0xFF310A6B), Color(0xFF581C87), Color(0xFF310A6B))
                  )
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            UsdtServiceHighlight(
              titleTop = "USDT",
              titleBottom = t("DEPOSIT", "जमा"),
              subtitle = t("Fast  •  Secure  •  Easy", "तेज़  •  सुरक्षित  •  आसान"),
              accentRingColor = Color(0xFFC084FC),
              modifier = Modifier.weight(1f),
            )
            Box(
              modifier =
                Modifier
                  .width(1.dp)
                  .height(44.dp)
                  .background(Color.White.copy(alpha = 0.25f))
            )
            UsdtServiceHighlight(
              titleTop = "USDT",
              titleBottom = t("WITHDRAW", "निकासी"),
              subtitle = t("Quick  •  Safe  •  Reliable", "त्वरित  •  सुरक्षित  •  विश्वसनीय"),
              accentRingColor = Color(0xFF4ADE80),
              modifier = Modifier.weight(1f),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4-Column Feature Icons Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.Top,
        ) {
          CommissionBadgeItem(
            icon = Icons.Default.Security,
            label = t("FAST &\nSECURE", "तेज़ और\nसुरक्षित"),
            modifier = Modifier.weight(1f),
          )
          CommissionBadgeItem(
            icon = Icons.Default.Bolt,
            label = t("INSTANT\nPROCESSING", "त्वरित\nप्रोसेसिंग"),
            modifier = Modifier.weight(1f),
          )
          CommissionBadgeItem(
            icon = Icons.Default.Star,
            label = t("BEST\nCOMMISSION", "सर्वश्रेष्ठ\nकमीशन"),
            modifier = Modifier.weight(1f),
          )
          CommissionBadgeItem(
            icon = Icons.Default.SupportAgent,
            label = t("24/7\nSUPPORT", "24/7\nसहायता"),
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Bottom Ribbon: More Rewards. More Benefits.
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color.Transparent,
          border = BorderStroke(1.4.dp, GoldRimBrush),
          modifier = Modifier.fillMaxWidth(0.9f),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  Brush.horizontalGradient(
                    listOf(Color(0xFF4C1D95), Color(0xFF7E22CE), Color(0xFF4C1D95))
                  )
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Default.Star,
              contentDescription = null,
              tint = GoldBright,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = t("More Rewards. More Benefits.", "अधिक इनाम। अधिक लाभ।"),
              style =
                MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.ExtraBold,
                  fontStyle = FontStyle.Italic,
                ),
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Default.Star,
              contentDescription = null,
              tint = GoldBright,
              modifier = Modifier.size(14.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Bottom Gold CTA Button Flanked by Coins
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          SmallGoldCoinDecoration(modifier = Modifier.size(30.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              if (onOpenDownloadPage != null) {
                onOpenDownloadPage()
              } else {
                onDismiss()
              }
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color(0xFF1A053A)),
            contentPadding = PaddingValues(0.dp),
            modifier =
              Modifier
                .weight(1f)
                .heightIn(min = 50.dp)
                .shadow(10.dp, RoundedCornerShape(50))
                .border(2.dp, GoldLight, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(
                  Brush.verticalGradient(listOf(GoldLight, GoldBright, Color(0xFFF59E0B)))
                )
                .testTag("popup_commission_ok_button"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
              Text(
                text = t("OK, GOT IT", "ठीक है, समझ गया"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = Color(0xFF1A053A),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF1A053A),
                modifier = Modifier.size(24.dp),
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          SmallGoldCoinDecoration(modifier = Modifier.size(30.dp))
        }
      }
    }
  }
}

@Composable
private fun SecurityShieldHeroArtwork(modifier: Modifier = Modifier) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * 0.48f
      val cy = size.height * 0.50f

      // Radial golden glow halo
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(GoldBright.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(cx, cy),
            radius = size.height * 0.52f,
          ),
        radius = size.height * 0.52f,
        center = Offset(cx, cy),
      )

      // Golden orbital ring
      drawOval(
        brush = GoldRimBrush,
        topLeft = Offset(size.width * 0.14f, size.height * 0.24f),
        size = Size(size.width * 0.72f, size.height * 0.54f),
        style = Stroke(width = 3.5.dp.toPx()),
      )

      // Twinkling stars
      drawFourPointStar(Offset(size.width * 0.14f, size.height * 0.25f), 8.dp.toPx(), GoldLight)
      drawFourPointStar(Offset(size.width * 0.84f, size.height * 0.28f), 7.dp.toPx(), GoldBright)
      drawFourPointStar(Offset(size.width * 0.22f, size.height * 0.72f), 5.dp.toPx(), GoldLight)

      // Shield path
      val shieldW = size.height * 0.72f
      val shieldH = size.height * 0.80f
      val shieldTop = cy - shieldH * 0.50f
      val shieldPath =
        Path().apply {
          moveTo(cx, shieldTop)
          lineTo(cx + shieldW * 0.50f, shieldTop + shieldH * 0.16f)
          quadraticTo(
            cx + shieldW * 0.48f,
            shieldTop + shieldH * 0.68f,
            cx,
            shieldTop + shieldH,
          )
          quadraticTo(
            cx - shieldW * 0.48f,
            shieldTop + shieldH * 0.68f,
            cx - shieldW * 0.50f,
            shieldTop + shieldH * 0.16f,
          )
          close()
        }
      drawPath(
        path = shieldPath,
        brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8), Color(0xFF1E3A8A))),
      )
      drawPath(
        path = shieldPath,
        brush = GoldRimBrush,
        style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round),
      )

      // White checkmark inside shield
      val checkPath =
        Path().apply {
          moveTo(cx - shieldW * 0.21f, cy - shieldH * 0.01f)
          lineTo(cx - shieldW * 0.04f, cy + shieldH * 0.15f)
          lineTo(cx + shieldW * 0.23f, cy - shieldH * 0.16f)
        }
      drawPath(
        path = checkPath,
        color = Color.White,
        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      // Gold padlock anchored on bottom-right of shield
      val lockX = cx + shieldW * 0.34f
      val lockY = cy + shieldH * 0.14f
      val lockW = shieldW * 0.44f
      val lockH = shieldH * 0.34f
      drawArc(
        brush = GoldRimBrush,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(lockX - lockW * 0.28f, lockY - lockH * 0.62f),
        size = Size(lockW * 0.56f, lockH * 0.85f),
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
      )
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(GoldLight, GoldBright, Color(0xFFD97706))),
        topLeft = Offset(lockX - lockW * 0.5f, lockY - lockH * 0.15f),
        size = Size(lockW, lockH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
      )
      drawRoundRect(
        color = Color(0xFF92400E),
        topLeft = Offset(lockX - lockW * 0.5f, lockY - lockH * 0.15f),
        size = Size(lockW, lockH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx()),
      )
      // Keyhole
      drawCircle(color = Color(0xFF451A03), radius = 3.dp.toPx(), center = Offset(lockX, lockY + lockH * 0.28f))
      drawLine(
        color = Color(0xFF451A03),
        start = Offset(lockX, lockY + lockH * 0.30f),
        end = Offset(lockX, lockY + lockH * 0.56f),
        strokeWidth = 2.6.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }
  }
}

@Composable
private fun SecurityHundredBadge(modifier: Modifier = Modifier) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * 0.5f
      val path =
        Path().apply {
          moveTo(cx, 2.dp.toPx())
          lineTo(size.width - 4.dp.toPx(), size.height * 0.16f)
          quadraticTo(size.width * 0.90f, size.height * 0.72f, cx, size.height - 2.dp.toPx())
          quadraticTo(size.width * 0.10f, size.height * 0.72f, 4.dp.toPx(), size.height * 0.16f)
          close()
        }
      drawPath(
        path = path,
        brush = Brush.verticalGradient(listOf(Color(0xFF1F1638), Color(0xFF090612))),
      )
      drawPath(
        path = path,
        brush = GoldRimBrush,
        style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round),
      )
    }
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = "100%",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, fontSize = 18.sp),
        color = GoldBright,
        lineHeight = 19.sp,
      )
      Text(
        text = t("SECURE", "सुरक्षित"),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
        color = Color.White,
        lineHeight = 11.sp,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(3) {
          Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = GoldBright,
            modifier = Modifier.size(10.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SecurityMiniFeature(
  icon: ImageVector,
  label: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.padding(horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(
            Brush.verticalGradient(listOf(RoyalPurpleBright, Color(0xFF4C1D95)))
          )
          .border(1.2.dp, GoldBright, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.height(5.dp))
    Text(
      text = label,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 11.sp,
          lineHeight = 13.sp,
        ),
      color = SecurityInk,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun TrophyEmblemArtwork(modifier: Modifier = Modifier) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * 0.5f

      // Pedestal
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF6B21A8), Color(0xFF2E1065))),
        topLeft = Offset(size.width * 0.22f, size.height * 0.78f),
        size = Size(size.width * 0.56f, size.height * 0.14f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
      )
      drawRoundRect(
        brush = GoldRimBrush,
        topLeft = Offset(size.width * 0.28f, size.height * 0.71f),
        size = Size(size.width * 0.44f, size.height * 0.08f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
      )

      // Golden laurel leaves left & right
      for (i in 0..4) {
        val yOff = size.height * (0.28f + i * 0.09f)
        drawOval(
          brush = GoldRimBrush,
          topLeft = Offset(size.width * 0.08f + i * 2.dp.toPx(), yOff),
          size = Size(12.dp.toPx(), 6.dp.toPx()),
        )
        drawOval(
          brush = GoldRimBrush,
          topLeft = Offset(size.width * 0.80f - i * 2.dp.toPx(), yOff),
          size = Size(12.dp.toPx(), 6.dp.toPx()),
        )
      }

      // Trophy handles
      drawArc(
        brush = GoldRimBrush,
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(size.width * 0.14f, size.height * 0.24f),
        size = Size(size.width * 0.20f, size.height * 0.28f),
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
      )
      drawArc(
        brush = GoldRimBrush,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(size.width * 0.66f, size.height * 0.24f),
        size = Size(size.width * 0.20f, size.height * 0.28f),
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
      )

      // Trophy stem
      drawRect(
        brush = GoldRimBrush,
        topLeft = Offset(cx - 6.dp.toPx(), size.height * 0.58f),
        size = Size(12.dp.toPx(), size.height * 0.14f),
      )

      // Trophy bowl
      val bowlPath =
        Path().apply {
          moveTo(size.width * 0.22f, size.height * 0.20f)
          lineTo(size.width * 0.78f, size.height * 0.20f)
          quadraticTo(size.width * 0.76f, size.height * 0.56f, cx, size.height * 0.62f)
          quadraticTo(size.width * 0.24f, size.height * 0.56f, size.width * 0.22f, size.height * 0.20f)
          close()
        }
      drawPath(
        path = bowlPath,
        brush = Brush.verticalGradient(listOf(GoldLight, GoldBright, Color(0xFFD97706))),
      )
      drawPath(
        path = bowlPath,
        color = Color(0xFF92400E),
        style = Stroke(width = 1.5.dp.toPx()),
      )

      // Small gold crown on top
      val crownPath =
        Path().apply {
          moveTo(cx - 14.dp.toPx(), size.height * 0.17f)
          lineTo(cx - 16.dp.toPx(), size.height * 0.06f)
          lineTo(cx - 6.dp.toPx(), size.height * 0.12f)
          lineTo(cx, size.height * 0.03f)
          lineTo(cx + 6.dp.toPx(), size.height * 0.12f)
          lineTo(cx + 16.dp.toPx(), size.height * 0.06f)
          lineTo(cx + 14.dp.toPx(), size.height * 0.17f)
          close()
        }
      drawPath(crownPath, brush = GoldRimBrush)
    }
    Text(
      text = "PNP\nPay",
      style =
        MaterialTheme.typography.labelLarge.copy(
          fontWeight = FontWeight.Black,
          fontStyle = FontStyle.Italic,
          lineHeight = 14.sp,
          fontSize = 13.sp,
        ),
      color = Color(0xFF1E1B4B),
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(bottom = 14.dp),
    )
  }
}

@Composable
private fun NeonRateCard(
  title: String,
  value: String,
  borderBrush: Brush,
  bgBrush: Brush,
  glowColor: Color,
  modifier: Modifier = Modifier,
  iconContent: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = Color.Transparent,
    border = BorderStroke(1.8.dp, borderBrush),
    shadowElevation = 4.dp,
    modifier = modifier,
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(bgBrush)
          .padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      iconContent()
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.ExtraBold,
              fontSize = 10.sp,
            ),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = value,
          style =
            MaterialTheme.typography.headlineSmall.copy(
              fontWeight = FontWeight.Black,
              fontSize = 26.sp,
            ),
          color = GoldBright,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun TetherCoinIcon(modifier: Modifier = Modifier) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val r = size.minDimension * 0.39f
      val center = Offset(size.width * 0.5f, size.height * 0.58f)
      drawCircle(
        brush = Brush.verticalGradient(listOf(Color(0xFF34D399), TetherGreen, TetherGreenDark)),
        radius = r,
        center = center,
      )
      drawCircle(
        color = Color.White,
        radius = r,
        center = center,
        style = Stroke(width = 1.8.dp.toPx()),
      )
      // Tiny crown
      val crown =
        Path().apply {
          moveTo(center.x - 9.dp.toPx(), center.y - r + 1.dp.toPx())
          lineTo(center.x - 10.dp.toPx(), center.y - r - 7.dp.toPx())
          lineTo(center.x - 4.dp.toPx(), center.y - r - 3.dp.toPx())
          lineTo(center.x, center.y - r - 9.dp.toPx())
          lineTo(center.x + 4.dp.toPx(), center.y - r - 3.dp.toPx())
          lineTo(center.x + 10.dp.toPx(), center.y - r - 7.dp.toPx())
          lineTo(center.x + 9.dp.toPx(), center.y - r + 1.dp.toPx())
          close()
        }
      drawPath(crown, brush = GoldRimBrush)
    }
    Text(
      text = "₮",
      color = Color.White,
      fontSize = 20.sp,
      fontWeight = FontWeight.ExtraBold,
      modifier = Modifier.padding(top = 6.dp),
    )
  }
}

@Composable
private fun GrowthCoinsIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    // Rising green arrow
    val arrow =
      Path().apply {
        moveTo(size.width * 0.14f, size.height * 0.62f)
        lineTo(size.width * 0.36f, size.height * 0.42f)
        lineTo(size.width * 0.54f, size.height * 0.48f)
        lineTo(size.width * 0.84f, size.height * 0.18f)
      }
    drawPath(
      path = arrow,
      color = Color(0xFF4ADE80),
      style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // Arrow head
    drawLine(
      color = Color(0xFF4ADE80),
      start = Offset(size.width * 0.84f, size.height * 0.18f),
      end = Offset(size.width * 0.68f, size.height * 0.20f),
      strokeWidth = 3.dp.toPx(),
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color(0xFF4ADE80),
      start = Offset(size.width * 0.84f, size.height * 0.18f),
      end = Offset(size.width * 0.82f, size.height * 0.34f),
      strokeWidth = 3.dp.toPx(),
      cap = StrokeCap.Round,
    )
    // Stacked gold coins
    repeat(3) { idx ->
      val topY = size.height * (0.76f - idx * 0.08f)
      drawOval(
        brush = GoldRimBrush,
        topLeft = Offset(size.width * 0.18f, topY),
        size = Size(size.width * 0.30f, 7.dp.toPx()),
      )
    }
    repeat(4) { idx ->
      val topY = size.height * (0.78f - idx * 0.08f)
      drawOval(
        brush = GoldRimBrush,
        topLeft = Offset(size.width * 0.52f, topY),
        size = Size(size.width * 0.34f, 7.dp.toPx()),
      )
    }
  }
}

@Composable
private fun UsdtServiceHighlight(
  titleTop: String,
  titleBottom: String,
  subtitle: String,
  accentRingColor: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.12f))
          .border(1.5.dp, accentRingColor, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Default.AccountBalanceWallet,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
      Box(
        modifier =
          Modifier
            .align(Alignment.BottomEnd)
            .size(16.dp)
            .clip(CircleShape)
            .background(TetherGreen)
            .border(1.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text("₮", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = titleTop,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
        color = Color.White,
        maxLines = 1,
      )
      Text(
        text = titleBottom,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, fontSize = 14.sp),
        color = GoldBright,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
        color = Color.White.copy(alpha = 0.90f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CommissionBadgeItem(
  icon: ImageVector,
  label: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(Color(0xFF1F0A44))
          .border(1.4.dp, GoldBright, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = GoldLight,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = label,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 9.5.sp,
          lineHeight = 11.sp,
        ),
      color = Color.White,
      textAlign = TextAlign.Center,
      maxLines = 2,
    )
  }
}

@Composable
private fun SmallGoldCoinDecoration(modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(Brush.radialGradient(listOf(GoldLight, GoldBright, Color(0xFFD97706))))
        .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "₮",
      color = Color(0xFF78350F),
      fontWeight = FontWeight.Black,
      fontSize = 14.sp,
    )
  }
}

private fun DrawScope.drawFourPointStar(
  center: Offset,
  radius: Float,
  color: Color,
) {
  val path = Path()
  val points = 8
  for (i in 0 until points) {
    val angle = (i * Math.PI / 4.0)
    val r = if (i % 2 == 0) radius else radius * 0.28f
    val x = center.x + (r * cos(angle)).toFloat()
    val y = center.y + (r * sin(angle)).toFloat()
    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
  }
  path.close()
  drawPath(path, color = color)
}

@Composable
fun YourMoneyIsSafeAlertDialog(
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true, usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = Color.White,
      border = BorderStroke(1.5.dp, Color(0xFFBFDBFE)),
      shadowElevation = 14.dp,
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp)
          .widthIn(max = 420.dp)
          .testTag("popup_money_safe"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(60.dp)
              .clip(CircleShape)
              .background(
                Brush.verticalGradient(
                  listOf(Color(0xFFDBEAFE), Color(0xFFEFF6FF))
                )
              )
              .border(1.5.dp, Color(0xFF1565D8), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.VerifiedUser,
            contentDescription = t("Your Money Is Safe", "आपका पैसा सुरक्षित है"),
            tint = Color(0xFF1565D8),
            modifier = Modifier.size(32.dp),
          )
        }

        Text(
          text = t("Your Money Is Safe", "आपका पैसा सुरक्षित है"),
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = Color(0xFF0D47A1),
          textAlign = TextAlign.Center,
        )

        Text(
          text =
            t(
              "Your funds and transaction records are protected. Please verify your payment details and keep your transaction receipt safe.",
              "आपकी धनराशि और लेनदेन रिकॉर्ड सुरक्षित हैं। कृपया अपने भुगतान विवरण सत्यापित करें और अपनी लेनदेन रसीद सुरक्षित रखें।",
            ),
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
          color = Color(0xFF334155),
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(24.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color(0xFF1565D8),
              contentColor = Color.White,
            ),
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("popup_money_safe_ok_button"),
        ) {
          Text(
            text = t("OK", "ठीक है"),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          )
        }
      }
    }
  }
}

