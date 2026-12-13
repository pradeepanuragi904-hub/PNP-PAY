package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BuyOrderRecord
import com.example.model.BuyOrderStatus
import com.example.model.BuyOrderStatusFilter
import com.example.model.PnpUiState
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.t
import com.example.ui.theme.BlackCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
import com.example.ui.theme.RedBorder
import com.example.ui.theme.TurqBackground
import com.example.ui.theme.TurqBackgroundSecondary
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqHeaderEnd
import com.example.ui.theme.TurqHeaderStart
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqSuccess
import com.example.ui.theme.TurqSuccessBg
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary
import com.example.ui.theme.WhiteText

private const val THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L

@Composable
fun BuyOrdersHistoryScreen(
  state: PnpUiState,
  onBack: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  var last30DaysOnly by remember { mutableStateOf(true) }
  var selectedStatusFilter by remember { mutableStateOf(BuyOrderStatusFilter.ALL) }
  val clipboard = LocalClipboardManager.current

  val filteredOrders =
    remember(state.buyOrders, last30DaysOnly, selectedStatusFilter) {
      val cutoffMs = System.currentTimeMillis() - THIRTY_DAYS_MILLIS
      state.buyOrders
        .sortedByDescending { it.createdAtEpochMs }
        .filter { order ->
          val matchesWindow =
            !last30DaysOnly || order.createdAtEpochMs <= 0L || order.createdAtEpochMs >= cutoffMs
          val matchesStatus =
            when (selectedStatusFilter) {
              BuyOrderStatusFilter.ALL -> true
              BuyOrderStatusFilter.COMPLETED -> order.status == BuyOrderStatus.COMPLETED
              BuyOrderStatusFilter.SUCCESS -> order.status == BuyOrderStatus.SUCCESS
              BuyOrderStatusFilter.FAILED -> order.status == BuyOrderStatus.FAILED
            }
          matchesWindow && matchesStatus
        }
    }

  Column(modifier = Modifier.fillMaxSize().background(TurqBackground)) {
    PnpTopBar(title = t("Buy Orders", "बाय ऑर्डर"), onBack = onBack, useTurquoiseTheme = true)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header Summary Card
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color.Transparent,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(TurqHeaderStart, TurqHeaderEnd)))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(46.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color.White.copy(alpha = 0.20f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.ShoppingBag,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = t("Buy Orders History", "बाय ऑर्डर इतिहास"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
              )
              Text(
                text =
                  t(
                    "Shows Buy Orders only. Completed orders earn 20% Coins; failed orders earn 0 Coins.",
                    "केवल बाय ऑर्डर दिखाता है। पूर्ण ऑर्डर पर 20% कॉइन्स मिलते हैं; विफल ऑर्डर पर 0 कॉइन्स।",
                  ),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.92f),
              )
            }
          }
        }
      }

      // 30 Days Toggle + Status Filters
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          item {
            FilterChip(
              selected = last30DaysOnly,
              onClick = { last30DaysOnly = !last30DaysOnly },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Default.CalendarToday,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                )
              },
              label = { Text(t("30 Days", "30 दिन")) },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = TurqCardWhite,
                  labelColor = TurqTextSecondary,
                  iconColor = TurqIcon,
                  selectedContainerColor = TurqHeaderStart,
                  selectedLabelColor = Color.White,
                  selectedLeadingIconColor = Color.White,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = last30DaysOnly,
                  borderColor = TurqBorder,
                  selectedBorderColor = TurqHeaderStart,
                ),
              modifier = Modifier.testTag("buy_orders_30_days_chip"),
            )
          }

          items(BuyOrderStatusFilter.entries) { filter ->
            val selected = selectedStatusFilter == filter
            FilterChip(
              selected = selected,
              onClick = { selectedStatusFilter = filter },
              label = { Text(filter.localizedLabel()) },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = TurqCardWhite,
                  labelColor = TurqTextSecondary,
                  selectedContainerColor = TurqPrimary,
                  selectedLabelColor = Color.White,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = TurqBorder,
                  selectedBorderColor = TurqPrimary,
                ),
              modifier = Modifier.testTag("buy_orders_filter_${filter.name}"),
            )
          }
        }
      }

      if (filteredOrders.isEmpty()) {
        item {
          PnpCard(useTurquoiseTheme = true) {
            Text(
              text = t("No buy orders found", "कोई बाय ऑर्डर नहीं मिला"),
              style = MaterialTheme.typography.titleMedium,
              color = TurqTextPrimary,
              modifier = Modifier.testTag("buy_orders_empty"),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                t(
                  "Buy Orders appear here once recorded. Cashback slots and received orders are tracked in their own sections.",
                  "रिकॉर्ड होने के बाद बाय ऑर्डर यहाँ दिखते हैं। कैशबैक स्लॉट और प्राप्त ऑर्डर उनके अपने अनुभाग में ट्रैक किए जाते हैं।",
                ),
              style = MaterialTheme.typography.bodySmall,
              color = TurqTextSecondary,
            )
          }
        }
      } else {
        items(filteredOrders, key = { it.id }) { order ->
          BuyOrderCard(
            order = order,
            onCopyPaymentCode = { code ->
              clipboard.setText(AnnotatedString(code))
              onShowMessage("Payment code copied: $code")
            },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun BuyOrderCard(
  order: BuyOrderRecord,
  onCopyPaymentCode: (String) -> Unit,
) {
  val (pillBg, pillFg, pillBorder) =
    when (order.status) {
      BuyOrderStatus.COMPLETED,
      BuyOrderStatus.SUCCESS -> Triple(TurqSuccessBg, TurqSuccess, TurqBorder)
      BuyOrderStatus.FAILED -> Triple(PnpErrorBg, PnpError, PnpError.copy(alpha = 0.35f))
    }

  PnpCard(
    useTurquoiseTheme = true,
    modifier = Modifier.testTag("buy_order_card_${order.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = order.orderCode,
          style =
            MaterialTheme.typography.titleSmall.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
          color = TurqTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = order.createdAtLabel,
          style = MaterialTheme.typography.bodySmall,
          color = TurqTextSecondary,
        )
      }
      Surface(
        shape = RoundedCornerShape(50),
        color = pillBg,
        border = BorderStroke(1.dp, pillBorder),
      ) {
        Text(
          text = order.status.localizedLabel(),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = pillFg,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    HorizontalDivider(color = TurqBorder)
    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BuyOrderMetricTile(
        label = t("Total Price", "कुल मूल्य"),
        value = formatInr(order.totalPriceInr),
        valueColor = TurqTextPrimary,
        modifier = Modifier.weight(1f),
      )
      BuyOrderMetricTile(
        label = t("Cashback", "कैशबैक"),
        value = formatInr(order.cashbackInr),
        valueColor = TurqIcon,
        modifier = Modifier.weight(1f),
      )
      BuyOrderMetricTile(
        label = t("Total Get", "कुल प्राप्ति"),
        value = formatInr(order.totalGetInr),
        valueColor = if (order.status == BuyOrderStatus.FAILED) PnpError else TurqSuccess,
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TurqBackgroundSecondary)
          .border(1.dp, TurqBorder, RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = t("Payment Code", "भुगतान कोड"),
          style = MaterialTheme.typography.labelSmall,
          color = TurqTextSecondary,
        )
        Text(
          text = order.paymentCode,
          style =
            MaterialTheme.typography.bodyMedium.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.SemiBold,
            ),
          color = TurqTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      OutlinedButton(
        onClick = { onCopyPaymentCode(order.paymentCode) },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, RedBorder),
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = BlackCard,
            contentColor = WhiteText,
          ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier.heightIn(min = 38.dp).testTag("buy_order_copy_${order.id}"),
      ) {
        Icon(
          imageVector = Icons.Default.ContentCopy,
          contentDescription = t("Copy Payment Code", "भुगतान कोड कॉपी करें"),
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(t("Copy", "कॉपी"), style = MaterialTheme.typography.labelSmall)
      }
    }
  }
}

@Composable
private fun BuyOrderMetricTile(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .background(TurqSoft)
        .border(1.dp, TurqBorder, RoundedCornerShape(10.dp))
        .padding(8.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TurqTextSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      style =
        MaterialTheme.typography.labelLarge.copy(
          fontFamily = JetBrainsMono,
          fontWeight = FontWeight.Bold,
        ),
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
