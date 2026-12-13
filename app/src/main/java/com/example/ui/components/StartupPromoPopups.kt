package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalOffer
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.PnpUiState
import com.example.model.USDT_TO_INR_RATE
import com.example.ui.i18n.t
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightRedBackground
import com.example.ui.theme.PrimaryTextDark
import com.example.ui.theme.RedBorder
import com.example.ui.theme.RedGradEnd
import com.example.ui.theme.RedGradStart
import com.example.ui.theme.RedPremium
import com.example.ui.theme.SecondaryTextGray
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class StartupPopupStage {
  SPECIAL_OFFER,
  SECURITY,
  CASHBACK,
  DISMISSED,
}

fun advanceStartupPopup(current: StartupPopupStage): StartupPopupStage =
  when (current) {
    StartupPopupStage.SPECIAL_OFFER -> StartupPopupStage.SECURITY
    StartupPopupStage.SECURITY -> StartupPopupStage.CASHBACK
    StartupPopupStage.CASHBACK,
    StartupPopupStage.DISMISSED -> StartupPopupStage.DISMISSED
  }

// Red + Royal Gold Luxury Gloss Palette for the 3 Startup Popups
private val GlossRedTop = Color(0xFFB3001B)
private val GlossRedBright = Color(0xFFD90429)
private val GlossRedDeep = Color(0xFF750010)
private val GlossRedDark = Color(0xFF3E0008)
private val GlossRedCardTop = Color(0xFF68000F)
private val GlossRedCardBottom = Color(0xFF3A0007)

private val RoyalGoldLight = Color(0xFFFFF4B8)
private val RoyalGoldBright = Color(0xFFFFD700)
private val RoyalGoldRich = Color(0xFFE5A918)
private val RoyalGoldDark = Color(0xFFB27500)
private val RoyalGoldTextDark = Color(0xFF2B0004)

private val RoyalGoldBorderBrush =
  Brush.linearGradient(
    listOf(RoyalGoldLight, RoyalGoldBright, RoyalGoldRich, RoyalGoldLight, RoyalGoldDark)
  )

private val RoyalGoldGlowBrush =
  Brush.horizontalGradient(
    listOf(RoyalGoldDark, RoyalGoldBright, RoyalGoldLight, RoyalGoldBright, RoyalGoldRich)
  )

private val GlossyRedSurfaceBrush =
  Brush.verticalGradient(
    0.0f to GlossRedBright,
    0.26f to GlossRedTop,
    0.66f to GlossRedDeep,
    1.0f to GlossRedDark,
  )

private val GlossyRedInnerCardBrush =
  Brush.verticalGradient(
    listOf(GlossRedCardTop.copy(alpha = 0.92f), GlossRedCardBottom.copy(alpha = 0.96f))
  )

private val TetherGreen = Color(0xFF26A17B)
private val TetherGreenDark = Color(0xFF1A7A5C)

// ---------------------------------------------------------------------------
// Shared Glossy Red + Royal Gold Popup Shell
// ---------------------------------------------------------------------------
@Composable
private fun GlossyRedGoldPopupShell(
  rootTestTag: String,
  badgeIcon: ImageVector,
  badgeLabel: String,
  stepLabel: String,
  closeTestTag: String,
  closeDescription: String,
  onDismiss: () -> Unit,
  content: @Composable ColumnScope.() -> Unit,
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
          .widthIn(max = 400.dp)
          .heightIn(max = 660.dp)
          .shadow(
            elevation = 20.dp,
            shape = cardShape,
            ambientColor = RoyalGoldBright.copy(alpha = 0.50f),
            spotColor = GlossRedBright.copy(alpha = 0.70f),
          )
          .clip(cardShape)
          .background(GlossyRedSurfaceBrush)
          .border(width = 2.4.dp, brush = RoyalGoldBorderBrush, shape = cardShape)
          .testTag(rootTestTag),
    ) {
      // Glossy glass sheen, radial gold aura, corner sweeps & twinkling stars
      Canvas(modifier = Modifier.matchParentSize()) {
        // Warm golden-crimson radial aura behind hero
        drawCircle(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  RoyalGoldBright.copy(alpha = 0.28f),
                  GlossRedBright.copy(alpha = 0.16f),
                  Color.Transparent,
                ),
              center = Offset(size.width * 0.5f, size.height * 0.18f),
              radius = size.width * 0.62f,
            ),
          radius = size.width * 0.62f,
          center = Offset(size.width * 0.5f, size.height * 0.18f),
        )

        // Glossy top specular glass curve
        val glossPath =
          Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * 0.20f)
            quadraticTo(
              size.width * 0.5f,
              size.height * 0.30f,
              0f,
              size.height * 0.18f,
            )
            close()
          }
        drawPath(
          path = glossPath,
          brush =
            Brush.verticalGradient(
              listOf(
                Color.White.copy(alpha = 0.22f),
                RoyalGoldLight.copy(alpha = 0.08f),
                Color.Transparent,
              )
            ),
        )

        // Diagonal glossy light streak
        drawLine(
          brush =
            Brush.linearGradient(
              listOf(Color.Transparent, RoyalGoldLight.copy(alpha = 0.22f), Color.Transparent)
            ),
          start = Offset(0f, size.height * 0.34f),
          end = Offset(size.width, size.height * 0.14f),
          strokeWidth = 18.dp.toPx(),
        )

        // Bottom royal gold accent corner arcs
        val bottomLeft =
          Path().apply {
            moveTo(0f, size.height * 0.88f)
            quadraticTo(size.width * 0.22f, size.height * 0.94f, size.width * 0.34f, size.height)
            lineTo(0f, size.height)
            close()
          }
        drawPath(
          bottomLeft,
          brush = Brush.linearGradient(listOf(GlossRedCardBottom, GlossRedDeep)),
        )
        drawPath(bottomLeft, brush = RoyalGoldBorderBrush, style = Stroke(width = 1.6.dp.toPx()))

        val bottomRight =
          Path().apply {
            moveTo(size.width, size.height * 0.88f)
            quadraticTo(size.width * 0.78f, size.height * 0.94f, size.width * 0.66f, size.height)
            lineTo(size.width, size.height)
            close()
          }
        drawPath(
          bottomRight,
          brush = Brush.linearGradient(listOf(GlossRedDeep, GlossRedCardBottom)),
        )
        drawPath(bottomRight, brush = RoyalGoldBorderBrush, style = Stroke(width = 1.6.dp.toPx()))

        // Ambient twinkling gold sparkles
        drawFourPointStar(
          Offset(size.width * 0.10f, size.height * 0.18f),
          6.dp.toPx(),
          RoyalGoldLight.copy(alpha = 0.85f),
        )
        drawFourPointStar(
          Offset(size.width * 0.88f, size.height * 0.22f),
          7.dp.toPx(),
          RoyalGoldBright.copy(alpha = 0.90f),
        )
        drawFourPointStar(
          Offset(size.width * 0.14f, size.height * 0.84f),
          5.dp.toPx(),
          RoyalGoldLight.copy(alpha = 0.70f),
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
        // Top Header Bar: Gold Badge + Step Pill + 48dp Close (X) Button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = GlossRedCardBottom.copy(alpha = 0.90f),
              border = BorderStroke(1.3.dp, RoyalGoldBorderBrush),
              shadowElevation = 4.dp,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              ) {
                Icon(
                  imageVector = badgeIcon,
                  contentDescription = null,
                  tint = RoyalGoldBright,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = badgeLabel,
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.ExtraBold,
                      fontSize = 10.5.sp,
                      letterSpacing = 0.6.sp,
                    ),
                  color = RoyalGoldLight,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(50),
              color = Color.White.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, RoyalGoldRich.copy(alpha = 0.65f)),
            ) {
              Text(
                text = stepLabel,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                  ),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          // 48dp touch target Close (X) Button
          Box(
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onDismiss)
                .testTag(closeTestTag),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = CircleShape,
              color = GlossRedCardBottom,
              border = BorderStroke(1.5.dp, RoyalGoldBorderBrush),
              shadowElevation = 6.dp,
              modifier = Modifier.size(34.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = closeDescription,
                  tint = RoyalGoldLight,
                  modifier = Modifier.size(19.dp),
                )
              }
            }
          }
        }

        content()
      }
    }
  }
}

@Composable
private fun RoyalGoldCtaButton(
  text: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = Color.Transparent,
        contentColor = RoyalGoldTextDark,
      ),
    contentPadding = PaddingValues(0.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 50.dp)
        .shadow(
          elevation = 10.dp,
          shape = RoundedCornerShape(50),
          ambientColor = RoyalGoldBright,
          spotColor = RoyalGoldBright,
        )
        .border(1.8.dp, RoyalGoldLight, RoundedCornerShape(50))
        .clip(RoundedCornerShape(50))
        .background(RoyalGoldGlowBrush)
        .testTag(testTag),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
      Text(
        text = text,
        style =
          MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Black,
            letterSpacing = 0.3.sp,
          ),
        color = RoyalGoldTextDark,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.width(6.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = RoyalGoldTextDark,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

// ---------------------------------------------------------------------------
// Popup 1 – Special Offer
// ---------------------------------------------------------------------------
@Composable
fun SpecialOfferPopupDialog(
  state: PnpUiState = PnpUiState(),
  onDismiss: () -> Unit,
) {
  val configuredUsdtRate = USDT_TO_INR_RATE.toInt()
  val configuredCashbackPercent =
    state.cashbackOffers.firstOrNull()?.cashbackPercent ?: CASHBACK_RATE_PERCENT
  val cashbackPercentLabel = String.format(Locale.US, "%.1f%%", configuredCashbackPercent)

  GlossyRedGoldPopupShell(
    rootTestTag = "popup_special_offer",
    badgeIcon = Icons.Default.Star,
    badgeLabel = t("SPECIAL OFFER", "विशेष ऑफ़र"),
    stepLabel = "1 / 3",
    closeTestTag = "popup_special_offer_close_button",
    closeDescription = t("Close Special Offer popup", "विशेष ऑफ़र पॉपअप बंद करें"),
    onDismiss = onDismiss,
  ) {
    Spacer(modifier = Modifier.height(6.dp))

    // Hero Row: Royal Gold Trophy Emblem + Highest Commission App Headline
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RoyalTrophyArtwork(modifier = Modifier.size(width = 96.dp, height = 98.dp))
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = t("Highest Commission App", "सबसे अधिक कमीशन ऐप"),
          style =
            MaterialTheme.typography.headlineSmall.copy(
              fontWeight = FontWeight.Black,
              fontSize = 22.sp,
              lineHeight = 26.sp,
            ),
          color = Color.White,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = GlossRedCardBottom.copy(alpha = 0.90f),
          border = BorderStroke(1.2.dp, RoyalGoldBorderBrush),
        ) {
          Text(
            text = t("PNP PAY • VIP RATES", "PNP PAY • वीआईपी दरें"),
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
              ),
            color = RoyalGoldBright,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Side-by-side Gold-bordered Metric Cards: USDT Price ₹114 & 5.2% INR Cashback
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val sideBySide = maxWidth >= 270.dp
      if (sideBySide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          GoldMetricHighlightCard(
            title = t("USDT Price ₹$configuredUsdtRate", "USDT मूल्य ₹$configuredUsdtRate"),
            headlineValue = "₹$configuredUsdtRate",
            subtitle = t("USDT Rate", "USDT दर"),
            modifier = Modifier.weight(1f),
            iconContent = { GoldTetherEmblem(modifier = Modifier.size(42.dp)) },
          )
          GoldMetricHighlightCard(
            title = t("$cashbackPercentLabel INR Cashback", "$cashbackPercentLabel INR कैशबैक"),
            headlineValue = cashbackPercentLabel,
            subtitle = t("INR Cashback", "INR कैशबैक"),
            modifier = Modifier.weight(1f),
            iconContent = { GoldGrowthCoinsEmblem(modifier = Modifier.size(42.dp)) },
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          GoldMetricHighlightCard(
            title = t("USDT Price ₹$configuredUsdtRate", "USDT मूल्य ₹$configuredUsdtRate"),
            headlineValue = "₹$configuredUsdtRate",
            subtitle = t("USDT Rate", "USDT दर"),
            modifier = Modifier.fillMaxWidth(),
            iconContent = { GoldTetherEmblem(modifier = Modifier.size(40.dp)) },
          )
          GoldMetricHighlightCard(
            title = t("$cashbackPercentLabel INR Cashback", "$cashbackPercentLabel INR कैशबैक"),
            headlineValue = cashbackPercentLabel,
            subtitle = t("INR Cashback", "INR कैशबैक"),
            modifier = Modifier.fillMaxWidth(),
            iconContent = { GoldGrowthCoinsEmblem(modifier = Modifier.size(40.dp)) },
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // USDT Deposit and Withdraw Banner
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = Color.Transparent,
      border = BorderStroke(1.6.dp, RoyalGoldBorderBrush),
      shadowElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(GlossyRedInnerCardBrush)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier =
              Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(TetherGreen)
                .border(1.2.dp, RoyalGoldLight, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.CurrencyExchange,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = t("USDT Deposit and Withdraw", "USDT जमा और निकासी"),
            style =
              MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.ExtraBold,
              ),
            color = RoyalGoldLight,
            textAlign = TextAlign.Center,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = t("BSC (BEP20) • TRON (TRC20) • Instant Verification", "BSC (BEP20) • TRON (TRC20) • त्वरित सत्यापन"),
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.88f),
          textAlign = TextAlign.Center,
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 4-Column Feature Badges: Fast & Secure, Instant Processing, Best Commission, 24/7 Support
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.Top,
    ) {
      GoldFeatureMedallion(
        icon = Icons.Default.Security,
        label = t("Fast &\nSecure", "तेज़ और\nसुरक्षित"),
        modifier = Modifier.weight(1f),
      )
      GoldFeatureMedallion(
        icon = Icons.Default.Bolt,
        label = t("Instant\nProcessing", "त्वरित\nप्रोसेसिंग"),
        modifier = Modifier.weight(1f),
      )
      GoldFeatureMedallion(
        icon = Icons.Default.Star,
        label = t("Best\nCommission", "सर्वश्रेष्ठ\nकमीशन"),
        modifier = Modifier.weight(1f),
      )
      GoldFeatureMedallion(
        icon = Icons.Default.SupportAgent,
        label = t("24/7\nSupport", "24/7\nसहायता"),
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(14.dp))

    RoyalGoldCtaButton(
      text = t("OK, GOT IT", "ठीक है, समझ गया"),
      testTag = "popup_special_offer_ok_button",
      onClick = onDismiss,
    )

    Spacer(modifier = Modifier.height(4.dp))
  }
}

// ---------------------------------------------------------------------------
// Popup 2 – Security
// ---------------------------------------------------------------------------
@Composable
fun SecurityPopupDialog(
  onDismiss: () -> Unit,
) {
  GlossyRedGoldPopupShell(
    rootTestTag = "popup_security",
    badgeIcon = Icons.Default.VerifiedUser,
    badgeLabel = t("SECURITY", "सुरक्षा"),
    stepLabel = "2 / 3",
    closeTestTag = "popup_security_close_button",
    closeDescription = t("Close Security popup", "सुरक्षा पॉपअप बंद करें"),
    onDismiss = onDismiss,
  ) {
    Spacer(modifier = Modifier.height(4.dp))

    // Royal Gold + Crimson Security Shield & Lock Artwork
    RoyalSecurityShieldArtwork(
      modifier = Modifier.size(width = 180.dp, height = 96.dp)
    )

    Spacer(modifier = Modifier.height(8.dp))

    // Headline Banner: Your Money Is 100% Secure
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = Color.Transparent,
      border = BorderStroke(1.8.dp, RoyalGoldBorderBrush),
      shadowElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(GlossyRedInnerCardBrush)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Default.VerifiedUser,
          contentDescription = null,
          tint = RoyalGoldBright,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            buildAnnotatedString {
              withStyle(SpanStyle(color = Color.White)) {
                append(t("Your Money Is ", "आपका पैसा "))
              }
              withStyle(SpanStyle(color = RoyalGoldBright)) {
                append(t("100% Secure", "100% सुरक्षित है"))
              }
            },
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
          textAlign = TextAlign.Center,
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Highlight Card: No Bank Account Freeze
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = Color.Transparent,
      border = BorderStroke(1.8.dp, RoyalGoldBorderBrush),
      shadowElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(
              Brush.horizontalGradient(
                listOf(GlossRedCardBottom, GlossRedTop.copy(alpha = 0.85f), GlossRedCardBottom)
              )
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RoyalGoldHundredSeal(modifier = Modifier.size(width = 72.dp, height = 70.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Box(
          modifier =
            Modifier
              .width(1.5.dp)
              .height(50.dp)
              .background(RoyalGoldRich.copy(alpha = 0.65f))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = t("No Bank Account Freeze", "कोई बैंक खाता फ्रीज़ नहीं"),
            style =
              MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                lineHeight = 22.sp,
              ),
            color = RoyalGoldLight,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = t("Verified payouts & clean P2P settlement", "सत्यापित पेआउट और सुरक्षित निपटान"),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.90f),
            textAlign = TextAlign.Center,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 3 Security Feature Pillars: Encrypted Sign-in, Verified Security, Smooth Transactions
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.Top,
    ) {
      GoldSecurityPillarCard(
        icon = Icons.Default.Lock,
        label = t("Encrypted\nSign-in", "एन्क्रिप्टेड\nसाइन-इन"),
        modifier = Modifier.weight(1f),
      )
      GoldSecurityPillarCard(
        icon = Icons.Default.VerifiedUser,
        label = t("Verified\nSecurity", "सत्यापित\nसुरक्षा"),
        modifier = Modifier.weight(1f),
      )
      GoldSecurityPillarCard(
        icon = Icons.Default.Bolt,
        label = t("Smooth\nTransactions", "सुगम\nलेनदेन"),
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(14.dp))

    RoyalGoldCtaButton(
      text = t("OK, GOT IT", "ठीक है, समझ गया"),
      testTag = "popup_security_ok_button",
      onClick = onDismiss,
    )

    Spacer(modifier = Modifier.height(4.dp))
  }
}

// ---------------------------------------------------------------------------
// Popup 3 – Cashback
// ---------------------------------------------------------------------------
@Composable
fun CashbackPopupDialog(
  state: PnpUiState = PnpUiState(),
  onDismiss: () -> Unit,
  onClaimCashback: () -> Unit = onDismiss,
) {
  val configuredCashbackPercent =
    state.cashbackOffers.firstOrNull()?.cashbackPercent ?: CASHBACK_RATE_PERCENT
  val cashbackText = String.format(Locale.US, "%.1f%%", configuredCashbackPercent)

  GlossyRedGoldPopupShell(
    rootTestTag = "popup_cashback",
    badgeIcon = Icons.Default.LocalOffer,
    badgeLabel = t("CASHBACK", "कैशबैक"),
    stepLabel = "3 / 3",
    closeTestTag = "popup_cashback_close_button",
    closeDescription = t("Close Cashback popup", "कैशबैक पॉपअप बंद करें"),
    onDismiss = onDismiss,
  ) {
    Spacer(modifier = Modifier.height(6.dp))

    // Golden Cashback Emblem + Headline
    RoyalCashbackHeroEmblem(
      cashbackText = cashbackText,
      modifier = Modifier.size(width = 148.dp, height = 78.dp),
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = t("$cashbackText Cashback on Every Deposit", "हर जमा पर $cashbackText कैशबैक"),
      style =
        MaterialTheme.typography.headlineSmall.copy(
          fontWeight = FontWeight.Black,
          fontSize = 21.sp,
          lineHeight = 25.sp,
        ),
      color = Color.White,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(8.dp))

    // Fast Withdraw Highlight Pill
    Surface(
      shape = RoundedCornerShape(50),
      color = GlossRedCardBottom.copy(alpha = 0.92f),
      border = BorderStroke(1.4.dp, RoyalGoldBorderBrush),
      shadowElevation = 4.dp,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Bolt,
          contentDescription = null,
          tint = RoyalGoldBright,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = t("Fast Withdraw", "तेज़ निकासी"),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
          color = RoyalGoldLight,
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Payment Partners Card: Paytm Logo, PhonePe Logo, Google Pay Logo, Navi Logo
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = Color.Transparent,
      border = BorderStroke(1.5.dp, RoyalGoldBorderBrush),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(GlossyRedInnerCardBrush)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = t("SUPPORTED UPI PAYMENT APPS", "समर्थित UPI भुगतान ऐप्स"),
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.6.sp,
              fontSize = 10.sp,
            ),
          color = RoyalGoldLight,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PopupPaymentPartnerTile(
            label = "Paytm",
            testTag = "popup_cashback_logo_paytm",
            modifier = Modifier.weight(1f),
          ) {
            PaytmBrandLogo(modifier = Modifier.size(34.dp))
          }
          PopupPaymentPartnerTile(
            label = "PhonePe",
            testTag = "popup_cashback_logo_phonepe",
            modifier = Modifier.weight(1f),
          ) {
            PhonePeBrandLogo(modifier = Modifier.size(34.dp))
          }
          PopupPaymentPartnerTile(
            label = "Google Pay",
            testTag = "popup_cashback_logo_gpay",
            modifier = Modifier.weight(1f),
          ) {
            GooglePayBrandLogo(modifier = Modifier.size(34.dp))
          }
          PopupPaymentPartnerTile(
            label = "Navi",
            testTag = "popup_cashback_logo_navi",
            modifier = Modifier.weight(1f),
          ) {
            NaviBrandLogo(modifier = Modifier.size(34.dp))
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Cashback Terms & Conditions Card
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = Color.Transparent,
      border = BorderStroke(1.2.dp, RoyalGoldRich.copy(alpha = 0.85f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(GlossRedCardBottom.copy(alpha = 0.88f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Description,
            contentDescription = null,
            tint = RoyalGoldBright,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = t("Cashback Terms & Conditions", "कैशबैक नियम और शर्तें"),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = RoyalGoldLight,
          )
        }
        Text(
          text =
            t(
              "• $cashbackText cashback applies on eligible verified deposits.\n• Rewards credit automatically after payment confirmation.\n• Fast withdraw available on settled cashback balance.",
              "• योग्य सत्यापित जमा पर $cashbackText कैशबैक लागू होता है।\n• भुगतान पुष्टि के बाद इनाम स्वतः क्रेडिट होता है।\n• निपटाए गए कैशबैक बैलेंस पर तेज़ निकासी उपलब्ध है।",
            ),
          style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
          color = Color.White.copy(alpha = 0.90f),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Primary Royal Gold CTA Button: Claim Cashback Now
    RoyalGoldCtaButton(
      text = t("Claim Cashback Now", "अभी कैशबैक क्लेम करें"),
      testTag = "popup_cashback_claim_button",
      onClick = onClaimCashback,
    )

    Spacer(modifier = Modifier.height(4.dp))
  }
}

// ---------------------------------------------------------------------------
// Reusable Cards, Medallions & Authentic Payment Logos
// ---------------------------------------------------------------------------
@Composable
private fun GoldMetricHighlightCard(
  title: String,
  headlineValue: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  iconContent: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = Color.Transparent,
    border = BorderStroke(1.6.dp, RoyalGoldBorderBrush),
    shadowElevation = 5.dp,
    modifier = modifier,
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(GlossyRedInnerCardBrush)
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
              fontSize = 9.5.sp,
            ),
          color = RoyalGoldLight,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = headlineValue,
          style =
            MaterialTheme.typography.headlineSmall.copy(
              fontWeight = FontWeight.Black,
              fontSize = 23.sp,
            ),
          color = Color.White,
          maxLines = 1,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
          color = RoyalGoldBright,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun GoldFeatureMedallion(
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
          .size(36.dp)
          .shadow(4.dp, CircleShape, ambientColor = RoyalGoldBright, spotColor = RoyalGoldBright)
          .clip(CircleShape)
          .background(Brush.verticalGradient(listOf(GlossRedTop, GlossRedCardBottom)))
          .border(1.5.dp, RoyalGoldBorderBrush, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = RoyalGoldLight,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.height(5.dp))
    Text(
      text = label,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 9.5.sp,
          lineHeight = 11.5.sp,
        ),
      color = Color.White,
      textAlign = TextAlign.Center,
      maxLines = 2,
    )
  }
}

@Composable
private fun GoldSecurityPillarCard(
  icon: ImageVector,
  label: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color.Transparent,
    border = BorderStroke(1.2.dp, RoyalGoldRich.copy(alpha = 0.85f)),
    modifier = modifier,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(GlossRedCardBottom.copy(alpha = 0.86f))
          .padding(horizontal = 6.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(GlossRedBright, GlossRedDeep)))
            .border(1.4.dp, RoyalGoldBorderBrush, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = RoyalGoldLight,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = label,
        style =
          MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            lineHeight = 12.sp,
          ),
        color = Color.White,
        textAlign = TextAlign.Center,
        maxLines = 2,
      )
    }
  }
}

@Composable
private fun PopupPaymentPartnerTile(
  label: String,
  testTag: String,
  modifier: Modifier = Modifier,
  logoContent: @Composable () -> Unit,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .background(Color.White.copy(alpha = 0.08f))
        .border(1.dp, RoyalGoldRich.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
        .padding(vertical = 8.dp, horizontal = 4.dp)
        .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      shape = CircleShape,
      color = Color.White,
      border = BorderStroke(1.4.dp, RoyalGoldBorderBrush),
      shadowElevation = 3.dp,
      modifier = Modifier.size(40.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        logoContent()
      }
    }
    Spacer(modifier = Modifier.height(5.dp))
    Text(
      text = label,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
        ),
      color = Color.White,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun PaytmBrandLogo(modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(Color.White)
        .semantics { contentDescription = "Paytm Logo" },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text =
        buildAnnotatedString {
          withStyle(SpanStyle(color = Color(0xFF002970), fontWeight = FontWeight.Black)) {
            append("pay")
          }
          withStyle(SpanStyle(color = Color(0xFF00BAF2), fontWeight = FontWeight.Black)) {
            append("tm")
          }
        },
      fontSize = 8.5.sp,
      maxLines = 1,
    )
  }
}

@Composable
private fun PhonePeBrandLogo(modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(Color(0xFF5F259F))
        .semantics { contentDescription = "PhonePe Logo" },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "पे",
      color = Color.White,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 16.sp,
    )
  }
}

@Composable
private fun GooglePayBrandLogo(modifier: Modifier = Modifier) {
  Canvas(
    modifier =
      modifier
        .padding(4.dp)
        .semantics { contentDescription = "Google Pay Logo" }
  ) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.22f
    drawArc(
      color = Color(0xFF4285F4),
      startAngle = -35f,
      sweepAngle = 115f,
      useCenter = false,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
    drawArc(
      color = Color(0xFF34A853),
      startAngle = 80f,
      sweepAngle = 95f,
      useCenter = false,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
    drawArc(
      color = Color(0xFFFBBC05),
      startAngle = 175f,
      sweepAngle = 70f,
      useCenter = false,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
    drawArc(
      color = Color(0xFFEA4335),
      startAngle = 245f,
      sweepAngle = 80f,
      useCenter = false,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
    drawLine(
      color = Color(0xFF4285F4),
      start = Offset(w * 0.52f, h * 0.50f),
      end = Offset(w * 0.90f, h * 0.50f),
      strokeWidth = stroke * 0.85f,
      cap = StrokeCap.Round,
    )
  }
}

@Composable
private fun NaviBrandLogo(modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(Color(0xFF1E293B))
        .semantics { contentDescription = "Navi Logo" },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "N",
      color = Color(0xFF22C55E),
      fontWeight = FontWeight.Black,
      fontSize = 17.sp,
    )
  }
}

// ---------------------------------------------------------------------------
// Custom Canvas Hero Emblems (Royal Gold + Glossy Red)
// ---------------------------------------------------------------------------
@Composable
private fun RoyalTrophyArtwork(modifier: Modifier = Modifier) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * 0.5f

      // Golden pedestal
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(RoyalGoldDark, GlossRedCardBottom)),
        topLeft = Offset(size.width * 0.22f, size.height * 0.79f),
        size = Size(size.width * 0.56f, size.height * 0.13f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
      )
      drawRoundRect(
        brush = RoyalGoldBorderBrush,
        topLeft = Offset(size.width * 0.28f, size.height * 0.72f),
        size = Size(size.width * 0.44f, size.height * 0.08f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
      )

      // Handles
      drawArc(
        brush = RoyalGoldBorderBrush,
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(size.width * 0.12f, size.height * 0.24f),
        size = Size(size.width * 0.20f, size.height * 0.28f),
        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
      )
      drawArc(
        brush = RoyalGoldBorderBrush,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(size.width * 0.68f, size.height * 0.24f),
        size = Size(size.width * 0.20f, size.height * 0.28f),
        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
      )

      // Stem
      drawRect(
        brush = RoyalGoldBorderBrush,
        topLeft = Offset(cx - 5.dp.toPx(), size.height * 0.59f),
        size = Size(10.dp.toPx(), size.height * 0.14f),
      )

      // Glossy gold & crimson cup
      val bowlPath =
        Path().apply {
          moveTo(size.width * 0.22f, size.height * 0.21f)
          lineTo(size.width * 0.78f, size.height * 0.21f)
          quadraticTo(size.width * 0.76f, size.height * 0.57f, cx, size.height * 0.63f)
          quadraticTo(size.width * 0.24f, size.height * 0.57f, size.width * 0.22f, size.height * 0.21f)
          close()
        }
      drawPath(
        path = bowlPath,
        brush = Brush.verticalGradient(listOf(RoyalGoldBright, RoyalGoldRich, GlossRedTop)),
      )
      drawPath(
        path = bowlPath,
        color = RoyalGoldLight,
        style = Stroke(width = 1.8.dp.toPx()),
      )

      // Royal crown on top
      val crownPath =
        Path().apply {
          moveTo(cx - 13.dp.toPx(), size.height * 0.18f)
          lineTo(cx - 15.dp.toPx(), size.height * 0.07f)
          lineTo(cx - 5.dp.toPx(), size.height * 0.13f)
          lineTo(cx, size.height * 0.04f)
          lineTo(cx + 5.dp.toPx(), size.height * 0.13f)
          lineTo(cx + 15.dp.toPx(), size.height * 0.07f)
          lineTo(cx + 13.dp.toPx(), size.height * 0.18f)
          close()
        }
      drawPath(crownPath, brush = RoyalGoldBorderBrush)
    }
    Text(
      text = "PNP\nPay",
      style =
        MaterialTheme.typography.labelMedium.copy(
          fontWeight = FontWeight.Black,
          fontStyle = FontStyle.Italic,
          lineHeight = 12.sp,
          fontSize = 11.5.sp,
        ),
      color = RoyalGoldTextDark,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(bottom = 12.dp),
    )
  }
}

@Composable
private fun RoyalSecurityShieldArtwork(modifier: Modifier = Modifier) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * 0.48f
      val cy = size.height * 0.50f

      // Radial Royal Gold glow halo
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(RoyalGoldBright.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(cx, cy),
            radius = size.height * 0.56f,
          ),
        radius = size.height * 0.56f,
        center = Offset(cx, cy),
      )

      // Royal Gold orbital ring
      drawOval(
        brush = RoyalGoldBorderBrush,
        topLeft = Offset(size.width * 0.12f, size.height * 0.22f),
        size = Size(size.width * 0.76f, size.height * 0.56f),
        style = Stroke(width = 3.dp.toPx()),
      )

      // Shield body
      val shieldW = size.height * 0.70f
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
        brush = Brush.verticalGradient(listOf(GlossRedBright, GlossRedTop, GlossRedCardBottom)),
      )
      drawPath(
        path = shieldPath,
        brush = RoyalGoldBorderBrush,
        style = Stroke(width = 3.8.dp.toPx(), join = StrokeJoin.Round),
      )

      // Crisp white checkmark
      val checkPath =
        Path().apply {
          moveTo(cx - shieldW * 0.20f, cy - shieldH * 0.01f)
          lineTo(cx - shieldW * 0.04f, cy + shieldH * 0.14f)
          lineTo(cx + shieldW * 0.22f, cy - shieldH * 0.15f)
        }
      drawPath(
        path = checkPath,
        color = Color.White,
        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      // Royal Gold padlock anchored on bottom-right
      val lockX = cx + shieldW * 0.34f
      val lockY = cy + shieldH * 0.15f
      val lockW = shieldW * 0.44f
      val lockH = shieldH * 0.34f
      drawArc(
        brush = RoyalGoldBorderBrush,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(lockX - lockW * 0.28f, lockY - lockH * 0.62f),
        size = Size(lockW * 0.56f, lockH * 0.85f),
        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
      )
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(RoyalGoldBright, RoyalGoldRich)),
        topLeft = Offset(lockX - lockW * 0.5f, lockY - lockH * 0.15f),
        size = Size(lockW, lockH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
      )
      drawRoundRect(
        color = RoyalGoldLight,
        topLeft = Offset(lockX - lockW * 0.5f, lockY - lockH * 0.15f),
        size = Size(lockW, lockH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.4.dp.toPx()),
      )
      drawCircle(color = GlossRedCardBottom, radius = 2.6.dp.toPx(), center = Offset(lockX, lockY + lockH * 0.28f))
      drawLine(
        color = GlossRedCardBottom,
        start = Offset(lockX, lockY + lockH * 0.30f),
        end = Offset(lockX, lockY + lockH * 0.56f),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }
  }
}

@Composable
private fun RoyalGoldHundredSeal(modifier: Modifier = Modifier) {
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
        brush = Brush.verticalGradient(listOf(GlossRedCardTop, GlossRedCardBottom)),
      )
      drawPath(
        path = path,
        brush = RoyalGoldBorderBrush,
        style = Stroke(width = 2.8.dp.toPx(), join = StrokeJoin.Round),
      )
    }
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = "100%",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, fontSize = 17.sp),
        color = RoyalGoldBright,
        lineHeight = 18.sp,
      )
      Text(
        text = t("SECURE", "सुरक्षित"),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.5.sp),
        color = Color.White,
        lineHeight = 10.sp,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(3) {
          Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = RoyalGoldBright,
            modifier = Modifier.size(9.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun RoyalCashbackHeroEmblem(
  cashbackText: String,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * 0.5f
      val cy = size.height * 0.5f
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(RoyalGoldBright.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(cx, cy),
            radius = size.width * 0.45f,
          ),
        radius = size.width * 0.45f,
        center = Offset(cx, cy),
      )
      drawCircle(
        brush = Brush.verticalGradient(listOf(RoyalGoldBright, RoyalGoldRich, RoyalGoldDark)),
        radius = size.height * 0.44f,
        center = Offset(cx, cy),
      )
      drawCircle(
        color = RoyalGoldLight,
        radius = size.height * 0.44f,
        center = Offset(cx, cy),
        style = Stroke(width = 2.4.dp.toPx()),
      )
      drawCircle(
        color = GlossRedCardBottom,
        radius = size.height * 0.35f,
        center = Offset(cx, cy),
      )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = cashbackText,
        style =
          MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
          ),
        color = RoyalGoldBright,
      )
      Text(
        text = t("CASHBACK", "कैशबैक"),
        style =
          MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            fontSize = 8.sp,
          ),
        color = Color.White,
      )
    }
  }
}

@Composable
private fun GoldTetherEmblem(modifier: Modifier = Modifier) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val r = size.minDimension * 0.40f
      val center = Offset(size.width * 0.5f, size.height * 0.56f)
      drawCircle(
        brush = Brush.verticalGradient(listOf(Color(0xFF34D399), TetherGreen, TetherGreenDark)),
        radius = r,
        center = center,
      )
      drawCircle(
        brush = RoyalGoldBorderBrush,
        radius = r,
        center = center,
        style = Stroke(width = 2.dp.toPx()),
      )
      val crown =
        Path().apply {
          moveTo(center.x - 8.dp.toPx(), center.y - r + 1.dp.toPx())
          lineTo(center.x - 9.dp.toPx(), center.y - r - 6.dp.toPx())
          lineTo(center.x - 3.dp.toPx(), center.y - r - 2.dp.toPx())
          lineTo(center.x, center.y - r - 8.dp.toPx())
          lineTo(center.x + 3.dp.toPx(), center.y - r - 2.dp.toPx())
          lineTo(center.x + 9.dp.toPx(), center.y - r - 6.dp.toPx())
          lineTo(center.x + 8.dp.toPx(), center.y - r + 1.dp.toPx())
          close()
        }
      drawPath(crown, brush = RoyalGoldBorderBrush)
    }
    Text(
      text = "₮",
      color = Color.White,
      fontSize = 18.sp,
      fontWeight = FontWeight.ExtraBold,
      modifier = Modifier.padding(top = 5.dp),
    )
  }
}

@Composable
private fun GoldGrowthCoinsEmblem(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val arrow =
      Path().apply {
        moveTo(size.width * 0.14f, size.height * 0.60f)
        lineTo(size.width * 0.36f, size.height * 0.40f)
        lineTo(size.width * 0.54f, size.height * 0.46f)
        lineTo(size.width * 0.84f, size.height * 0.18f)
      }
    drawPath(
      path = arrow,
      color = RoyalGoldBright,
      style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawLine(
      color = RoyalGoldBright,
      start = Offset(size.width * 0.84f, size.height * 0.18f),
      end = Offset(size.width * 0.68f, size.height * 0.20f),
      strokeWidth = 2.8.dp.toPx(),
      cap = StrokeCap.Round,
    )
    drawLine(
      color = RoyalGoldBright,
      start = Offset(size.width * 0.84f, size.height * 0.18f),
      end = Offset(size.width * 0.82f, size.height * 0.34f),
      strokeWidth = 2.8.dp.toPx(),
      cap = StrokeCap.Round,
    )
    repeat(3) { idx ->
      val topY = size.height * (0.76f - idx * 0.08f)
      drawOval(
        brush = RoyalGoldBorderBrush,
        topLeft = Offset(size.width * 0.18f, topY),
        size = Size(size.width * 0.30f, 6.5.dp.toPx()),
      )
    }
    repeat(4) { idx ->
      val topY = size.height * (0.78f - idx * 0.08f)
      drawOval(
        brush = RoyalGoldBorderBrush,
        topLeft = Offset(size.width * 0.52f, topY),
        size = Size(size.width * 0.34f, 6.5.dp.toPx()),
      )
    }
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

// ---------------------------------------------------------------------------
// OrderScreen In-Order Security Reminder Dialog (Preserved)
// ---------------------------------------------------------------------------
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
      border = BorderStroke(1.5.dp, RedBorder),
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
                  listOf(LightPink, LightRedBackground)
                )
              )
              .border(1.5.dp, RedPremium, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.VerifiedUser,
            contentDescription = t("Your Money Is Safe", "आपका पैसा सुरक्षित है"),
            tint = RedPremium,
            modifier = Modifier.size(32.dp),
          )
        }

        Text(
          text = t("Your Money Is Safe", "आपका पैसा सुरक्षित है"),
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = PrimaryTextDark,
          textAlign = TextAlign.Center,
        )

        Text(
          text =
            t(
              "Your funds and transaction records are protected. Please verify your payment details and keep your transaction receipt safe.",
              "आपकी धनराशि और लेनदेन रिकॉर्ड सुरक्षित हैं। कृपया अपने भुगतान विवरण सत्यापित करें और अपनी लेनदेन रसीद सुरक्षित रखें।",
            ),
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
          color = SecondaryTextGray,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(24.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color.Transparent,
              contentColor = Color.White,
            ),
          contentPadding = PaddingValues(0.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(24.dp))
              .background(Brush.horizontalGradient(listOf(RedGradStart, RedGradEnd)))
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
