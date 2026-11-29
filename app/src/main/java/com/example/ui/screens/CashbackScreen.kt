package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.PnpUiState
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary

@Composable
fun CashbackScreen(
  state: PnpUiState,
  onUpdateQuantity: (String, Int) -> Unit = { _, _ -> },
  onReceiveOffer: (String) -> Unit = {},
  onCancelOffer: (String) -> Unit = {},
  onConfirmBatch: () -> Unit = {},
  onBack: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(title = "Cashback", onBack = onBack)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Cashback Percentage Hero Banner — Preserved 5.2% Rate & Green Gradient
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.Transparent,
          shadowElevation = 3.dp,
          modifier = Modifier.fillMaxWidth().testTag("cashback_hero_banner"),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(PnpGreen, PnpGreenDark)))
                .padding(18.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Default.LocalOffer,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Cashback Rate",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                  )
                }
              }
              Text(
                text = "$CASHBACK_RATE_PERCENT% Cashback",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.testTag("cashback_rate_headline"),
              )
              Text(
                text =
                  "Rate: $CASHBACK_RATE_PERCENT% • Est. Rewards: ${formatInr(state.previewRewardInr)} • Payable Rewards: ${formatInr(state.actualPayableRewardInr)} (requires backend verification).",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
              )
            }
          }
        }
      }

      // Balance Card, Reward Card, Pending Reward
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CashbackSummaryMetric(
            label = "Wallet Balance",
            value = formatInr(state.previewBalanceInr),
            subLabel = "Non-withdrawable",
            accent = PnpGreen,
            modifier = Modifier.weight(1f),
          )
          CashbackSummaryMetric(
            label = "Est. Reward",
            value = formatInr(state.previewRewardInr),
            subLabel = "Payable: ${formatInr(state.actualPayableRewardInr)}",
            accent = PnpGreenDark,
            modifier = Modifier.weight(1f),
          )
          CashbackSummaryMetric(
            label = "Pending",
            value = formatInr(state.previewPendingInr),
            subLabel = "Unsettled",
            accent = PnpGreen,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Cashback Program Details Card (replaces removed category chips & Order List)
      item {
        PnpCard(modifier = Modifier.testTag("cashback_program_details")) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.VerifiedUser,
              contentDescription = null,
              tint = PnpGreen,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Cashback Program Details",
              style = MaterialTheme.typography.titleMedium,
              color = PnpTextPrimary,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          HorizontalDivider(color = PnpGreenBorder)
          Spacer(modifier = Modifier.height(10.dp))
          CashbackInfoRow(label = "Active Cashback Rate", value = "$CASHBACK_RATE_PERCENT%")
          Spacer(modifier = Modifier.height(6.dp))
          CashbackInfoRow(label = "Estimated Rewards", value = formatInr(state.previewRewardInr))
          Spacer(modifier = Modifier.height(6.dp))
          CashbackInfoRow(label = "Payable Rewards", value = formatInr(state.actualPayableRewardInr))
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text =
              "Cashback is calculated automatically at $CASHBACK_RATE_PERCENT% on eligible verified orders and credited upon backend settlement.",
            style = MaterialTheme.typography.bodySmall,
            color = PnpTextSecondary,
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun CashbackInfoRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = PnpTextSecondary,
    )
    Text(
      text = value,
      style =
        MaterialTheme.typography.bodyMedium.copy(
          fontFamily = JetBrainsMono,
          fontWeight = FontWeight.Bold,
        ),
      color = PnpGreenDark,
    )
  }
}

@Composable
private fun CashbackSummaryMetric(
  label: String,
  value: String,
  subLabel: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = PnpCardWhite,
    shadowElevation = 2.dp,
    border = BorderStroke(1.dp, PnpGreenBorder),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = PnpTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style =
          MaterialTheme.typography.titleSmall.copy(
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
          ),
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subLabel,
        style = MaterialTheme.typography.labelSmall,
        color = PnpTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
