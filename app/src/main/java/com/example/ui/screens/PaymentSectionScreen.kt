package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.ORDER_LIST_COUNT
import com.example.model.PAYMENT_SECTION_GROUPS
import com.example.model.PaymentSectionOrder
import com.example.model.PnpUiState
import com.example.model.getPaymentSectionOrders
import com.example.ui.components.formatInr
import com.example.ui.i18n.t
import com.example.ui.theme.JetBrainsMono

private val PayBgCream = Color(0xFFFFFFFF)
private val PayOrangeStart = Color(0xFF080808)
private val PayOrangeEnd = Color(0xFF99001A)
private val PayOrangeActive = Color(0xFFE60026)
private val PayNoticeBg = Color(0xFFFFF0F2)
private val PayNoticeText = Color(0xFF171717)
private val PayTabInactive = Color(0xFFFFF0F2)
private val PayTabInactiveText = Color(0xFF99001A)
private val PayRateBg = Color(0xFFFFE1E6)
private val PayRateText = Color(0xFF99001A)
private val PayRewardOrange = Color(0xFFE60026)
private val PayCashbackGreen = Color(0xFF16A34A)
private val PayDividerOrange = Color(0xFFFF4D5A)
private val PayFinalBg = Color(0xFFFFF0F2)
private val PaySummaryBg = Color(0xFFFFF0F2)
private val PaySummaryHighlight = Color(0xFFE60026)
private val PayDarkInk = Color(0xFF171717)

@Composable
fun PaymentSectionScreen(
  state: PnpUiState,
  onReceiveOrder: (PaymentSectionOrder) -> Unit,
  onOpenHistory: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableIntStateOf(0) }
  val safeTab = selectedTab.coerceIn(0, PAYMENT_SECTION_GROUPS.lastIndex)
  val currentGroup = PAYMENT_SECTION_GROUPS[safeTab]
  val sectionOrders = remember(safeTab) { getPaymentSectionOrders(safeTab).take(ORDER_LIST_COUNT) }
  val selectedCount =
    remember(state.selectedPaymentOrderIds, safeTab) {
      state.selectedPaymentOrderIds.count { it.startsWith("$safeTab-") }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(PayBgCream),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    // Blue Gradient Header with Support Link
    item {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(Brush.linearGradient(listOf(PayOrangeStart, PayOrangeEnd)))
            .padding(horizontal = 16.dp, vertical = 16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(44.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color.White.copy(alpha = 0.22f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = t("Payment Section", "भुगतान अनुभाग"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
              )
              Text(
                text = t("Receive Your Orders & Earn Rewards", "अपने ऑर्डर प्राप्त करें और इनाम कमाएं"),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.95f),
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.5.dp, Color.White),
            modifier =
              Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  runCatching {
                    val intent =
                      Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/Pnpsupport24hour")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                      }
                    context.startActivity(intent)
                  }.onFailure {
                    onShowMessage("Telegram support: @Pnpsupport24hour")
                  }
                }
                .testTag("payment_support_button"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Default.SupportAgent,
                contentDescription = t("Support", "सहायता"),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = t("Support", "सहायता"),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
              )
            }
          }
        }
      }
    }

    // Wallet Warning Notice Strip
    item {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(PayNoticeBg)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Warning,
          contentDescription = null,
          tint = PayRewardOrange,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = t(
            "Please use PhonePe, Navi, Google Pay, MobiKwik, Paytm, Freecharge or Money View wallet!",
            "कृपया PhonePe, Navi, Google Pay, MobiKwik, Paytm, Freecharge या Money View वॉलेट का उपयोग करें!",
          ),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = PayNoticeText,
          textAlign = TextAlign.Center,
        )
      }
    }

    // Quick History Switcher Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.End,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color.White,
          border = BorderStroke(1.dp, PayDividerOrange),
          modifier =
            Modifier
              .clip(RoundedCornerShape(50))
              .clickable(onClick = onOpenHistory)
              .testTag("payment_open_history_button"),
        ) {
          Text(
            text = t("Transaction History →", "लेनदेन इतिहास →"),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = PayRewardOrange,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }

    // Amount Range Tabs
    item {
      val groupRows = remember { PAYMENT_SECTION_GROUPS.chunked(3) }
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        groupRows.forEachIndexed { rowIdx, rowGroups ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            rowGroups.forEachIndexed { colIdx, group ->
              val index = rowIdx * 3 + colIdx
              val isSelected = safeTab == index
              Surface(
                shape = RoundedCornerShape(25.dp),
                color = if (isSelected) PayOrangeActive else PayTabInactive,
                modifier =
                  Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .clickable { selectedTab = index }
                    .testTag("payment_section_tab_$index"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = group.name,
                    style =
                      MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                      ),
                    color = if (isSelected) Color.White else PayTabInactiveText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (isSelected) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                      imageVector = Icons.Default.KeyboardArrowDown,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Section Title Gradient Bar + 5.2% Cashback Badge
    item {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(PayOrangeStart, PayOrangeEnd)))
            .padding(horizontal = 14.dp, vertical = 12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Star,
              contentDescription = null,
              tint = PayRateBg,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${currentGroup.name.replace("-", " - ")} ${t("Orders", "ऑर्डर")}",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
              modifier = Modifier.testTag("payment_section_header"),
            )
          }

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = PayRateBg,
          ) {
            Text(
              text = t("$CASHBACK_RATE_PERCENT% Cashback", "$CASHBACK_RATE_PERCENT% कैशबैक"),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = PayRateText,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }
    }

    // Strictly Three Order Cards (₹1,000, ₹2,000, ₹3,500)
    itemsIndexed(sectionOrders, key = { _, order -> order.id }) { index, order ->
      PaymentSectionOrderCard(
        index = index + 1,
        order = order,
        isSelected = order.id in state.selectedPaymentOrderIds,
        onReceive = { onReceiveOrder(order) },
      )
    }

    // Summary Footer Card
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = PaySummaryBg,
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("payment_section_summary"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
          horizontalArrangement = Arrangement.SpaceAround,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PaymentSummaryColumn(
            label = t("Total Orders", "कुल ऑर्डर"),
            value = sectionOrders.size.toString(),
            valueColor = PaySummaryHighlight,
          )
          PaymentSummaryColumn(
            label = t("Selected Orders", "चयनित ऑर्डर"),
            value = selectedCount.toString(),
            valueColor = PaySummaryHighlight,
          )
          PaymentSummaryColumn(
            label = t("Cashback Rate", "कैशबैक दर"),
            value = "$CASHBACK_RATE_PERCENT%",
            valueColor = PayCashbackGreen,
          )
        }
      }
    }
  }
}

@Composable
private fun PaymentSectionOrderCard(
  index: Int,
  order: PaymentSectionOrder,
  isSelected: Boolean,
  onReceive: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color.White,
    shadowElevation = 3.dp,
    border =
      if (isSelected) BorderStroke(1.5.dp, Color(0xFFFF0000))
      else BorderStroke(1.dp, Color(0xFFFF4D5A)),
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 5.dp)
        .testTag("payment_order_card_${order.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Circular index badge
      Box(
        modifier = Modifier.size(42.dp).clip(CircleShape).background(PayOrangeActive),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = index.toString(),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      // Order details
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "${t("Order amount", "ऑर्डर राशि")}: ${formatInr(order.amount)}",
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
          color = PayDarkInk,
        )
        Text(
          text = "${t("Order quantity", "ऑर्डर संख्या")}: ${order.quantity}",
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFF4B5563),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.CardGiftcard,
            contentDescription = null,
            tint = PayRewardOrange,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${t("Reward", "इनाम")}: ${formatInr(order.cashback)}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = PayRewardOrange,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = PayCashbackGreen,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${t("Cashback", "कैशबैक")} ($CASHBACK_RATE_PERCENT%): ${formatInr(order.cashback)}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = PayCashbackGreen,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      // Blue divider
      Box(
        modifier =
          Modifier
            .width(2.dp)
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .background(PayDividerOrange)
      )

      Spacer(modifier = Modifier.width(8.dp))

      // Receive button + Final INR pill
      Column(
        modifier = Modifier.width(124.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(30.dp))
              .background(Brush.horizontalGradient(listOf(Color(0xFFFF3333), Color(0xFF990000))))
              .clickable(onClick = onReceive)
              .testTag("payment_receive_${order.id}"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Text(
              text = if (isSelected) t("Received", "प्राप्त") else t("Receive", "प्राप्त करें"),
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
            )
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(20.dp),
          color = PayFinalBg,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "${t("Final", "अंतिम")}: ${formatInr(order.finalAmount)} INR",
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
              ),
            color = PayRewardOrange,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PaymentSummaryColumn(
  label: String,
  value: String,
  valueColor: Color,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = Color(0xFF4B5563),
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = value,
      style =
        MaterialTheme.typography.titleLarge.copy(
          fontFamily = JetBrainsMono,
          fontWeight = FontWeight.ExtraBold,
        ),
      color = valueColor,
    )
  }
}
