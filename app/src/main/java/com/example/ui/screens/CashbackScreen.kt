package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.CashbackCategory
import com.example.model.CashbackOffer
import com.example.model.PnpUiState
import com.example.model.calculateCashbackReward
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpConfirmDialog
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpBackgroundSecondary
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenLight
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary

@Composable
fun CashbackScreen(
  state: PnpUiState,
  onUpdateQuantity: (String, Int) -> Unit,
  onReceiveOffer: (String) -> Unit,
  onCancelOffer: (String) -> Unit,
  onConfirmBatch: () -> Unit,
  onBack: () -> Unit,
) {
  var selectedCategory by remember { mutableStateOf(CashbackCategory.ALL) }
  var pendingConfirmOffer by remember { mutableStateOf<CashbackOffer?>(null) }
  var showBatchConfirmDialog by remember { mutableStateOf(false) }

  val filteredOffers =
    remember(state.cashbackOffers, selectedCategory) {
      if (selectedCategory == CashbackCategory.ALL) state.cashbackOffers
      else state.cashbackOffers.filter { it.category == selectedCategory }
    }

  val topPicks = remember(state.cashbackOffers) { state.cashbackOffers.filter { it.isTopPick } }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(title = "Cashback", onBack = onBack)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Cashback Percentage Hero Banner — Green Gradient
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.Transparent,
          shadowElevation = 3.dp,
          modifier = Modifier.fillMaxWidth(),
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
                    text = "Cashback Rate Preview",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                  )
                }
                DemoBadge(text = "PREVIEW ONLY", darkBackdrop = true)
              }
              Text(
                text = "$CASHBACK_RATE_PERCENT% Cashback",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
              )
              Text(
                text =
                  "Simulated Rate: $CASHBACK_RATE_PERCENT% • Preview Rewards: ${formatInr(state.previewRewardInr)} • Actual Payable Rewards: ${formatInr(state.actualPayableRewardInr)} (requires backend verification).",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
              )
            }
          }
        }
      }

      // Balance Card (₹200 Preview), Reward Card, Pending Reward
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CashbackSummaryMetric(
            label = "Preview Balance",
            value = formatInr(state.previewBalanceInr),
            subLabel = "Non-withdrawable",
            accent = PnpGreen,
            modifier = Modifier.weight(1f),
          )
          CashbackSummaryMetric(
            label = "Preview Reward",
            value = formatInr(state.previewRewardInr),
            subLabel = "Payable: ₹0.00",
            accent = PnpGreenDark,
            modifier = Modifier.weight(1f),
          )
          CashbackSummaryMetric(
            label = "Pending Reward",
            value = formatInr(state.previewPendingInr),
            subLabel = "Unsettled",
            accent = PnpGreen,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Category Tabs
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(CashbackCategory.entries) { category ->
            val selected = selectedCategory == category
            FilterChip(
              selected = selected,
              onClick = { selectedCategory = category },
              label = { Text(category.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = PnpCardWhite,
                  labelColor = PnpTextSecondary,
                  selectedContainerColor = PnpGreen,
                  selectedLabelColor = Color.White,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = PnpGreenBorder,
                  selectedBorderColor = PnpGreen,
                ),
              modifier = Modifier.testTag("cashback_cat_${category.name}"),
            )
          }
        }
      }

      // Top Picks Section
      if (topPicks.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = PnpGreen,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Top Picks (Preview)",
                style = MaterialTheme.typography.titleMedium,
                color = PnpTextPrimary,
              )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(topPicks, key = { "top-${it.id}" }) { offer ->
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = PnpCardWhite,
                  shadowElevation = 2.dp,
                  border = BorderStroke(1.dp, PnpGreenBorder),
                  modifier =
                    Modifier
                      .width(214.dp)
                      .clickable { pendingConfirmOffer = offer },
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Surface(shape = RoundedCornerShape(50), color = PnpGreenLight) {
                      Text(
                        text = "${offer.cashbackPercent}% Preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = PnpGreenDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                    Text(
                      text = offer.title,
                      style = MaterialTheme.typography.titleSmall,
                      color = PnpTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = formatInr(offer.orderAmountInr),
                      style =
                        MaterialTheme.typography.titleMedium.copy(
                          fontFamily = JetBrainsMono,
                          fontWeight = FontWeight.Bold,
                        ),
                      color = PnpGreen,
                    )
                    Text(
                      text = "Est. Preview Reward: +${formatInr(offer.rewardInr)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = PnpTextSecondary,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Order Amount Cards with Quantity Selector & Reward Calculation
      items(filteredOffers, key = { it.id }) { offer ->
        CashbackOfferCard(
          offer = offer,
          onDecreaseQty = { onUpdateQuantity(offer.id, -1) },
          onIncreaseQty = { onUpdateQuantity(offer.id, 1) },
          onReceive = { pendingConfirmOffer = offer },
          onCancel = { onCancelOffer(offer.id) },
          onConfirm = { showBatchConfirmDialog = true },
        )
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (pendingConfirmOffer != null) {
    val offer = pendingConfirmOffer!!
    val total = offer.orderAmountInr * offer.selectedQuantity
    val reward = calculateCashbackReward(total)
    PnpConfirmDialog(
      title = "Prepare Preview Cashback Order?",
      message =
        "Create a simulated preview order for ${offer.title} (${offer.selectedQuantity}×) totaling ${formatInr(total)} with estimated ${offer.cashbackPercent}% preview reward +${formatInr(reward)}. Actual payable rewards remain ₹0.00 until backend settlement.",
      confirmLabel = "Receive",
      onConfirm = {
        pendingConfirmOffer = null
        onReceiveOffer(offer.id)
      },
      onDismiss = { pendingConfirmOffer = null },
    )
  }

  if (showBatchConfirmDialog) {
    PnpConfirmDialog(
      title = "Confirm Preview Selection",
      message = "Open the Order screen with your selected preview cashback task?",
      confirmLabel = "Confirm",
      onConfirm = {
        showBatchConfirmDialog = false
        onConfirmBatch()
      },
      onDismiss = { showBatchConfirmDialog = false },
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

@Composable
private fun CashbackOfferCard(
  offer: CashbackOffer,
  onDecreaseQty: () -> Unit,
  onIncreaseQty: () -> Unit,
  onReceive: () -> Unit,
  onCancel: () -> Unit,
  onConfirm: () -> Unit,
) {
  val totalAmount = offer.orderAmountInr * offer.selectedQuantity
  val totalReward = calculateCashbackReward(totalAmount)

  PnpCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = offer.title,
          style = MaterialTheme.typography.titleMedium,
          color = PnpTextPrimary,
        )
        Text(
          text = "${offer.category.label} • ${offer.cashbackPercent}% Preview Rate",
          style = MaterialTheme.typography.bodySmall,
          color = PnpTextSecondary,
        )
      }
      DemoBadge(text = if (offer.isClaimed) "SELECTED" else "PREVIEW")
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(PnpBackgroundSecondary)
          .border(1.dp, PnpGreenBorder, RoundedCornerShape(12.dp))
          .padding(12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "Order Amount",
          style = MaterialTheme.typography.labelSmall,
          color = PnpTextSecondary,
        )
        Text(
          text = formatInr(totalAmount),
          style =
            MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
          color = PnpTextPrimary,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "Preview Reward (${offer.cashbackPercent}%)",
          style = MaterialTheme.typography.labelSmall,
          color = PnpTextSecondary,
        )
        Text(
          text = "+${formatInr(totalReward)}",
          style =
            MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
          color = PnpGreen,
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Quantity (Max ${offer.maxQuantity})",
        style = MaterialTheme.typography.bodyMedium,
        color = PnpTextPrimary,
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onDecreaseQty,
          enabled = offer.selectedQuantity > 1,
          modifier =
            Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(PnpGreenSoft)
              .border(1.dp, PnpGreenBorder, CircleShape)
              .testTag("qty_minus_${offer.id}"),
        ) {
          Icon(Icons.Default.Remove, contentDescription = "Decrease quantity", tint = PnpGreenDark)
        }
        Text(
          text = offer.selectedQuantity.toString(),
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
          color = PnpTextPrimary,
          modifier = Modifier.padding(horizontal = 14.dp),
        )
        IconButton(
          onClick = onIncreaseQty,
          enabled = offer.selectedQuantity < offer.maxQuantity,
          modifier =
            Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(PnpGreenSoft)
              .border(1.dp, PnpGreenBorder, CircleShape)
              .testTag("qty_plus_${offer.id}"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "Increase quantity", tint = PnpGreenDark)
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = onCancel,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PnpGreen),
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = PnpCardWhite,
            contentColor = PnpGreen,
          ),
        modifier = Modifier.weight(1f).height(44.dp).testTag("cashback_cancel_${offer.id}"),
        contentPadding = PaddingValues(horizontal = 6.dp),
      ) {
        Text("Cancel", style = MaterialTheme.typography.labelMedium)
      }

      Button(
        onClick = onReceive,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = Color.White),
        modifier = Modifier.weight(1f).height(44.dp).testTag("cashback_receive_${offer.id}"),
        contentPadding = PaddingValues(horizontal = 6.dp),
      ) {
        Text("Receive", style = MaterialTheme.typography.labelMedium)
      }

      Button(
        onClick = onConfirm,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PnpGreenDark, contentColor = Color.White),
        modifier = Modifier.weight(1f).height(44.dp).testTag("cashback_confirm_${offer.id}"),
        contentPadding = PaddingValues(horizontal = 6.dp),
      ) {
        Text("Confirm", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}
