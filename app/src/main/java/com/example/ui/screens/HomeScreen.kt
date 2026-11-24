package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CurrencyType
import com.example.model.DemoTransaction
import com.example.model.PnpUiState
import com.example.model.PromoBanner
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpRoutes
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatUsdt
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpBackgroundSecondary
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenDeep
import com.example.ui.theme.PnpGreenLight
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary

@Composable
fun HomeScreen(
  state: PnpUiState,
  onNavigate: (String) -> Unit,
  onOpenUsdtPayments: () -> Unit,
  onDeposit: (Double, String) -> Unit,
  onWithdraw: (Double, String) -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  var showDepositDialog by remember { mutableStateOf(false) }
  var showWithdrawDialog by remember { mutableStateOf(false) }
  var showSupportDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(PnpBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top Header: Avatar, Username, User ID, Notification icon, Customer support icon
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_user_avatar),
          contentDescription = "User profile avatar",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier
              .size(48.dp)
              .clip(CircleShape)
              .border(2.dp, PnpGreen, CircleShape)
              .clickable { onNavigate(PnpRoutes.ACCOUNT) }
              .testTag("home_profile_avatar"),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = state.profile.displayName,
              style = MaterialTheme.typography.titleMedium,
              color = PnpTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(6.dp))
            DemoBadge(text = "PREVIEW")
          }
          Spacer(modifier = Modifier.height(2.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                  clipboard.setText(AnnotatedString(state.profile.userId))
                  onShowMessage("User ID ${state.profile.userId} copied")
                }
                .padding(vertical = 2.dp),
          ) {
            Text(
              text = "ID: ${state.profile.userId}",
              style =
                MaterialTheme.typography.bodySmall.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Medium,
                ),
              color = PnpTextSecondary,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = Icons.Default.ContentCopy,
              contentDescription = "Copy User ID",
              tint = PnpGreen,
              modifier = Modifier.size(13.dp),
            )
          }
        }
        IconButton(
          onClick = { showSupportDialog = true },
          modifier = Modifier.size(48.dp).testTag("home_support_button"),
        ) {
          Icon(
            imageVector = Icons.Default.SupportAgent,
            contentDescription = "Customer support",
            tint = PnpTextPrimary,
          )
        }
        IconButton(
          onClick = { onNavigate(PnpRoutes.MESSAGES) },
          modifier = Modifier.size(48.dp).testTag("home_notifications_button"),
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
              contentDescription = "Notifications",
              tint = PnpTextPrimary,
            )
          }
        }
      }
    }

    // Promotional Cashback Banner Carousel (Green Emerald Theme)
    item {
      PromoBannerCarousel(
        banners = state.banners,
        onBannerClick = { banner -> onNavigate(banner.targetRoute) },
      )
    }

    // Available Balance Card — Green Gradient, White Text, White Deposit & Withdrawal Buttons
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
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
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.AccountBalanceWallet,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Available Balance",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                )
              }
              DemoBadge(text = "NON-WITHDRAWABLE PREVIEW", darkBackdrop = true)
            }

            Column {
              Text(
                text = formatInr(state.previewBalanceInr),
                style =
                  MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "≈ ${formatUsdt(state.previewBalanceUsdt)} • Preview Balance Only",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Button(
                onClick = { showDepositDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = PnpCardWhite,
                    contentColor = PnpGreenDark,
                  ),
                modifier = Modifier.weight(1f).height(48.dp).testTag("home_deposit_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.ArrowDownward,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Deposit", style = MaterialTheme.typography.labelLarge)
              }

              Button(
                onClick = { showWithdrawDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = PnpCardWhite,
                    contentColor = PnpGreenDark,
                  ),
                modifier = Modifier.weight(1f).height(48.dp).testTag("home_withdrawal_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.ArrowUpward,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Withdrawal", style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }
      }
    }

    // 4 Quick Shortcuts: USDT, Task, Team, Order
    item {
      PnpCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          HomeShortcutButton(
            label = "USDT",
            icon = Icons.Default.CurrencyExchange,
            tag = "shortcut_usdt",
            modifier = Modifier.weight(1f),
            onClick = onOpenUsdtPayments,
          )
          HomeShortcutButton(
            label = "Task",
            icon = Icons.Default.TaskAlt,
            tag = "shortcut_task",
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(PnpRoutes.CASHBACK) },
          )
          HomeShortcutButton(
            label = "Team",
            icon = Icons.Default.Groups,
            tag = "shortcut_team",
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(PnpRoutes.TEAM) },
          )
          HomeShortcutButton(
            label = "Order",
            icon = Icons.Default.ReceiptLong,
            tag = "shortcut_order",
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(PnpRoutes.ORDER) },
          )
        }
      }
    }

    // Recent Transactions + See All button
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Recent Transactions",
            style = MaterialTheme.typography.titleLarge,
            color = PnpTextPrimary,
          )
          Text(
            text = "Sample preview ledger (backend required for live transfers)",
            style = MaterialTheme.typography.bodySmall,
            color = PnpTextSecondary,
          )
        }
        TextButton(
          onClick = { onNavigate(PnpRoutes.PAYMENT) },
          modifier = Modifier.testTag("home_see_all_button"),
        ) {
          Text(
            text = "See All",
            color = PnpGreen,
            style = MaterialTheme.typography.labelLarge,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = PnpGreen,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    items(state.transactions.take(4), key = { it.id }) { tx ->
      HomeTransactionRow(
        tx = tx,
        onClick = { onNavigate(PnpRoutes.PAYMENT) },
      )
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }

  if (showDepositDialog) {
    PreviewActionAmountDialog(
      title = "Request Deposit (Backend Required)",
      subtitle =
        "Submit a preview deposit request. Actual deposits and balance updates require a verified payment provider. Your preview balance stays ₹200.00.",
      actionLabel = "Log Preview Request",
      extraFieldLabel = "Preferred Method",
      defaultExtraValue = "UPI Preview",
      onConfirm = { amount, method ->
        showDepositDialog = false
        onDeposit(amount, method)
      },
      onDismiss = { showDepositDialog = false },
    )
  }

  if (showWithdrawDialog) {
    PreviewActionAmountDialog(
      title = "Withdrawal Eligibility Notice",
      subtitle =
        "The ₹200.00 shown is a non-withdrawable preview balance. Real payouts require an authorized backend and verified payment provider.",
      actionLabel = "Check Eligibility",
      extraFieldLabel = "Payout UPI Handle",
      defaultExtraValue = state.profile.payoutUpi,
      onConfirm = { amount, target ->
        showWithdrawDialog = false
        onWithdraw(amount, target)
      },
      onDismiss = { showWithdrawDialog = false },
    )
  }

  if (showSupportDialog) {
    AlertDialog(
      onDismissRequest = { showSupportDialog = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      icon = {
        Icon(
          imageVector = Icons.Default.SupportAgent,
          contentDescription = null,
          tint = PnpGreen,
          modifier = Modifier.size(32.dp),
        )
      },
      title = { Text("PNP Pay Customer Support") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Preview environment support desk for User ID ${state.profile.userId}.",
            style = MaterialTheme.typography.bodyMedium,
            color = PnpTextPrimary,
          )
          Text(
            text = "• Preview Balance: ₹200.00 (Non-withdrawable)\n• Backend Status: Frontend Preview Mode\n• Check Tutorials for step-by-step guides.",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showSupportDialog = false
            onNavigate(PnpRoutes.TUTORIALS)
          },
          colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = Color.White),
        ) {
          Text("Open Tutorials")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showSupportDialog = false },
          border = BorderStroke(1.dp, PnpGreen),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpGreen),
        ) {
          Text("Close")
        }
      },
    )
  }
}

@Composable
private fun PromoBannerCarousel(
  banners: List<PromoBanner>,
  onBannerClick: (PromoBanner) -> Unit,
) {
  if (banners.isEmpty()) return
  val pagerState = rememberPagerState(pageCount = { banners.size })

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    HorizontalPager(
      state = pagerState,
      pageSpacing = 12.dp,
      modifier = Modifier.fillMaxWidth().height(152.dp),
    ) { page ->
      val banner = banners[page]
      val gradientColors =
        if (banner.isPurpleTheme) listOf(PnpGreen, PnpGreenDark)
        else listOf(PnpGreenDark, PnpGreenDeep)

      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(gradientColors))
            .border(1.dp, PnpGreenBorder, RoundedCornerShape(20.dp))
            .clickable { onBannerClick(banner) }
            .testTag("promo_banner_$page")
      ) {
        // Subtle green-white decorative circles
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = size.height * 0.7f,
            center = Offset(size.width * 0.92f, size.height * 0.25f),
          )
          drawCircle(
            color = Color.White.copy(alpha = 0.06f),
            radius = size.height * 0.45f,
            center = Offset(size.width * 0.78f, size.height * 0.85f),
          )
        }

        Column(
          modifier = Modifier.fillMaxSize().padding(16.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          DemoBadge(text = banner.tag, darkBackdrop = true)
          Column(modifier = Modifier.fillMaxWidth(0.86f)) {
            Text(
              text = banner.title,
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = banner.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.9f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = PnpCardWhite,
          ) {
            Text(
              text = banner.ctaLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = PnpGreenDark,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.Center,
    ) {
      repeat(banners.size) { index ->
        val selected = pagerState.currentPage == index
        Box(
          modifier =
            Modifier
              .padding(horizontal = 3.dp)
              .height(6.dp)
              .width(if (selected) 20.dp else 6.dp)
              .clip(CircleShape)
              .background(if (selected) PnpGreen else PnpGreenBorder)
        )
      }
    }
  }
}

@Composable
private fun HomeShortcutButton(
  label: String,
  icon: ImageVector,
  tag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 8.dp)
        .testTag(tag),
  ) {
    Box(
      modifier =
        Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(PnpGreenSoft)
          .border(1.dp, PnpGreenBorder, RoundedCornerShape(14.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = PnpGreen,
        modifier = Modifier.size(24.dp),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = PnpTextPrimary,
      maxLines = 1,
    )
  }
}

@Composable
private fun HomeTransactionRow(
  tx: DemoTransaction,
  onClick: () -> Unit,
) {
  PnpCard(onClick = onClick) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(PnpGreenLight)
            .border(1.dp, PnpGreenBorder, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.AddCircleOutline,
          contentDescription = null,
          tint = PnpGreenDark,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = tx.title,
          style = MaterialTheme.typography.titleSmall,
          color = PnpTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${tx.orderCode} • ${tx.date}",
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
          color = PnpTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text =
            if (tx.currency == CurrencyType.INR) formatInr(tx.amount)
            else formatUsdt(tx.amount),
          style =
            MaterialTheme.typography.titleSmall.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
          color = PnpTextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        StatusPill(status = tx.status)
      }
    }
  }
}

@Composable
private fun PreviewActionAmountDialog(
  title: String,
  subtitle: String,
  actionLabel: String,
  extraFieldLabel: String,
  defaultExtraValue: String,
  onConfirm: (Double, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var amountText by remember { mutableStateOf("200") }
  var extraText by remember { mutableStateOf(defaultExtraValue) }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = PnpCardWhite,
    titleContentColor = PnpTextPrimary,
    textContentColor = PnpTextSecondary,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = it
            errorText = null
          },
          label = { Text("Amount (INR)") },
          singleLine = true,
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = PnpGreen,
              unfocusedBorderColor = PnpGreenBorder,
              focusedContainerColor = PnpBackgroundSecondary,
              unfocusedContainerColor = PnpBackgroundSecondary,
            ),
          keyboardOptions =
            androidx.compose.foundation.text.KeyboardOptions(
              keyboardType = KeyboardType.Number
            ),
          isError = errorText != null,
          modifier = Modifier.fillMaxWidth().testTag("dialog_amount_input"),
        )
        OutlinedTextField(
          value = extraText,
          onValueChange = {
            extraText = it
            errorText = null
          },
          label = { Text(extraFieldLabel) },
          singleLine = true,
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = PnpGreen,
              unfocusedBorderColor = PnpGreenBorder,
              focusedContainerColor = PnpBackgroundSecondary,
              unfocusedContainerColor = PnpBackgroundSecondary,
            ),
          modifier = Modifier.fillMaxWidth(),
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
          val parsed = amountText.toDoubleOrNull()
          when {
            parsed == null || parsed <= 0.0 -> errorText = "Enter a valid positive amount."
            parsed > 50000.0 -> errorText = "Amount exceeds preview limit (₹50,000)."
            extraText.isBlank() -> errorText = "$extraFieldLabel cannot be empty."
            else -> onConfirm(parsed, extraText.trim())
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = Color.White),
        modifier = Modifier.testTag("dialog_submit_amount"),
      ) {
        Text(actionLabel)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, PnpGreen),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpGreen),
      ) {
        Text("Cancel")
      }
    },
  )
}
