package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.MIN_REDEEMABLE_COINS
import com.example.model.MIN_REDEEMABLE_POINTS
import com.example.model.PnpUiState
import com.example.model.buildStatisticsTrendSeries
import com.example.model.calculateCoinRedemptionInr
import com.example.model.calculateRedemptionInr
import com.example.model.computePurchaseVolumeInr
import com.example.model.computeReceiveVolumeInr
import com.example.model.maxRedeemableCoins
import com.example.model.maxRedeemablePoints
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpRoutes
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.i18n.t
import com.example.ui.theme.BlackCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpWhite
import com.example.ui.theme.RedBorder
import com.example.ui.theme.TurqBackground
import com.example.ui.theme.TurqBackgroundSecondary
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardInset
import com.example.ui.theme.TurqCardShadow
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqHeaderEnd
import com.example.ui.theme.TurqHeaderStart
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqLight
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary
import com.example.ui.theme.WhiteText

@Composable
fun StatisticsScreen(
  state: PnpUiState,
  onNavigate: (String) -> Unit,
  onRedeemPoints: (Int, String, (Boolean, String) -> Unit) -> Unit = { _, _, cb ->
    cb(false, "Redemption unavailable")
  },
  onRedeemCoins: (Int, String, (Boolean, String) -> Unit) -> Unit = { _, _, cb ->
    cb(false, "Coin redemption unavailable")
  },
  onShowMessage: (String) -> Unit = {},
) {
  var selectedBarIndex by remember { mutableIntStateOf(6) }
  var showRedeemDialog by remember { mutableStateOf(false) }
  var confirmPoints by remember { mutableStateOf<Int?>(null) }
  var pendingRequestId by remember { mutableStateOf("") }
  var isSubmittingRedeem by remember { mutableStateOf(false) }

  var showRedeemCoinsDialog by remember { mutableStateOf(false) }
  var confirmCoins by remember { mutableStateOf<Int?>(null) }
  var pendingCoinRequestId by remember { mutableStateOf("") }
  var isSubmittingCoinRedeem by remember { mutableStateOf(false) }

  val trendSeries =
    remember(state.transactions, state.statsBaselineEpochMs) {
      buildStatisticsTrendSeries(
        transactions = state.transactions,
        statsBaselineEpochMs = state.statsBaselineEpochMs,
        monthly = false,
      )
    }
  val chartValues = trendSeries.values
  val chartLabels = trendSeries.labels

  val receiveTotal =
    remember(state.transactions, state.statsBaselineEpochMs) {
      computeReceiveVolumeInr(state.transactions, state.statsBaselineEpochMs)
    }
  val purchaseTotal =
    remember(state.transactions, state.statsBaselineEpochMs) {
      computePurchaseVolumeInr(state.transactions, state.statsBaselineEpochMs)
    }
  val maxRedeemPts = maxRedeemablePoints(state.currentScore)
  val maxRedeemInr = calculateRedemptionInr(maxRedeemPts)
  val maxRedeemCoins = maxRedeemableCoins(state.coins)
  val maxRedeemCoinsInr = calculateCoinRedemptionInr(maxRedeemCoins)

  Column(modifier = Modifier.fillMaxSize().background(TurqBackground)) {
    PnpTopBar(title = t("Statistics", "आंकड़े"), useTurquoiseTheme = true)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top Volume & Preview KPI Card
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.Transparent,
          border = BorderStroke(1.dp, TurqHeaderStart.copy(alpha = 0.25f)),
          shadowElevation = 0.dp,
          modifier =
            Modifier
              .fillMaxWidth()
              .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = TurqCardShadow.copy(alpha = 0.34f),
                spotColor = TurqCardShadow.copy(alpha = 0.34f),
              ),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(TurqHeaderStart, TurqHeaderEnd)))
                .padding(18.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Default.TrendingUp,
                    contentDescription = null,
                    tint = Color.White,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = t("Analytics Dashboard", "एनालिटिक्स डैशबोर्ड"),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                  )
                }
              }
              Text(
                text = formatInr(state.previewRewardInr + state.teamStats.myTotalCommissions),
                style =
                  MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = Color.White,
                modifier = Modifier.testTag("stats_dashboard_balance"),
              )
              Text(
                text = t(
                  "Combined rewards & team commissions (non-withdrawable until verified)",
                  "संयुक्त इनाम और टीम कमीशन (सत्यापित होने तक निकासी योग्य नहीं)",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.90f),
              )
            }
          }
        }
      }

      // Interactive Tap-to-Inspect Canvas Bar Chart
      item {
        PnpCard(useTurquoiseTheme = true) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = t("7-Day Trend", "7-दिन का ट्रेंड"),
                style = MaterialTheme.typography.titleMedium,
                color = TurqTextPrimary,
              )
              Text(
                text = t("Tap any bar to inspect details", "विवरण देखने के लिए किसी भी बार पर टैप करें"),
                style = MaterialTheme.typography.labelSmall,
                color = TurqTextSecondary,
              )
            }
            FilterChip(
              selected = true,
              onClick = {},
              label = { Text(t("7D", "7 दिन")) },
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = true,
                  borderColor = TurqBorder,
                  selectedBorderColor = TurqPrimary,
                ),
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = TurqCardWhite,
                  labelColor = TurqTextSecondary,
                  selectedContainerColor = TurqPrimary,
                  selectedLabelColor = PnpWhite,
                ),
              modifier = Modifier.testTag("stats_filter_7d"),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Selected Bar Callout Pill
          val safeIdx = selectedBarIndex.coerceIn(chartValues.indices)
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = TurqCardInset,
            border = BorderStroke(1.dp, TurqBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = t("Selected Period: ${chartLabels[safeIdx]}", "चयनित अवधि: ${chartLabels[safeIdx]}"),
                style = MaterialTheme.typography.labelMedium,
                color = TurqTextSecondary,
              )
              Text(
                text = formatInr(chartValues[safeIdx].toDouble()),
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = TurqIcon,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          Canvas(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(160.dp)
                .pointerInput(chartValues.size) {
                  detectTapGestures { offset ->
                    val slotWidth = size.width.toFloat() / chartValues.size
                    val tappedIndex = (offset.x / slotWidth).toInt().coerceIn(chartValues.indices)
                    selectedBarIndex = tappedIndex
                  }
                }
          ) {
            val maxVal = (chartValues.maxOrNull() ?: 1f).coerceAtLeast(1f)
            val count = chartValues.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())

            for (i in 1..3) {
              val y = size.height * (i / 4f)
              drawLine(
                color = TurqBorder,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
              )
            }

            chartValues.forEachIndexed { index, value ->
              val ratio = if (value <= 0f) 0.02f else (value / maxVal).coerceIn(0.08f, 1f)
              val barHeight = size.height * 0.88f * ratio
              val left = index * slotWidth + (slotWidth - barWidth) / 2f
              val top = size.height - barHeight
              val isBarSelected = index == safeIdx
              drawRoundRect(
                color = if (isBarSelected) TurqPrimary else RedBorder.copy(alpha = 0.45f),
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
          ) {
            chartLabels.forEachIndexed { idx, label ->
              Text(
                text = label,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (idx == safeIdx) FontWeight.Bold else FontWeight.Normal
                  ),
                color = if (idx == safeIdx) TurqIcon else TurqTextSecondary,
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          HorizontalDivider(color = TurqBorder)
          Spacer(modifier = Modifier.height(10.dp))

          // Redeem Points Strip near 7-Day Trend
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = t(
                  "Available: ${String.format("%,.0f", state.currentScore)} pts",
                  "उपलब्ध: ${String.format("%,.0f", state.currentScore)} अंक",
                ),
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = TurqTextPrimary,
              )
              Text(
                text = t(
                  "Redeemable: ${formatInr(maxRedeemInr)} (100 pts = ₹1)",
                  "रिडीम योग्य: ${formatInr(maxRedeemInr)} (100 अंक = ₹1)",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TurqTextSecondary,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { showRedeemDialog = true },
              shape = RoundedCornerShape(10.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = TurqPrimary,
                  contentColor = PnpWhite,
                ),
              modifier = Modifier.testTag("stats_redeem_points_button"),
            ) {
              Text(t("Redeem Points", "अंक रिडीम करें"))
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          HorizontalDivider(color = TurqBorder)
          Spacer(modifier = Modifier.height(10.dp))

          // Redeem Purchase Coins Strip (2% Rate, strictly separate from Points)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = t(
                  "Available Coins: ${String.format("%,.2f", state.coins)}",
                  "उपलब्ध कॉइन्स: ${String.format("%,.2f", state.coins)}",
                ),
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = TurqTextPrimary,
              )
              Text(
                text = t(
                  "Redeemable: ${formatInr(maxRedeemCoinsInr)} (2% rate • Coins × 0.02)",
                  "रिडीम योग्य: ${formatInr(maxRedeemCoinsInr)} (2% दर • कॉइन्स × 0.02)",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TurqTextSecondary,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { showRedeemCoinsDialog = true },
              shape = RoundedCornerShape(10.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = TurqHeaderStart,
                  contentColor = PnpWhite,
                ),
              modifier = Modifier.testTag("stats_redeem_coins_button"),
            ) {
              Text(t("Redeem Coins (2%)", "कॉइन्स रिडीम (2%)"))
            }
          }
        }
      }

      // Score Quick Card
      item {
        PnpCard(useTurquoiseTheme = true, onClick = { onNavigate(PnpRoutes.SCORE) }) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier =
                  Modifier
                    .size(44.dp)
                    .background(TurqSoft, RoundedCornerShape(12.dp))
                    .border(1.dp, TurqBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Default.Stars, contentDescription = null, tint = TurqIcon)
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = t("Current Score", "वर्तमान स्कोर"),
                  style = MaterialTheme.typography.labelMedium,
                  color = TurqTextSecondary,
                )
                Text(
                  text = t(
                    "${String.format("%,.2f", state.currentScore)} pts",
                    "${String.format("%,.2f", state.currentScore)} अंक",
                  ),
                  style =
                    MaterialTheme.typography.titleLarge.copy(
                      fontFamily = JetBrainsMono,
                      fontWeight = FontWeight.Bold,
                    ),
                  color = TurqTextPrimary,
                )
              }
            }
            Button(
              onClick = { onNavigate(PnpRoutes.SCORE) },
              shape = RoundedCornerShape(10.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = TurqPrimary,
                  contentColor = PnpWhite,
                ),
              modifier = Modifier.testTag("stats_open_score_button"),
            ) {
              Text(t("Manage Score", "स्कोर प्रबंधित करें"))
            }
          }
        }
      }

      // Receive vs Purchase Breakdown
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PnpCard(useTurquoiseTheme = true, modifier = Modifier.weight(1f)) {
            Text(
              text = t("Receive Volume", "प्राप्त वॉल्यूम"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = formatInr(receiveTotal),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqIcon,
            )
          }
          PnpCard(useTurquoiseTheme = true, modifier = Modifier.weight(1f)) {
            Text(
              text = t("Purchase Volume", "खरीद वॉल्यूम"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = formatInr(purchaseTotal),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqTextPrimary,
            )
          }
        }
      }

      // Real-Time Database Metrics: Points, Coins, Redemptions & Deposits
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PnpCard(useTurquoiseTheme = true, modifier = Modifier.weight(1f)) {
            Text(
              text = t("Available Points", "उपलब्ध अंक"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = t("${String.format("%,.0f", state.currentScore)} pts", "${String.format("%,.0f", state.currentScore)} अंक"),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqIcon,
              modifier = Modifier.testTag("stats_available_points_value"),
            )
          }
          PnpCard(useTurquoiseTheme = true, modifier = Modifier.weight(1f)) {
            Text(
              text = t("Redeemed Points", "रिडीम किए गए अंक"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = t("${String.format("%,.0f", state.redeemedPoints)} pts", "${String.format("%,.0f", state.redeemedPoints)} अंक"),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqTextPrimary,
              modifier = Modifier.testTag("stats_redeemed_points_value"),
            )
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PnpCard(useTurquoiseTheme = true, modifier = Modifier.weight(1f)) {
            Text(
              text = t("Available Coins", "उपलब्ध कॉइन्स"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = t("${String.format("%,.2f", state.coins)} Coins", "${String.format("%,.2f", state.coins)} कॉइन्स"),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqIcon,
              modifier = Modifier.testTag("stats_available_coins_value"),
            )
          }
          PnpCard(useTurquoiseTheme = true, modifier = Modifier.weight(1f)) {
            Text(
              text = t("Redeemed Coins", "रिडीम किए गए कॉइन्स"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = t("${String.format("%,.2f", state.redeemedCoins)} Coins", "${String.format("%,.2f", state.redeemedCoins)} कॉइन्स"),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqTextPrimary,
              modifier = Modifier.testTag("stats_redeemed_coins_value"),
            )
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PnpCard(useTurquoiseTheme = true, modifier = Modifier.weight(1f)) {
            Text(
              text = t("Total Deposits", "कुल जमा"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = formatInr(state.totalDepositsInr),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqIcon,
              modifier = Modifier.testTag("stats_total_deposits_value"),
            )
          }
          PnpCard(useTurquoiseTheme = true, modifier = Modifier.weight(1f)) {
            Text(
              text = t("Total Redemptions", "कुल रिडेम्पशन"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = formatInr(state.totalRedemptionsInr),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqTextPrimary,
              modifier = Modifier.testTag("stats_total_redemptions_value"),
            )
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PnpCard(
            useTurquoiseTheme = true,
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(PnpRoutes.WALLET) },
          ) {
            Text(
              text = t("Wallet Balance", "वॉलेट बैलेंस"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = formatInr(state.previewBalanceInr),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqIcon,
              modifier = Modifier.testTag("stats_wallet_balance_value"),
            )
          }
          PnpCard(
            useTurquoiseTheme = true,
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(PnpRoutes.TEAM) },
          ) {
            Text(
              text = t("Total Members", "कुल सदस्य"),
              style = MaterialTheme.typography.labelMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${state.teamStats.totalTeamMembers}",
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqTextPrimary,
              modifier = Modifier.testTag("stats_total_members_value"),
            )
          }
        }
      }

      item {
        PnpCard(useTurquoiseTheme = true, onClick = { onNavigate(PnpRoutes.TEAM) }) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Default.Groups, contentDescription = null, tint = TurqIcon)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                t("Team Commission Details", "टीम कमीशन विवरण"),
                style = MaterialTheme.typography.titleSmall,
                color = TurqTextPrimary,
              )
              Text(
                t(
                  "${state.teamStats.totalTeamMembers} members • ${formatInr(state.teamStats.myTotalCommissions)}",
                  "${state.teamStats.totalTeamMembers} सदस्य • ${formatInr(state.teamStats.myTotalCommissions)}",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = TurqTextSecondary,
              )
            }
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = TurqIcon,
            )
          }
        }
      }

      item {
        PnpCard(useTurquoiseTheme = true, onClick = { onNavigate(PnpRoutes.PAYMENT) }) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Default.AccountBalanceWallet,
              contentDescription = null,
              tint = TurqIcon,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                t("Full Payment History", "पूर्ण भुगतान इतिहास"),
                style = MaterialTheme.typography.titleSmall,
                color = TurqTextPrimary,
              )
              Text(
                t("${state.transactions.size} ledger records", "${state.transactions.size} लेज़र रिकॉर्ड"),
                style = MaterialTheme.typography.bodySmall,
                color = TurqTextSecondary,
              )
            }
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = TurqIcon,
            )
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showRedeemDialog) {
    RedeemPointsModalDialog(
      availablePoints = state.currentScore,
      onContinue = { pts ->
        showRedeemDialog = false
        pendingRequestId = "rdm-${System.currentTimeMillis()}-${pts}"
        confirmPoints = pts
      },
      onDismiss = { showRedeemDialog = false },
    )
  }

  val pendingPts = confirmPoints
  if (pendingPts != null) {
    val creditInr = calculateRedemptionInr(pendingPts)
    val newPoints = (state.currentScore - pendingPts).coerceAtLeast(0.0)
    AlertDialog(
      onDismissRequest = { if (!isSubmittingRedeem) confirmPoints = null },
      containerColor = TurqCardWhite,
      titleContentColor = TurqTextPrimary,
      textContentColor = TurqTextSecondary,
      title = { Text(t("Confirm Points Redemption", "अंक रिडेम्पशन की पुष्टि करें")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = t(
              "Points to Redeem: ${String.format("%,d", pendingPts)} pts",
              "रिडीम करने के लिए अंक: ${String.format("%,d", pendingPts)} अंक",
            ),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
            color = TurqTextPrimary,
          )
          Text(
            text = t("Wallet Credit: ${formatInr(creditInr)}", "वॉलेट क्रेडिट: ${formatInr(creditInr)}"),
            style =
              MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
              ),
            color = TurqIcon,
          )
          Text(
            text = t(
              "Remaining Points: ${String.format("%,.0f", newPoints)} pts",
              "शेष अंक: ${String.format("%,.0f", newPoints)} अंक",
            ),
            style = MaterialTheme.typography.bodySmall,
          )
        }
      },
      confirmButton = {
        Button(
          enabled = !isSubmittingRedeem,
          onClick = {
            if (isSubmittingRedeem) return@Button
            isSubmittingRedeem = true
            val reqId = pendingRequestId
            onRedeemPoints(pendingPts, reqId) { _, msg ->
              isSubmittingRedeem = false
              confirmPoints = null
              onShowMessage(msg)
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
          modifier = Modifier.testTag("stats_redeem_confirm_button"),
        ) {
          Text(if (isSubmittingRedeem) t("Processing...", "प्रक्रिया जारी है...") else t("Confirm Redeem", "रिडीम की पुष्टि करें"))
        }
      },
      dismissButton = {
        OutlinedButton(
          enabled = !isSubmittingRedeem,
          onClick = { confirmPoints = null },
          border = BorderStroke(1.dp, RedBorder),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
        ) {
          Text(t("Cancel", "रद्द करें"))
        }
      },
    )
  }

  if (showRedeemCoinsDialog) {
    RedeemCoinsModalDialog(
      availableCoins = state.coins,
      onContinue = { coinsToRedeem ->
        showRedeemCoinsDialog = false
        pendingCoinRequestId = "crdm-${System.currentTimeMillis()}-${coinsToRedeem}"
        confirmCoins = coinsToRedeem
      },
      onDismiss = { showRedeemCoinsDialog = false },
    )
  }

  val pendingCoins = confirmCoins
  if (pendingCoins != null) {
    val creditInr = calculateCoinRedemptionInr(pendingCoins)
    val remainingCoins = (state.coins - pendingCoins).coerceAtLeast(0.0)
    AlertDialog(
      onDismissRequest = { if (!isSubmittingCoinRedeem) confirmCoins = null },
      containerColor = TurqCardWhite,
      titleContentColor = TurqTextPrimary,
      textContentColor = TurqTextSecondary,
      title = { Text(t("Confirm Coins Redemption (2%)", "कॉइन रिडेम्पशन की पुष्टि करें (2%)")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = t(
              "Coins to Redeem: ${String.format("%,d", pendingCoins)} Coins",
              "रिडीम करने के लिए कॉइन्स: ${String.format("%,d", pendingCoins)} कॉइन्स",
            ),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
            color = TurqTextPrimary,
          )
          Text(
            text = t(
              "Wallet Credit (2% Rate): ${formatInr(creditInr)}",
              "वॉलेट क्रेडिट (2% दर): ${formatInr(creditInr)}",
            ),
            style =
              MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
              ),
            color = TurqIcon,
          )
          Text(
            text = t(
              "Remaining Coins: ${String.format("%,.2f", remainingCoins)} Coins",
              "शेष कॉइन्स: ${String.format("%,.2f", remainingCoins)} कॉइन्स",
            ),
            style = MaterialTheme.typography.bodySmall,
          )
        }
      },
      confirmButton = {
        Button(
          enabled = !isSubmittingCoinRedeem,
          onClick = {
            if (isSubmittingCoinRedeem) return@Button
            isSubmittingCoinRedeem = true
            val reqId = pendingCoinRequestId
            onRedeemCoins(pendingCoins, reqId) { _, msg ->
              isSubmittingCoinRedeem = false
              confirmCoins = null
              onShowMessage(msg)
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = TurqHeaderStart, contentColor = PnpWhite),
          modifier = Modifier.testTag("stats_redeem_coins_confirm_button"),
        ) {
          Text(if (isSubmittingCoinRedeem) t("Processing...", "प्रक्रिया जारी है...") else t("Confirm Redeem", "रिडीम की पुष्टि करें"))
        }
      },
      dismissButton = {
        OutlinedButton(
          enabled = !isSubmittingCoinRedeem,
          onClick = { confirmCoins = null },
          border = BorderStroke(1.dp, RedBorder),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
        ) {
          Text(t("Cancel", "रद्द करें"))
        }
      },
    )
  }
}

@Composable
private fun RedeemPointsModalDialog(
  availablePoints: Double,
  onContinue: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val maxPts = maxRedeemablePoints(availablePoints)
  var pointsInput by remember { mutableStateOf(if (maxPts >= MIN_REDEEMABLE_POINTS) "$MIN_REDEEMABLE_POINTS" else "") }
  var errorText by remember { mutableStateOf<String?>(null) }
  val parsedPts = pointsInput.trim().toIntOrNull()
  val previewInr = parsedPts?.let { calculateRedemptionInr(it) } ?: 0.0
  val minError = t("Minimum redemption is 100 points.", "न्यूनतम रिडेम्पशन 100 अंक है।")
  val multipleError = t("Points must be a multiple of 100 (e.g. 100, 200, 1000).", "अंक 100 के गुणज में होने चाहिए (जैसे 100, 200, 1000)।")
  val insufficientError = t("Insufficient available points.", "अपर्याप्त उपलब्ध अंक।")

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TurqCardWhite,
    titleContentColor = TurqTextPrimary,
    textContentColor = TurqTextSecondary,
    title = { Text(t("Redeem Points to Wallet", "वॉलेट में अंक रिडीम करें")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text =
            t(
              "Available: ${String.format("%,.0f", availablePoints)} pts • 100 Points = ₹1 (multiples of 100 pts only).",
              "उपलब्ध: ${String.format("%,.0f", availablePoints)} अंक • 100 अंक = ₹1 (केवल 100 के गुणज में)।",
            ),
          style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(100, 500, 1000).forEach { preset ->
            OutlinedButton(
              onClick = {
                pointsInput = preset.toString()
                errorText = null
              },
              border = BorderStroke(1.dp, TurqBorder),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text("$preset", style = MaterialTheme.typography.labelSmall, color = TurqIcon)
            }
          }
          if (maxPts >= MIN_REDEEMABLE_POINTS) {
            OutlinedButton(
              onClick = {
                pointsInput = maxPts.toString()
                errorText = null
              },
              border = BorderStroke(1.dp, RedBorder),
              colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text(t("Max", "अधिकतम"), style = MaterialTheme.typography.labelSmall, color = WhiteText)
            }
          }
        }
        OutlinedTextField(
          value = pointsInput,
          onValueChange = {
            pointsInput = it.filter { ch -> ch.isDigit() }
            errorText = null
          },
          label = { Text(t("Points to Redeem (e.g. 100, 200)", "रिडीम करने के अंक (उदा. 100, 200)")) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
          isError = errorText != null,
          modifier = Modifier.fillMaxWidth().testTag("stats_redeem_points_input"),
        )
        Text(
          text = t("Wallet Credit Preview: ${formatInr(previewInr)}", "वॉलेट क्रेडिट पूर्वावलोकन: ${formatInr(previewInr)}"),
          style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
          color = TurqIcon,
        )
        if (errorText != null) {
          Text(
            text = errorText!!,
            color = PnpError,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val pts = pointsInput.trim().toIntOrNull()
          when {
            pts == null || pts < MIN_REDEEMABLE_POINTS -> errorText = minError
            pts % MIN_REDEEMABLE_POINTS != 0 -> errorText = multipleError
            pts.toDouble() > availablePoints + 1e-6 -> errorText = insufficientError
            else -> onContinue(pts)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
        modifier = Modifier.testTag("stats_redeem_continue_button"),
      ) {
        Text(t("Continue", "जारी रखें"))
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, RedBorder),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
      ) {
        Text(t("Cancel", "रद्द करें"))
      }
    },
  )
}

@Composable
private fun RedeemCoinsModalDialog(
  availableCoins: Double,
  onContinue: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val maxCoins = maxRedeemableCoins(availableCoins)
  var coinsInput by remember { mutableStateOf(if (maxCoins >= 100) "100" else if (maxCoins >= MIN_REDEEMABLE_COINS) "$maxCoins" else "") }
  var errorText by remember { mutableStateOf<String?>(null) }
  val parsedCoins = coinsInput.trim().toIntOrNull()
  val previewInr = parsedCoins?.let { calculateCoinRedemptionInr(it) } ?: 0.0
  val minCoinsError = t("Enter at least 1 Coin to redeem.", "रिडीम करने के लिए कम से कम 1 कॉइन दर्ज करें।")
  val insufficientCoinsError = t("Insufficient available Coins.", "अपर्याप्त उपलब्ध कॉइन्स।")

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TurqCardWhite,
    titleContentColor = TurqTextPrimary,
    textContentColor = TurqTextSecondary,
    title = { Text(t("Redeem Coins (2% Rate)", "कॉइन्स रिडीम करें (2% दर)")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = t(
            "Available: ${String.format("%,.2f", availableCoins)} Coins • Rate: 2% (Coins × 0.02).",
            "उपलब्ध: ${String.format("%,.2f", availableCoins)} कॉइन्स • दर: 2% (कॉइन्स × 0.02)।",
          ),
          style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(100, 500, 1000).forEach { preset ->
            OutlinedButton(
              onClick = {
                coinsInput = preset.toString()
                errorText = null
              },
              border = BorderStroke(1.dp, TurqBorder),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text("$preset", style = MaterialTheme.typography.labelSmall, color = TurqIcon)
            }
          }
          if (maxCoins >= MIN_REDEEMABLE_COINS) {
            OutlinedButton(
              onClick = {
                coinsInput = maxCoins.toString()
                errorText = null
              },
              border = BorderStroke(1.dp, RedBorder),
              colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text(t("Max", "अधिकतम"), style = MaterialTheme.typography.labelSmall, color = WhiteText)
            }
          }
        }
        OutlinedTextField(
          value = coinsInput,
          onValueChange = {
            coinsInput = it.filter { ch -> ch.isDigit() }
            errorText = null
          },
          label = { Text(t("Coins to Redeem", "रिडीम करने के कॉइन्स")) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
          isError = errorText != null,
          modifier = Modifier.fillMaxWidth().testTag("stats_redeem_coins_input"),
        )
        Text(
          text = t("Wallet Credit (2%): ${formatInr(previewInr)}", "वॉलेट क्रेडिट (2%): ${formatInr(previewInr)}"),
          style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
          color = TurqIcon,
        )
        if (errorText != null) {
          Text(
            text = errorText!!,
            color = PnpError,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val qty = coinsInput.trim().toIntOrNull()
          when {
            qty == null || qty < MIN_REDEEMABLE_COINS -> errorText = minCoinsError
            qty.toDouble() > availableCoins + 1e-6 -> errorText = insufficientCoinsError
            else -> onContinue(qty)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = TurqHeaderStart, contentColor = PnpWhite),
        modifier = Modifier.testTag("stats_redeem_coins_continue_button"),
      ) {
        Text(t("Continue", "जारी रखें"))
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, RedBorder),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
      ) {
        Text(t("Cancel", "रद्द करें"))
      }
    },
  )
}
