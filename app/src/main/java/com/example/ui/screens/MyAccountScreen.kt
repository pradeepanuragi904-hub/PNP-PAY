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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stars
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CurrencyType
import com.example.model.PnpUiState
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpConfirmDialog
import com.example.ui.components.PnpRoutes
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary
import com.example.ui.theme.PnpWhite

@Composable
fun MyAccountScreen(
  state: PnpUiState,
  onNavigate: (String) -> Unit,
  onCurrencyPreferenceChange: (CurrencyType) -> Unit,
  onResetPreviewData: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  var showResetDialog by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(title = "My Account")

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // User Profile Card (Avatar, Username, User ID, UPI info)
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
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_user_avatar),
                contentDescription = "Account avatar",
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color.White, CircleShape),
              )
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = state.profile.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  DemoBadge(text = "PREVIEW", darkBackdrop = true)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${state.profile.tierLabel} • ID: ${state.profile.userId}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                  color = Color.White.copy(alpha = 0.9f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "UPI: ${state.profile.payoutUpi}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                  color = Color.White.copy(alpha = 0.88f),
                )
              }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.2f),
                modifier =
                  Modifier.clickable {
                    clipboard.setText(AnnotatedString(state.profile.userId))
                    onShowMessage("User ID ${state.profile.userId} copied")
                  },
              ) {
                Icon(
                  imageVector = Icons.Default.ContentCopy,
                  contentDescription = "Copy User ID",
                  tint = Color.White,
                  modifier = Modifier.padding(8.dp).size(18.dp),
                )
              }
            }
          }
        }
      }

      // Balance Card showing ₹200 preview & Score Card
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PnpCard(
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(PnpRoutes.PAYMENT) },
          ) {
            Text(
              text = "Preview Balance",
              style = MaterialTheme.typography.labelSmall,
              color = PnpTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${formatInr(state.previewBalanceInr)} preview",
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = PnpGreen,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Non-withdrawable",
              style = MaterialTheme.typography.labelSmall,
              color = PnpTextSecondary,
            )
          }
          PnpCard(
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(PnpRoutes.SCORE) },
          ) {
            Text(
              text = "Score",
              style = MaterialTheme.typography.labelSmall,
              color = PnpTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${String.format("%,.0f", state.currentScore)} pts",
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = PnpTextPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Tap to manage",
              style = MaterialTheme.typography.labelSmall,
              color = PnpGreen,
            )
          }
        }
      }

      // PNP Pay Services Section
      item {
        PnpCard {
          Text(
            text = "PNP Pay Services",
            style = MaterialTheme.typography.titleMedium,
            color = PnpTextPrimary,
          )
          Spacer(modifier = Modifier.height(8.dp))
          AccountMenuRow(
            icon = Icons.Default.Stars,
            title = "Score",
            subtitle = "Score history, Change tier & Roll Out",
            tag = "account_menu_score",
            onClick = { onNavigate(PnpRoutes.SCORE) },
          )
          HorizontalDivider(color = PnpGreenBorder)
          AccountMenuRow(
            icon = Icons.Default.Notifications,
            title = "Messages",
            subtitle =
              if (state.unreadMessageCount > 0) "${state.unreadMessageCount} unread notifications"
              else "All notifications read",
            badgeCount = state.unreadMessageCount,
            tag = "account_menu_messages",
            onClick = { onNavigate(PnpRoutes.MESSAGES) },
          )
          HorizontalDivider(color = PnpGreenBorder)
          AccountMenuRow(
            icon = Icons.Default.MenuBook,
            title = "Tutorials",
            subtitle = "Sell Tutorial, Buy Payout Order & UPI Link",
            tag = "account_menu_tutorials",
            onClick = { onNavigate(PnpRoutes.TUTORIALS) },
          )
          HorizontalDivider(color = PnpGreenBorder)
          AccountMenuRow(
            icon = Icons.Default.Groups,
            title = "Team",
            subtitle = "Invitation link, Level B & C commission details",
            tag = "account_menu_team",
            onClick = { onNavigate(PnpRoutes.TEAM) },
          )
          HorizontalDivider(color = PnpGreenBorder)
          AccountMenuRow(
            icon = Icons.Default.LocalOffer,
            title = "Cashback",
            subtitle = "Top Picks, quantity selector & 5.2% preview rewards",
            tag = "account_menu_cashback",
            onClick = { onNavigate(PnpRoutes.CASHBACK) },
          )
          HorizontalDivider(color = PnpGreenBorder)
          AccountMenuRow(
            icon = Icons.Default.ReceiptLong,
            title = "Active Orders",
            subtitle = state.activeOrder?.orderCode ?: "View or create preview orders",
            tag = "account_menu_order",
            onClick = { onNavigate(PnpRoutes.ORDER) },
          )
          HorizontalDivider(color = PnpGreenBorder)
          AccountMenuRow(
            icon = Icons.Default.AccountBalanceWallet,
            title = "Payment History",
            subtitle = "Receive & Purchase tabs • INR & USDT",
            tag = "account_menu_payment",
            onClick = { onNavigate(PnpRoutes.PAYMENT) },
          )
        }
      }

      // Persistent Frontend Preference Card
      item {
        PnpCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Default Display Currency",
                style = MaterialTheme.typography.titleSmall,
                color = PnpTextPrimary,
              )
              Text(
                text = "Saved locally on device",
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              CurrencyType.entries.forEach { currency ->
                FilterChip(
                  selected = state.preferredCurrency == currency,
                  onClick = {
                    onCurrencyPreferenceChange(currency)
                    onShowMessage("Saved default currency: ${currency.label}")
                  },
                  label = { Text(currency.label) },
                  border =
                    FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = state.preferredCurrency == currency,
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
                )
              }
            }
          }
        }
      }

      // Reset Preview Environment
      item {
        OutlinedButton(
          onClick = { showResetDialog = true },
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, PnpError.copy(alpha = 0.65f)),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = PnpCardWhite,
              contentColor = PnpError,
            ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("account_reset_demo_button"),
        ) {
          Icon(Icons.Default.RestartAlt, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Reset Preview Data")
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showResetDialog) {
    PnpConfirmDialog(
      title = "Reset Preview Data?",
      message = "Restore all preview orders, messages, cashback selections, and score history to initial ₹200 preview defaults?",
      confirmLabel = "Reset",
      isDestructive = true,
      onConfirm = {
        showResetDialog = false
        onResetPreviewData()
      },
      onDismiss = { showResetDialog = false },
    )
  }
}

@Composable
private fun AccountMenuRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  badgeCount: Int = 0,
  tag: String,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(vertical = 12.dp)
        .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(PnpGreenSoft)
          .border(1.dp, PnpGreenBorder, RoundedCornerShape(12.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = PnpGreen,
        modifier = Modifier.size(20.dp),
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall, color = PnpTextPrimary)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = PnpTextSecondary,
      )
    }
    if (badgeCount > 0) {
      Surface(shape = CircleShape, color = PnpError) {
        Text(
          text = badgeCount.toString(),
          style = MaterialTheme.typography.labelSmall,
          color = PnpWhite,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
    }
    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = null,
      tint = PnpTextSecondary,
    )
  }
}
