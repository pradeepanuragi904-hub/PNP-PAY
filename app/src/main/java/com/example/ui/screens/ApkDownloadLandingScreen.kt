package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.PnpUiState
import com.example.model.USDT_TO_INR_RATE
import java.util.Locale

private val NavyMidnight = Color(0xFF030B1E)
private val NavyDeep = Color(0xFF071638)
private val RoyalBlueMid = Color(0xFF0E2C75)
private val RoyalBlueBright = Color(0xFF2563EB)
private val CyanGlow = Color(0xFF38BDF8)

private val GoldShimmer = Color(0xFFFFF5B8)
private val GoldVibrant = Color(0xFFFACC15)
private val GoldAmber = Color(0xFFEAB308)
private val GoldBronze = Color(0xFFB45309)

private val GoldRim =
  Brush.linearGradient(listOf(GoldShimmer, GoldVibrant, GoldAmber, GoldBronze))
private val GoldButtonBrush =
  Brush.verticalGradient(listOf(GoldShimmer, GoldVibrant, Color(0xFFF59E0B), GoldAmber))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApkDownloadLandingScreen(
  state: PnpUiState,
  onDownloadApk: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val usdtRateInt = USDT_TO_INR_RATE.toInt()
  val cashbackRate =
    state.cashbackOffers.firstOrNull()?.cashbackPercent ?: CASHBACK_RATE_PERCENT
  val cashbackNumber = String.format(Locale.US, "%.1f", cashbackRate)

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            0.0f to NavyMidnight,
            0.28f to NavyDeep,
            0.62f to Color(0xFF0A215A),
            1.0f to NavyMidnight,
          )
        )
        .testTag("apk_download_landing_screen"),
  ) {
    // Subtle glowing royal-blue background flares & horizon skyline accents
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(RoyalBlueBright.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(size.width * 0.78f, size.height * 0.22f),
            radius = size.width * 0.55f,
          ),
        radius = size.width * 0.55f,
        center = Offset(size.width * 0.78f, size.height * 0.22f),
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(CyanGlow.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(size.width * 0.22f, size.height * 0.58f),
            radius = size.width * 0.50f,
          ),
        radius = size.width * 0.50f,
        center = Offset(size.width * 0.22f, size.height * 0.58f),
      )
      drawLine(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, GoldVibrant.copy(alpha = 0.45f), Color.Transparent)),
        start = Offset(0f, size.height * 0.44f),
        end = Offset(size.width, size.height * 0.44f),
        strokeWidth = 1.5.dp.toPx(),
      )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val wideLayout = maxWidth >= 560.dp
      val wideRatesRow = maxWidth >= 340.dp

      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Top Navigation & Brand Header
        LandingTopBar(
          onBack = onBack,
          onDownloadApk = onDownloadApk,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Hero Section (2-column on wider screens, cleanly stacked on phones)
        if (wideLayout) {
          Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            HeroCopyAndChecklist(modifier = Modifier.weight(1.05f))
            Smartphone3DShowcase(
              modifier = Modifier.weight(0.95f).height(260.dp),
            )
          }
        } else {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            HeroCopyAndChecklist(modifier = Modifier.fillMaxWidth())
            Smartphone3DShowcase(
              modifier = Modifier.fillMaxWidth().height(236.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Rate Highlight Cards: Cashback ₹5.2 INR & 1 USDT = ₹114 INR
        if (wideRatesRow) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CashbackHighlightCard(
              cashbackNumber = cashbackNumber,
              modifier = Modifier.weight(1f),
            )
            UsdtRateHighlightCard(
              usdtRateInt = usdtRateInt,
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CashbackHighlightCard(
              cashbackNumber = cashbackNumber,
              modifier = Modifier.fillMaxWidth(),
            )
            UsdtRateHighlightCard(
              usdtRateInt = usdtRateInt,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Why Choose PNP PAY? Section Title
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, GoldVibrant)))
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Why Choose PNP PAY?",
            style =
              MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
              ),
            color = GoldShimmer,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(Brush.horizontalGradient(listOf(GoldVibrant, Color.Transparent)))
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 5 Security & Rewards Tiles
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          maxItemsInEachRow = if (wideLayout) 5 else 3,
        ) {
          FeatureTile(
            icon = Icons.Default.VerifiedUser,
            title = "Trusted\nProtection",
            modifier = Modifier.widthIn(min = 96.dp),
          )
          FeatureTile(
            icon = Icons.Default.Bolt,
            title = "Instant\nTransactions",
            modifier = Modifier.widthIn(min = 96.dp),
          )
          FeatureTile(
            icon = Icons.Default.CardGiftcard,
            title = "Massive\nRewards",
            modifier = Modifier.widthIn(min = 96.dp),
          )
          FeatureTile(
            icon = Icons.Default.Groups,
            title = "Quick\nExperience",
            modifier = Modifier.widthIn(min = 96.dp),
          )
          FeatureTile(
            icon = Icons.Default.SupportAgent,
            title = "24/7\nSupport",
            modifier = Modifier.widthIn(min = 96.dp),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Recharge Rebate Banner + Large Golden DOWNLOAD APK CTA
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color.Transparent,
          border = BorderStroke(1.5.dp, GoldRim),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  Brush.verticalGradient(listOf(Color(0xFF0A2056), Color(0xFF061335)))
                )
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier =
                  Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(RoyalBlueBright, RoyalBlueMid)))
                    .border(1.2.dp, GoldVibrant, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.CardGiftcard,
                  contentDescription = "Recharge Rebate",
                  tint = GoldVibrant,
                  modifier = Modifier.size(26.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "Recharge Rebate",
                    style =
                      MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                      ),
                    color = GoldShimmer,
                  )
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFDC2626),
                  ) {
                    Text(
                      text = "100% VERIFIED",
                      style =
                        MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.ExtraBold,
                          fontSize = 9.sp,
                        ),
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text = "Recharge More, Get More Benefits",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.88f),
                )
              }
            }

            // Large Golden DOWNLOAD APK Button
            Button(
              onClick = onDownloadApk,
              shape = RoundedCornerShape(50),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = Color.Transparent,
                  contentColor = NavyMidnight,
                ),
              contentPadding = PaddingValues(0.dp),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .clip(RoundedCornerShape(50))
                  .border(2.dp, GoldShimmer, RoundedCornerShape(50))
                  .background(GoldButtonBrush)
                  .testTag("apk_download_cta_button"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Download,
                  contentDescription = "Download APK",
                  tint = NavyMidnight,
                  modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "DOWNLOAD APK",
                  style =
                    MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Black,
                      letterSpacing = 0.6.sp,
                    ),
                  color = NavyMidnight,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = null,
                  tint = NavyMidnight,
                  modifier = Modifier.size(24.dp),
                )
              }
            }

            Text(
              text = "Latest Version : v${BuildConfig.VERSION_NAME}  |  Signed Official Release APK",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = GoldShimmer.copy(alpha = 0.9f),
              textAlign = TextAlign.Center,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Bottom Trust Bar
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFF071638),
          border = BorderStroke(1.dp, GoldVibrant.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TrustPill(Icons.Default.Security, "100% Secure\n& Reliable", Color(0xFF4ADE80), Modifier.weight(1f))
            TrustPill(Icons.Default.RocketLaunch, "Fast & Stable\nPerformance", CyanGlow, Modifier.weight(1f))
            TrustPill(Icons.Default.Public, "Official\nPlatform", GoldVibrant, Modifier.weight(1f))
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = "© 2026 PNP PAY. All Rights Reserved.",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.65f),
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun LandingTopBar(
  onBack: () -> Unit,
  onDownloadApk: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().testTag("apk_download_header"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    IconButton(
      onClick = onBack,
      modifier =
        Modifier
          .minimumInteractiveComponentSize()
          .size(48.dp)
          .clip(CircleShape)
          .background(Color(0xFF0E255C))
          .border(1.2.dp, GoldVibrant.copy(alpha = 0.7f), CircleShape)
          .testTag("apk_download_back_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = "Back",
        tint = Color.White,
      )
    }

    CrownedLogoMark(modifier = Modifier.size(38.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = buildAnnotatedString {
          withStyle(SpanStyle(color = Color.White)) { append("PNP ") }
          withStyle(SpanStyle(color = GoldVibrant)) { append("PAY") }
        },
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic),
        maxLines = 1,
      )
      Text(
        text = "Official APK Download",
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFFBFDBFE),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Surface(
      shape = RoundedCornerShape(50),
      color = Color.Transparent,
      border = BorderStroke(1.2.dp, GoldShimmer),
      modifier =
        Modifier
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(50))
          .background(GoldButtonBrush)
          .clickable(onClick = onDownloadApk)
          .testTag("apk_download_header_cta"),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Download,
          contentDescription = "Download APK",
          tint = NavyMidnight,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Download APK",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
          color = NavyMidnight,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun HeroCopyAndChecklist(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "Welcome to PNP PAY",
      style =
        MaterialTheme.typography.headlineSmall.copy(
          fontWeight = FontWeight.Black,
          fontStyle = FontStyle.Italic,
        ),
      color = GoldShimmer,
      modifier = Modifier.testTag("apk_download_welcome_title"),
    )

    Text(
      text = "Your Money. Your Rewards. Your Future.",
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = GoldVibrant,
    )

    Surface(
      shape = RoundedCornerShape(50),
      color = Color(0xFF0A2056),
      border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.7f)),
    ) {
      Text(
        text = "Trusted Earning & Payment Platform",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }

    Spacer(modifier = Modifier.height(2.dp))

    val features =
      listOf(
        "Easy & Secure Experience",
        "Super-Fast Withdrawal",
        "Exciting Rewards",
        "Refer & Earn More",
        "24/7 Customer Support",
      )
    features.forEach { item ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(20.dp)
              .clip(CircleShape)
              .background(GoldVibrant),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = NavyMidnight,
            modifier = Modifier.size(13.dp),
          )
        }
        Text(
          text = item,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White,
        )
      }
    }
  }
}

@Composable
private fun Smartphone3DShowcase(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.testTag("apk_download_3d_phone"),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * 0.50f
      val cy = size.height * 0.48f
      val globeRadius = size.height * 0.40f

      // Glowing Royal Blue Globe backdrop
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0xFF1D4ED8), Color(0xFF0B256B), Color.Transparent),
            center = Offset(cx, cy),
            radius = globeRadius * 1.35f,
          ),
        radius = globeRadius * 1.35f,
        center = Offset(cx, cy),
      )
      drawCircle(
        color = CyanGlow.copy(alpha = 0.28f),
        radius = globeRadius,
        center = Offset(cx, cy),
        style = Stroke(width = 1.5.dp.toPx()),
      )
      drawOval(
        color = CyanGlow.copy(alpha = 0.22f),
        topLeft = Offset(cx - globeRadius * 0.92f, cy - globeRadius * 0.38f),
        size = Size(globeRadius * 1.84f, globeRadius * 0.76f),
        style = Stroke(width = 1.dp.toPx()),
      )

      // Tilted 3D Smartphone Frame (Metallic Gold Bezel + Midnight Screen)
      val phoneW = size.height * 0.50f
      val phoneH = size.height * 0.80f
      val phoneLeft = cx - phoneW * 0.50f
      val phoneTop = cy - phoneH * 0.50f

      rotate(degrees = 10f, pivot = Offset(cx, cy)) {
        // 3D depth rim
        drawRoundRect(
          brush = GoldRim,
          topLeft = Offset(phoneLeft - 4.dp.toPx(), phoneTop + 3.dp.toPx()),
          size = Size(phoneW + 8.dp.toPx(), phoneH + 4.dp.toPx()),
          cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
        )
        // Phone inner dark royal blue screen
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(Color(0xFF0A2A7E), Color(0xFF051238), Color(0xFF030A22))),
          topLeft = Offset(phoneLeft + 3.dp.toPx(), phoneTop + 5.dp.toPx()),
          size = Size(phoneW - 6.dp.toPx(), phoneH - 10.dp.toPx()),
          cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
        )
        // Crowned Emblem inside screen
        drawGoldCrown(
          centerTop = Offset(cx, phoneTop + phoneH * 0.16f),
          width = phoneW * 0.34f,
          height = phoneH * 0.09f,
        )
        drawCircle(
          brush = GoldRim,
          radius = phoneW * 0.16f,
          center = Offset(cx, phoneTop + phoneH * 0.33f),
          style = Stroke(width = 2.5.dp.toPx()),
        )
        // Ascending gold bar chart inside screen
        val barHeights = listOf(0.08f, 0.12f, 0.16f, 0.21f, 0.27f)
        val startBarX = phoneLeft + phoneW * 0.18f
        val barW = phoneW * 0.10f
        val gap = phoneW * 0.035f
        val baselineY = phoneTop + phoneH * 0.84f
        barHeights.forEachIndexed { idx, frac ->
          val h = phoneH * frac
          drawRoundRect(
            brush = Brush.verticalGradient(listOf(GoldShimmer, GoldVibrant, GoldBronze)),
            topLeft = Offset(startBarX + idx * (barW + gap), baselineY - h),
            size = Size(barW, h),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
          )
        }
        // Upward growth arrow
        val arrowPath =
          Path().apply {
            moveTo(startBarX, baselineY - phoneH * 0.11f)
            lineTo(startBarX + phoneW * 0.62f, baselineY - phoneH * 0.32f)
          }
        drawPath(
          path = arrowPath,
          color = GoldShimmer,
          style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
        )
      }

      // Orbiting Golden Ring Swoosh
      drawArc(
        brush = GoldRim,
        startAngle = 15f,
        sweepAngle = 155f,
        useCenter = false,
        topLeft = Offset(cx - phoneW * 0.92f, cy - phoneH * 0.14f),
        size = Size(phoneW * 1.84f, phoneH * 0.42f),
        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
      )

      // Floating Golden Rupee Coins
      drawFloatingRupeeCoin(Offset(cx - phoneW * 0.78f, cy - phoneH * 0.10f), 16.dp.toPx())
      drawFloatingRupeeCoin(Offset(cx + phoneW * 0.82f, cy - phoneH * 0.24f), 14.dp.toPx())
      drawFloatingRupeeCoin(Offset(cx - phoneW * 0.56f, cy - phoneH * 0.36f), 12.dp.toPx())
    }

    // "PNP PAY" centered label overlay inside phone
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(bottom = 16.dp),
    ) {
      Text(
        text = "PNP PAY",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic),
        color = Color.White,
      )
      Text(
        text = "Earn • Play • Withdraw",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
        color = GoldShimmer,
      )
    }

    // Bottom-Right 100% SAFE & SECURE Seal
    Surface(
      shape = CircleShape,
      color = Color(0xFF0A1D4E),
      border = BorderStroke(2.dp, GoldVibrant),
      modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "100%",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
          color = GoldVibrant,
        )
        Text(
          text = "SAFE &\nSECURE",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 8.sp, lineHeight = 9.sp),
          color = Color.White,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun CashbackHighlightCard(
  cashbackNumber: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color.Transparent,
    border = BorderStroke(1.8.dp, GoldRim),
    modifier = modifier.testTag("apk_download_cashback_card"),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Brush.verticalGradient(listOf(Color(0xFF064E3B), Color(0xFF022C22))))
          .padding(horizontal = 10.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = "CASHBACK RATE",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = Color.White,
      )
      Text(
        text = "₹$cashbackNumber",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
        color = Color(0xFF86EFAC),
      )
      Text(
        text = "Cashback ₹$cashbackNumber INR",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
        textAlign = TextAlign.Center,
      )
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = GoldVibrant,
      ) {
        Text(
          text = "Earn More, Every Task",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
          color = NavyMidnight,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun UsdtRateHighlightCard(
  usdtRateInt: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color.Transparent,
    border = BorderStroke(1.8.dp, GoldRim),
    modifier = modifier.testTag("apk_download_usdt_card"),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Brush.verticalGradient(listOf(Color(0xFF172554), Color(0xFF0B1538))))
          .padding(horizontal = 10.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = "USDT RATE",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = Color.White,
      )
      Text(
        text = "₹$usdtRateInt",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
        color = GoldVibrant,
      )
      Text(
        text = "1 USDT = ₹$usdtRateInt INR",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
        textAlign = TextAlign.Center,
      )
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = GoldVibrant,
      ) {
        Text(
          text = "Trade Smarter, Earn Bigger",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
          color = NavyMidnight,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun FeatureTile(
  icon: ImageVector,
  title: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFF0A2056),
    border = BorderStroke(1.2.dp, CyanGlow.copy(alpha = 0.65f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xFF112D75))
            .border(1.dp, GoldVibrant, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = GoldVibrant,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, lineHeight = 13.sp),
        color = Color.White,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun TrustPill(
  icon: ImageVector,
  label: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(16.dp),
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
      color = Color.White,
    )
  }
}

@Composable
private fun CrownedLogoMark(modifier: Modifier = Modifier) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawGoldCrown(
        centerTop = Offset(size.width * 0.5f, 1.dp.toPx()),
        width = size.width * 0.58f,
        height = size.height * 0.24f,
      )
      drawCircle(
        brush = Brush.verticalGradient(listOf(RoyalBlueBright, RoyalBlueMid)),
        radius = size.width * 0.38f,
        center = Offset(size.width * 0.5f, size.height * 0.62f),
      )
      drawCircle(
        brush = GoldRim,
        radius = size.width * 0.38f,
        center = Offset(size.width * 0.5f, size.height * 0.62f),
        style = Stroke(width = 1.8.dp.toPx()),
      )
    }
    Text(
      text = "P",
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic),
      color = GoldShimmer,
      modifier = Modifier.padding(top = 8.dp),
    )
  }
}

private fun DrawScope.drawGoldCrown(
  centerTop: Offset,
  width: Float,
  height: Float,
) {
  val path =
    Path().apply {
      moveTo(centerTop.x - width * 0.45f, centerTop.y + height)
      lineTo(centerTop.x - width * 0.50f, centerTop.y + height * 0.25f)
      lineTo(centerTop.x - width * 0.20f, centerTop.y + height * 0.58f)
      lineTo(centerTop.x, centerTop.y)
      lineTo(centerTop.x + width * 0.20f, centerTop.y + height * 0.58f)
      lineTo(centerTop.x + width * 0.50f, centerTop.y + height * 0.25f)
      lineTo(centerTop.x + width * 0.45f, centerTop.y + height)
      close()
    }
  drawPath(path = path, brush = GoldRim)
  drawPath(path = path, color = GoldBronze, style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawFloatingRupeeCoin(
  center: Offset,
  radius: Float,
) {
  drawCircle(
    brush = Brush.verticalGradient(listOf(GoldShimmer, GoldVibrant, GoldBronze)),
    radius = radius,
    center = center,
  )
  drawCircle(
    color = GoldShimmer,
    radius = radius * 0.78f,
    center = center,
    style = Stroke(width = 1.2.dp.toPx()),
  )
}
