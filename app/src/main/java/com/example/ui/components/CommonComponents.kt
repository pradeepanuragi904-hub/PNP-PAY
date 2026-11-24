package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.OrderStatus
import com.example.model.TxStatus
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackgroundSecondary
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenLight
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpPending
import com.example.ui.theme.PnpPendingBg
import com.example.ui.theme.PnpSuccess
import com.example.ui.theme.PnpSuccessBg
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary

object PnpRoutes {
  const val HOME = "home"
  const val PAYMENT = "payment"
  const val ORDER = "order"
  const val STATISTICS = "statistics"
  const val ACCOUNT = "account"
  const val TEAM = "team"
  const val CASHBACK = "cashback"
  const val SCORE = "score"
  const val MESSAGES = "messages"
  const val TUTORIALS = "tutorials"
}

fun formatInr(amount: Double): String = "₹${String.format("%,.2f", amount)}"

fun formatUsdt(amount: Double): String = "${String.format("%,.2f", amount)} USDT"

fun formatCountdown(seconds: Int): String {
  val safe = seconds.coerceAtLeast(0)
  val mins = safe / 60
  val secs = safe % 60
  return String.format("%02d:%02d", mins, secs)
}

@Composable
fun DemoBadge(
  text: String = "PREVIEW",
  modifier: Modifier = Modifier,
  darkBackdrop: Boolean = false,
) {
  val bg = if (darkBackdrop) Color.White.copy(alpha = 0.2f) else PnpGreenSoft
  val fg = if (darkBackdrop) Color.White else PnpGreenDark
  val border = if (darkBackdrop) Color.White.copy(alpha = 0.45f) else PnpGreenBorder
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.dp, border),
  ) {
    Text(
      text = text,
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun PnpTopBar(
  title: String,
  onBack: (() -> Unit)? = null,
  showDemoBadge: Boolean = true,
  actions: @Composable RowScope.() -> Unit = {},
) {
  Surface(
    color = PnpCardWhite,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (onBack != null) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).testTag("back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = PnpTextPrimary,
            )
          }
        } else {
          Spacer(modifier = Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = PnpTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (showDemoBadge) {
            Spacer(modifier = Modifier.height(2.dp))
            DemoBadge(text = "DEMO • PREVIEW MODE")
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          content = actions,
        )
      }
      HorizontalDivider(color = PnpGreenBorder)
    }
  }
}

@Composable
fun PnpCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  containerColor: Color = PnpCardWhite,
  borderColor: Color? = PnpGreenBorder,
  content: @Composable ColumnScope.() -> Unit,
) {
  Card(
    modifier =
      modifier
        .fillMaxWidth()
        .then(
          if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = borderColor?.let { BorderStroke(1.dp, it) },
  ) {
    Column(modifier = Modifier.padding(16.dp), content = content)
  }
}

@Composable
fun StatusPill(status: TxStatus) {
  val (bg, fg, border) =
    when (status) {
      TxStatus.SUCCESS -> Triple(PnpSuccessBg, PnpSuccess, PnpGreenBorder)
      TxStatus.FAILED -> Triple(PnpErrorBg, PnpError, PnpError.copy(alpha = 0.35f))
      TxStatus.PENDING -> Triple(PnpPendingBg, PnpPending, PnpGreenBorder)
    }
  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.dp, border),
  ) {
    Text(
      text = status.label,
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun OrderStatusPill(status: OrderStatus) {
  val (bg, fg, border) =
    when (status) {
      OrderStatus.AWAITING_PAYMENT -> Triple(PnpGreenSoft, PnpGreenDark, PnpGreenBorder)
      OrderStatus.PENDING_REVIEW -> Triple(PnpGreenLight, PnpGreenDark, PnpGreenBorder)
      OrderStatus.COMPLETED -> Triple(PnpSuccessBg, PnpSuccess, PnpGreenBorder)
      OrderStatus.CANCELLED -> Triple(PnpErrorBg, PnpError, PnpError.copy(alpha = 0.35f))
    }
  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.dp, border),
  ) {
    Text(
      text = status.label,
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun CopyableFieldRow(
  label: String,
  value: String,
  testTag: String,
  onCopied: (String) -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(PnpBackgroundSecondary)
        .border(1.dp, PnpGreenBorder, RoundedCornerShape(12.dp))
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = PnpTextSecondary,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style =
          MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Medium,
          ),
        color = PnpTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    OutlinedButton(
      onClick = {
        clipboard.setText(AnnotatedString(value))
        onCopied("$label copied")
      },
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, PnpGreen),
      colors =
        ButtonDefaults.outlinedButtonColors(
          containerColor = PnpCardWhite,
          contentColor = PnpGreen,
        ),
      modifier = Modifier.height(36.dp).testTag(testTag),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
    ) {
      Icon(
        imageVector = Icons.Default.ContentCopy,
        contentDescription = "Copy $label",
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(text = "Copy", style = MaterialTheme.typography.labelSmall)
    }
  }
}

private data class BottomNavTab(
  val route: String,
  val label: String,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
  val tag: String,
)

private val mainTabs =
  listOf(
    BottomNavTab(
      PnpRoutes.HOME,
      "Home",
      Icons.Filled.Home,
      Icons.Outlined.Home,
      "nav_home",
    ),
    BottomNavTab(
      PnpRoutes.PAYMENT,
      "Payment",
      Icons.Filled.AccountBalanceWallet,
      Icons.Outlined.AccountBalanceWallet,
      "nav_payment",
    ),
    BottomNavTab(
      PnpRoutes.ORDER,
      "Order",
      Icons.Filled.ReceiptLong,
      Icons.Filled.ReceiptLong,
      "nav_center_order",
    ),
    BottomNavTab(
      PnpRoutes.STATISTICS,
      "Statistics",
      Icons.Filled.BarChart,
      Icons.Outlined.BarChart,
      "nav_statistics",
    ),
    BottomNavTab(
      PnpRoutes.ACCOUNT,
      "My Account",
      Icons.Filled.Person,
      Icons.Outlined.Person,
      "nav_account",
    ),
  )

@Composable
fun PnpBottomBar(
  currentRoute: String?,
  onNavigate: (String) -> Unit,
) {
  Surface(
    color = PnpCardWhite,
    shadowElevation = 10.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      HorizontalDivider(color = PnpGreenBorder)
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(74.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround,
      ) {
        mainTabs.forEachIndexed { index, tab ->
          val isSelected = currentRoute == tab.route
          if (index == 2) {
            // Larger & highlighted center Order icon
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
              modifier =
                Modifier
                  .weight(1f)
                  .clickable { onNavigate(tab.route) }
                  .testTag(tab.tag),
            ) {
              Box(
                modifier =
                  Modifier
                    .offset(y = (-6).dp)
                    .size(54.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                      Brush.linearGradient(listOf(PnpGreen, PnpGreenDark))
                    )
                    .border(
                      width = if (isSelected) 2.5.dp else 1.5.dp,
                      color = if (isSelected) PnpGreenLight else Color.White,
                      shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = tab.activeIcon,
                  contentDescription = tab.label,
                  tint = Color.White,
                  modifier = Modifier.size(26.dp),
                )
              }
              Text(
                text = tab.label,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                  ),
                color = if (isSelected) PnpGreen else PnpTextSecondary,
                maxLines = 1,
                modifier = Modifier.offset(y = (-4).dp),
              )
            }
          } else {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
              modifier =
                Modifier
                  .weight(1f)
                  .height(58.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onNavigate(tab.route) }
                  .testTag(tab.tag),
            ) {
              Box(
                modifier =
                  Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) PnpGreenLight else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                  contentDescription = tab.label,
                  tint = if (isSelected) PnpGreen else PnpTextSecondary,
                  modifier = Modifier.size(22.dp),
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = tab.label,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 10.sp,
                  ),
                color = if (isSelected) PnpGreen else PnpTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun PnpNavigationRail(
  currentRoute: String?,
  onNavigate: (String) -> Unit,
) {
  NavigationRail(
    containerColor = PnpCardWhite,
    modifier = Modifier.border(1.dp, PnpGreenBorder),
  ) {
    Spacer(modifier = Modifier.height(16.dp))
    mainTabs.forEach { tab ->
      val isSelected = currentRoute == tab.route
      NavigationRailItem(
        selected = isSelected,
        onClick = { onNavigate(tab.route) },
        icon = {
          Icon(
            imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
            contentDescription = tab.label,
          )
        },
        label = { Text(tab.label, maxLines = 1) },
        colors =
          NavigationRailItemDefaults.colors(
            selectedIconColor = PnpGreen,
            selectedTextColor = PnpGreen,
            unselectedIconColor = PnpTextSecondary,
            unselectedTextColor = PnpTextSecondary,
            indicatorColor = PnpGreenLight,
          ),
        modifier = Modifier.testTag(tab.tag),
      )
    }
  }
}

@Composable
fun PnpConfirmDialog(
  title: String,
  message: String,
  confirmLabel: String,
  isDestructive: Boolean = false,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = PnpCardWhite,
    titleContentColor = PnpTextPrimary,
    textContentColor = PnpTextSecondary,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = if (isDestructive) PnpError else PnpGreen,
            contentColor = Color.White,
          ),
        modifier = Modifier.testTag("dialog_confirm_button"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, PnpGreen),
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = PnpCardWhite,
            contentColor = PnpGreen,
          ),
        modifier = Modifier.testTag("dialog_cancel_button"),
      ) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun LoadingOverlay(isLoading: Boolean, message: String) {
  if (!isLoading) return
  Dialog(onDismissRequest = {}) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = PnpCardWhite,
      border = BorderStroke(1.dp, PnpGreenBorder),
      shadowElevation = 6.dp,
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        CircularProgressIndicator(color = PnpGreen)
        Text(
          text = message.ifBlank { "Processing..." },
          style = MaterialTheme.typography.bodyMedium,
          color = PnpTextPrimary,
        )
      }
    }
  }
}
