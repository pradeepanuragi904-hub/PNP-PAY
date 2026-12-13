package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CurrencyType
import com.example.model.OrderHistoryBadgeStatus
import com.example.model.OrderHistoryEntry
import com.example.model.OrderHistoryFilter
import com.example.model.OrderHistoryTab
import com.example.model.PnpUiState
import com.example.model.buildOrderHistoryEntries
import com.example.ui.components.PnpCard
import com.example.ui.i18n.isHindi
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedPillLabel
import com.example.ui.i18n.localizedSubLabel
import com.example.ui.i18n.t
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.TurqBackground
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
import com.example.ui.theme.TurqWalletEnd
import com.example.ui.theme.TurqWalletStart
import java.io.File

import com.example.ui.theme.LightRedBackground
import com.example.ui.theme.RedBorder
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPremium

private val NoticeBg = LightRedBackground
private val NoticeBorder = RedBorder
private val NoticeBluePill = RedDark
private val StatusYellowPill = Color(0xFFF97316)
private val StatusReviewBlue = RedPremium
private val StatusSuccessGreen = Color(0xFF16A34A)
private val StatusFailedRed = Color(0xFFEF233C)

@Composable
fun OrderHistoryScreen(
  state: PnpUiState,
  onOpenOrderDetail: (String) -> Unit,
  onOpenMessages: () -> Unit,
  onOpenProfile: () -> Unit,
  onSelectOrderByCode: (String) -> Boolean,
  onSelectUsdtOrderByCode: (String) -> Boolean = { false },
  onOpenUsdtOrderDetail: (String) -> Unit = {},
  onCopyOrderId: (String) -> Unit = {},
) {
  var selectedTab by remember { mutableStateOf(OrderHistoryTab.RECEIVED) }
  var selectedFilter by remember { mutableStateOf(OrderHistoryFilter.ALL) }

  val allEntries =
    remember(state.orders, state.transactions, state.usdtDeposits, state.buyOrders) {
      buildOrderHistoryEntries(
        orders = state.orders,
        transactions = state.transactions,
        usdtDeposits = state.usdtDeposits,
        buyOrders = state.buyOrders,
      )
    }

  val filteredEntries =
    remember(allEntries, selectedTab, selectedFilter) {
      allEntries.filter { entry ->
        entry.tab == selectedTab &&
          (selectedFilter == OrderHistoryFilter.ALL || entry.badgeStatus.filterGroup == selectedFilter)
      }
    }

  val avatarFile = remember(state.profile.avatarPath) {
    state.profile.avatarPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
  }

  Column(modifier = Modifier.fillMaxSize().background(TurqBackground)) {
    // Top Brand Header (Profile Icon, Centered PNP Pay, Notifications Bell)
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(
        modifier =
          Modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(1.5.dp, TurqPrimary, CircleShape)
            .clickable(onClick = onOpenProfile)
            .testTag("order_history_profile_button"),
        contentAlignment = Alignment.Center,
      ) {
        if (avatarFile != null) {
          AsyncImage(
            model = avatarFile,
            contentDescription = t("Profile", "प्रोफ़ाइल"),
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.img_user_avatar),
            error = painterResource(id = R.drawable.img_user_avatar),
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        } else {
          Image(
            painter = painterResource(id = R.drawable.img_user_avatar),
            contentDescription = t("Profile", "प्रोफ़ाइल"),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(26.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(Brush.linearGradient(listOf(TurqHeaderStart, TurqHeaderEnd))),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "P",
            color = Color.White,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
          )
        }
        Text(
          text = "PNP",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
          color = TurqTextPrimary,
        )
        Text(
          text = "Pay",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = TurqPrimary,
        )
      }

      IconButton(
        onClick = onOpenMessages,
        modifier = Modifier.size(48.dp).testTag("order_history_notifications_button"),
      ) {
        BadgedBox(
          badge = {
            if (state.unreadMessageCount > 0) {
              Badge(containerColor = PnpError) {
                Text(
                  text = state.unreadMessageCount.toString(),
                  color = Color.White,
                  style = MaterialTheme.typography.labelSmall,
                )
              }
            }
          }
        ) {
          Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = t("Notifications", "सूचनाएँ"),
            tint = TurqTextPrimary,
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Order History Turquoise Gradient Banner
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color.Transparent,
          shadowElevation = 0.dp,
          modifier =
            Modifier
              .fillMaxWidth()
              .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = TurqCardShadow.copy(alpha = 0.34f),
                spotColor = TurqCardShadow.copy(alpha = 0.34f),
              ),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(TurqHeaderStart, TurqHeaderEnd)))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color.White.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.ReceiptLong,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
              modifier =
                Modifier
                  .width(1.dp)
                  .height(38.dp)
                  .background(Color.White.copy(alpha = 0.45f)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = t("Order History", "ऑर्डर इतिहास"),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.testTag("order_history_banner_title"),
              )
              Text(
                text = t("Your orders details here", "आपके ऑर्डर का विवरण यहाँ है"),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.92f),
              )
            }
          }
        }
      }

      // IMPORTANT NOTICE Banner
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = NoticeBg,
          border = BorderStroke(1.2.dp, NoticeBorder),
          modifier = Modifier.fillMaxWidth().testTag("order_history_important_notice"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(NoticeBluePill),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Surface(
                shape = RoundedCornerShape(50),
                color = NoticeBluePill,
              ) {
                Text(
                  text = t("IMPORTANT NOTICE", "महत्वपूर्ण सूचना"),
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.ExtraBold,
                      fontSize = 10.sp,
                    ),
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  t(
                    "Failed orders will not be charged. Any deducted amount will be refunded automatically.",
                    "विफल ऑर्डर पर कोई शुल्क नहीं लगेगा। कोई भी कटी हुई राशि स्वतः वापस कर दी जाएगी।",
                  ),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = TurqTextPrimary,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
              imageVector = Icons.Default.VerifiedUser,
              contentDescription = t("Protected Refund Policy", "सुरक्षित रिफंड नीति"),
              tint = StatusSuccessGreen,
              modifier = Modifier.size(30.dp),
            )
          }
        }
      }

      // Received History / Purchase History Two Tabs
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OrderHistoryTabButton(
            label = OrderHistoryTab.RECEIVED.localizedLabel(),
            icon = Icons.Default.SouthEast,
            selected = selectedTab == OrderHistoryTab.RECEIVED,
            tag = "order_history_tab_received",
            modifier = Modifier.weight(1f),
            onClick = { selectedTab = OrderHistoryTab.RECEIVED },
          )
          OrderHistoryTabButton(
            label = OrderHistoryTab.PURCHASE.localizedLabel(),
            icon = Icons.Default.ShoppingCart,
            selected = selectedTab == OrderHistoryTab.PURCHASE,
            tag = "order_history_tab_purchase",
            modifier = Modifier.weight(1f),
            onClick = { selectedTab = OrderHistoryTab.PURCHASE },
          )
        }
      }

      // 4 Filters: All, Pending, Success, Failed
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          items(OrderHistoryFilter.entries) { filter ->
            val selected = selectedFilter == filter
            FilterChip(
              selected = selected,
              onClick = { selectedFilter = filter },
              label = {
                Text(
                  text = filter.localizedLabel(),
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
              },
              shape = RoundedCornerShape(50),
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = TurqSoft,
                  labelColor = TurqTextPrimary,
                  selectedContainerColor = TurqHeaderStart,
                  selectedLabelColor = Color.White,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = TurqBorder,
                  selectedBorderColor = TurqHeaderStart,
                ),
              modifier =
                Modifier
                  .heightIn(min = 40.dp)
                  .testTag("order_history_filter_${filter.name}"),
            )
          }
        }
      }

      if (filteredEntries.isEmpty()) {
        item {
          PnpCard(useTurquoiseTheme = true) {
            Text(
              text =
                if (isHindi()) "कोई ${selectedTab.localizedLabel()} ऑर्डर नहीं मिला"
                else "No ${selectedTab.label.lowercase()} orders found",
              style = MaterialTheme.typography.titleMedium,
              color = TurqTextPrimary,
              modifier = Modifier.testTag("order_history_empty"),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                t(
                  "Try another filter or switch between Received and Purchase tabs to inspect your orders.",
                  "अपने ऑर्डर देखने के लिए कोई अन्य फ़िल्टर आज़माएँ या प्राप्त और खरीद टैब के बीच स्विच करें।",
                ),
              style = MaterialTheme.typography.bodySmall,
              color = TurqTextSecondary,
            )
          }
        }
      } else {
        items(filteredEntries, key = { it.id }) { entry ->
          OrderHistoryEntryCard(
            entry = entry,
            onCopyOrderId = onCopyOrderId,
            onClick = {
              if (entry.isClickableOrder) {
                if (entry.currency == CurrencyType.USDT) {
                  if (onSelectUsdtOrderByCode(entry.orderCode)) {
                    onOpenUsdtOrderDetail(entry.orderCode)
                  }
                } else if (onSelectOrderByCode(entry.orderCode)) {
                  onOpenOrderDetail(entry.orderCode)
                } else if (onSelectUsdtOrderByCode(entry.orderCode)) {
                  onOpenUsdtOrderDetail(entry.orderCode)
                }
              }
            },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun OrderHistoryTabButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  tag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val bgBrush =
    if (selected) {
      Brush.horizontalGradient(listOf(TurqWalletStart, TurqWalletEnd))
    } else {
      Brush.horizontalGradient(listOf(TurqSoft, TurqSoft))
    }
  Box(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .shadow(
          elevation = if (selected) 8.dp else 0.dp,
          shape = RoundedCornerShape(50),
          ambientColor = TurqCardShadow.copy(alpha = 0.35f),
          spotColor = TurqCardShadow.copy(alpha = 0.35f),
        )
        .clip(RoundedCornerShape(50))
        .background(bgBrush)
        .border(
          width = 1.dp,
          color = if (selected) Color.Transparent else TurqBorder,
          shape = RoundedCornerShape(50),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp)
        .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) Color.White else TurqTextPrimary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = if (selected) Color.White else TurqTextPrimary,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun OrderHistoryEntryCard(
  entry: OrderHistoryEntry,
  onCopyOrderId: (String) -> Unit,
  onClick: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  PnpCard(
    useTurquoiseTheme = true,
    onClick = if (entry.isClickableOrder) onClick else null,
    modifier = Modifier.testTag("order_history_card_${entry.orderCode}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(TurqSoft)
            .border(1.dp, TurqBorder, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "#",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
          color = TurqIcon,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "${t("Order ID", "ऑर्डर आईडी")}: #${entry.orderCode}",
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
              ),
            color = TurqTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          IconButton(
            onClick = {
              clipboard.setText(AnnotatedString(entry.orderCode))
              onCopyOrderId(entry.orderCode)
            },
            modifier = Modifier.size(30.dp).testTag("order_history_copy_${entry.orderCode}"),
          ) {
            Icon(
              imageVector = Icons.Default.ContentCopy,
              contentDescription = t(
                "Copy Order ID ${entry.orderCode}",
                "ऑर्डर आईडी ${entry.orderCode} कॉपी करें",
              ),
              tint = TurqIcon,
              modifier = Modifier.size(14.dp),
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "${t("Amount", "राशि")}: ",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = TurqTextPrimary,
          )
          Text(
            text = entry.amountLabel,
            style =
              MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
              ),
            color = TurqIcon,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.CalendarMonth,
              contentDescription = null,
              tint = TurqTextSecondary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = entry.dateDdMmYyyy,
              style = MaterialTheme.typography.labelSmall,
              color = TurqTextSecondary,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.AccessTime,
              contentDescription = null,
              tint = TurqTextSecondary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = entry.timeHhMm,
              style = MaterialTheme.typography.labelSmall,
              color = TurqTextSecondary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))
      Box(
        modifier =
          Modifier
            .width(1.dp)
            .height(52.dp)
            .background(TurqBorder),
      )
      Spacer(modifier = Modifier.width(10.dp))

      OrderHistoryStatusColumn(badgeStatus = entry.badgeStatus)
    }
  }
}

@Composable
private fun OrderHistoryStatusColumn(badgeStatus: OrderHistoryBadgeStatus) {
  val (pillBg, pillFg, icon, subColor) =
    when (badgeStatus) {
      OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT ->
        Quadruple(StatusYellowPill, Color.White, Icons.Default.AccessTime, Color(0xFFEA580C))
      OrderHistoryBadgeStatus.UNDER_REVIEW ->
        Quadruple(StatusReviewBlue, Color.White, Icons.Default.Search, StatusReviewBlue)
      OrderHistoryBadgeStatus.SUCCESS ->
        Quadruple(StatusSuccessGreen, Color.White, Icons.Default.Check, StatusSuccessGreen)
      OrderHistoryBadgeStatus.FAILED ->
        Quadruple(StatusFailedRed, Color.White, Icons.Default.Close, StatusFailedRed)
    }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
    modifier = Modifier.width(114.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(50),
      color = pillBg,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(16.dp)
              .clip(CircleShape)
              .background(Color.White),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = pillBg,
            modifier = Modifier.size(11.dp),
          )
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = badgeStatus.localizedPillLabel(),
          color = pillFg,
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
            ),
          maxLines = 1,
        )
      }
    }

    Text(
      text = badgeStatus.localizedSubLabel(),
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
      color = subColor,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

private data class Quadruple<A, B, C, D>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
)
