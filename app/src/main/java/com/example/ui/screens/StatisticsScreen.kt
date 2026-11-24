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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.PnpUiState
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpRoutes
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpCardInset
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenLight
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary
import com.example.ui.theme.PnpWhite

@Composable
fun StatisticsScreen(
  state: PnpUiState,
  onNavigate: (String) -> Unit,
) {
  var showMonthly by remember { mutableStateOf(false) }
  var selectedBarIndex by remember(showMonthly) { mutableIntStateOf(if (showMonthly) 5 else 6) }

  val chartValues =
    remember(showMonthly) {
      if (showMonthly) listOf(1400f, 1850f, 1650f, 2240f, 2610f, 2480f)
      else listOf(200f, 480f, 290f, 540f, 610f, 420f, 500f)
    }
  val chartLabels =
    remember(showMonthly) {
      if (showMonthly) listOf("Jun", "Jul", "Aug", "Sep", "Oct", "Nov")
      else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    }

  val receiveTotal =
    remember(state.transactions) {
      state.transactions
        .filter { it.tab == TransactionTab.RECEIVE && it.status == TxStatus.SUCCESS }
        .sumOf { it.amount }
    }
  val purchaseTotal =
    remember(state.transactions) {
      state.transactions
        .filter { it.tab == TransactionTab.PURCHASE && it.status == TxStatus.SUCCESS }
        .sumOf { it.amount }
    }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(title = "Statistics")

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
          border = BorderStroke(1.dp, PnpGreenDark.copy(alpha = 0.25f)),
          shadowElevation = 4.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(PnpGreen, PnpGreenDark)))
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
                    text = "Preview Analytics Dashboard",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                  )
                }
                DemoBadge(text = "PREVIEW STATS", darkBackdrop = true)
              }
              Text(
                text = formatInr(state.previewRewardInr + state.teamStats.myTotalCommissions),
                style =
                  MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = Color.White,
              )
              Text(
                text = "Combined preview rewards & sample team commissions (non-withdrawable)",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
          }
        }
      }

      // Interactive Tap-to-Inspect Canvas Bar Chart
      item {
        PnpCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = if (showMonthly) "6-Month Preview Trend" else "7-Day Preview Trend",
                style = MaterialTheme.typography.titleMedium,
                color = PnpTextPrimary,
              )
              Text(
                text = "Tap any bar to inspect details",
                style = MaterialTheme.typography.labelSmall,
                color = PnpTextSecondary,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              FilterChip(
                selected = !showMonthly,
                onClick = { showMonthly = false },
                label = { Text("7D") },
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = !showMonthly,
                    borderColor = PnpGreenBorder,
                    selectedBorderColor = PnpGreen,
                  ),
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = PnpCardWhite,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = PnpGreen,
                    selectedLabelColor = PnpWhite,
                  ),
                modifier = Modifier.testTag("stats_filter_7d"),
              )
              FilterChip(
                selected = showMonthly,
                onClick = { showMonthly = true },
                label = { Text("6M") },
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = showMonthly,
                    borderColor = PnpGreenBorder,
                    selectedBorderColor = PnpGreen,
                  ),
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = PnpCardWhite,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = PnpGreen,
                    selectedLabelColor = PnpWhite,
                  ),
                modifier = Modifier.testTag("stats_filter_6m"),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Selected Bar Callout Pill
          val safeIdx = selectedBarIndex.coerceIn(chartValues.indices)
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = PnpCardInset,
            border = BorderStroke(1.dp, PnpGreenBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Selected Period: ${chartLabels[safeIdx]}",
                style = MaterialTheme.typography.labelMedium,
                color = PnpTextSecondary,
              )
              Text(
                text = formatInr(chartValues[safeIdx].toDouble()),
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = PnpGreenDark,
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
                color = PnpGreenBorder,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
              )
            }

            chartValues.forEachIndexed { index, value ->
              val ratio = (value / maxVal).coerceIn(0.08f, 1f)
              val barHeight = size.height * 0.88f * ratio
              val left = index * slotWidth + (slotWidth - barWidth) / 2f
              val top = size.height - barHeight
              val isBarSelected = index == safeIdx
              drawRoundRect(
                color = if (isBarSelected) PnpGreen else PnpGreenLight,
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
                color = if (idx == safeIdx) PnpGreen else PnpTextSecondary,
              )
            }
          }
        }
      }

      // Score Quick Card
      item {
        PnpCard(onClick = { onNavigate(PnpRoutes.SCORE) }) {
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
                    .background(PnpGreenSoft, RoundedCornerShape(12.dp))
                    .border(1.dp, PnpGreenBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Default.Stars, contentDescription = null, tint = PnpGreen)
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Current Score",
                  style = MaterialTheme.typography.labelMedium,
                  color = PnpTextSecondary,
                )
                Text(
                  text = "${String.format("%,.2f", state.currentScore)} pts",
                  style =
                    MaterialTheme.typography.titleLarge.copy(
                      fontFamily = JetBrainsMono,
                      fontWeight = FontWeight.Bold,
                    ),
                  color = PnpTextPrimary,
                )
              }
            }
            Button(
              onClick = { onNavigate(PnpRoutes.SCORE) },
              shape = RoundedCornerShape(10.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = PnpGreen,
                  contentColor = PnpWhite,
                ),
              modifier = Modifier.testTag("stats_open_score_button"),
            ) {
              Text("Manage Score")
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
          PnpCard(modifier = Modifier.weight(1f)) {
            Text(
              text = "Sample Receive",
              style = MaterialTheme.typography.labelMedium,
              color = PnpTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = formatInr(receiveTotal),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = PnpGreen,
            )
          }
          PnpCard(modifier = Modifier.weight(1f)) {
            Text(
              text = "Sample Purchase",
              style = MaterialTheme.typography.labelMedium,
              color = PnpTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = formatInr(purchaseTotal),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = PnpTextPrimary,
            )
          }
        }
      }

      item {
        PnpCard(onClick = { onNavigate(PnpRoutes.TEAM) }) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Default.Groups, contentDescription = null, tint = PnpGreen)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Team Commission Details",
                style = MaterialTheme.typography.titleSmall,
                color = PnpTextPrimary,
              )
              Text(
                "${state.teamStats.totalTeamMembers} members • ${formatInr(state.teamStats.myTotalCommissions)}",
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )
            }
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = PnpGreen,
            )
          }
        }
      }

      item {
        PnpCard(onClick = { onNavigate(PnpRoutes.PAYMENT) }) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Default.AccountBalanceWallet,
              contentDescription = null,
              tint = PnpGreen,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Full Payment History",
                style = MaterialTheme.typography.titleSmall,
                color = PnpTextPrimary,
              )
              Text(
                "${state.transactions.size} preview ledger records",
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )
            }
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = PnpGreen,
            )
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}
