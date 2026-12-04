package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import coil.compose.AsyncImage
import com.example.R
import java.io.File
import com.example.model.CurrencyType
import com.example.model.PnpUiState
import com.example.model.USDT_RATE_DISPLAY_LABEL
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpConfirmDialog
import com.example.ui.components.PnpRoutes
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.components.formatUsdt
import androidx.compose.ui.draw.shadow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpWhite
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

@Composable
fun MyAccountScreen(
  state: PnpUiState,
  onNavigate: (String) -> Unit,
  onCurrencyPreferenceChange: (CurrencyType) -> Unit,
  onResetPreviewData: () -> Unit,
  onLogout: () -> Unit = {},
  onUploadProfilePhoto: (Uri, (Boolean, String) -> Unit) -> Unit = { _, cb ->
    cb(false, "Photo upload unavailable")
  },
  onRemoveProfilePhoto: ((Boolean, String) -> Unit) -> Unit = { cb ->
    cb(false, "Photo removal unavailable")
  },
  onShowMessage: (String) -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  var showResetDialog by remember { mutableStateOf(false) }
  var showProfilePhotoDialog by remember { mutableStateOf(false) }
  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        onUploadProfilePhoto(uri) { _, msg -> onShowMessage(msg) }
      }
    }
  val avatarFile = remember(state.profile.avatarPath) {
    state.profile.avatarPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
  }

  Column(modifier = Modifier.fillMaxSize().background(TurqBackground)) {
    PnpTopBar(title = "My Account", useTurquoiseTheme = true)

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
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (avatarFile != null) {
                AsyncImage(
                  model = avatarFile,
                  contentDescription = "Account avatar",
                  contentScale = ContentScale.Crop,
                  placeholder = painterResource(id = R.drawable.img_user_avatar),
                  error = painterResource(id = R.drawable.img_user_avatar),
                  modifier =
                    Modifier
                      .size(60.dp)
                      .clip(CircleShape)
                      .border(2.dp, Color.White, CircleShape)
                      .clickable { showProfilePhotoDialog = true }
                      .testTag("account_profile_avatar"),
                )
              } else {
                Image(
                  painter = painterResource(id = R.drawable.img_user_avatar),
                  contentDescription = "Account avatar",
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier
                      .size(60.dp)
                      .clip(CircleShape)
                      .border(2.dp, Color.White, CircleShape)
                      .clickable { showProfilePhotoDialog = true }
                      .testTag("account_profile_avatar"),
                )
              }
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = state.profile.displayName,
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${state.profile.tierLabel} • ID: ${state.profile.userId}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                  color = Color.White.copy(alpha = 0.92f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "UPI: ${state.profile.payoutUpi.ifBlank { "Not configured" }}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                  color = Color.White.copy(alpha = 0.90f),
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
            useTurquoiseTheme = true,
            onClick = { onNavigate(PnpRoutes.WALLET) },
          ) {
            Text(
              text = "Wallet Balance",
              style = MaterialTheme.typography.labelSmall,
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
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "≈ ${formatUsdt(state.previewBalanceUsdt)}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold),
              color = TurqTextPrimary,
            )
            Text(
              text = "$USDT_RATE_DISPLAY_LABEL (App Rate)",
              style = MaterialTheme.typography.labelSmall,
              color = TurqTextSecondary,
            )
          }
          PnpCard(
            modifier = Modifier.weight(1f),
            useTurquoiseTheme = true,
            onClick = { onNavigate(PnpRoutes.SCORE) },
          ) {
            Text(
              text = "Score",
              style = MaterialTheme.typography.labelSmall,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${String.format("%,.0f", state.currentScore)} pts",
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqTextPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Tap to manage",
              style = MaterialTheme.typography.labelSmall,
              color = TurqPrimary,
            )
          }
        }
      }

      // PNP Pay Services Section
      item {
        PnpCard(useTurquoiseTheme = true) {
          Text(
            text = "PNP Pay Services",
            style = MaterialTheme.typography.titleMedium,
            color = TurqTextPrimary,
          )
          Spacer(modifier = Modifier.height(8.dp))
          AccountMenuRow(
            icon = Icons.Default.AccountBalanceWallet,
            title = "My Wallet",
            subtitle = "Add UPI IDs, Pay In & Payout requests",
            tag = "account_menu_wallet",
            onClick = { onNavigate(PnpRoutes.WALLET) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.Stars,
            title = "Score",
            subtitle = "Score history, Change tier & Roll Out",
            tag = "account_menu_score",
            onClick = { onNavigate(PnpRoutes.SCORE) },
          )
          HorizontalDivider(color = TurqBorder)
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
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.MenuBook,
            title = "Tutorials",
            subtitle = "Sell Tutorial, Buy Payout Order & UPI Link",
            tag = "account_menu_tutorials",
            onClick = { onNavigate(PnpRoutes.TUTORIALS) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.Groups,
            title = "Team",
            subtitle = "Invite & Earn ₹400, Level B & C commission details",
            tag = "account_menu_team",
            onClick = { onNavigate(PnpRoutes.TEAM) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.TaskAlt,
            title = "Task & Reward",
            subtitle = "Daily ₹300, Lifetime milestones & ₹1,500 Special",
            tag = "account_menu_task_reward",
            onClick = { onNavigate(PnpRoutes.TASK_REWARD) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.LocalOffer,
            title = "Cashback",
            subtitle = "5.2% Cashback rate & reward summary",
            tag = "account_menu_cashback",
            onClick = { onNavigate(PnpRoutes.CASHBACK) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.ReceiptLong,
            title = "Order History",
            subtitle = "Received & Purchase order statuses",
            tag = "account_menu_order",
            onClick = { onNavigate(PnpRoutes.ORDER) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.ShoppingBag,
            title = "Buy Orders",
            subtitle = "30-day Buy Orders, cashback & payment codes",
            tag = "account_menu_buy_orders",
            onClick = { onNavigate(PnpRoutes.BUY_ORDERS) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.CurrencyExchange,
            title = "USDT Deposit",
            subtitle = "BSC (BEP20) & TRON (TRC20) • Min 10 USDT",
            tag = "account_menu_usdt_deposit",
            onClick = { onNavigate(PnpRoutes.USDT_DEPOSIT) },
          )
          HorizontalDivider(color = TurqBorder)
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
        PnpCard(useTurquoiseTheme = true) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Default Display Currency",
                style = MaterialTheme.typography.titleSmall,
                color = TurqTextPrimary,
              )
              Text(
                text = "Saved locally on device",
                style = MaterialTheme.typography.bodySmall,
                color = TurqTextSecondary,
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
              containerColor = TurqCardWhite,
              contentColor = PnpError,
            ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("account_reset_demo_button"),
        ) {
          Icon(Icons.Default.RestartAlt, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Reset Account Data")
        }
      }

      item {
        OutlinedButton(
          onClick = onLogout,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TurqPrimary),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = TurqCardWhite,
              contentColor = TurqIcon,
            ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("account_sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Sign Out")
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showResetDialog) {
    PnpConfirmDialog(
      title = "Reset Account Data?",
      message = "Restore orders, messages, cashback selections, and score history to initial defaults?",
      confirmLabel = "Reset",
      isDestructive = true,
      useTurquoiseTheme = true,
      onConfirm = {
        showResetDialog = false
        onResetPreviewData()
      },
      onDismiss = { showResetDialog = false },
    )
  }

  if (showProfilePhotoDialog) {
    AlertDialog(
      onDismissRequest = { showProfilePhotoDialog = false },
      containerColor = TurqCardWhite,
      titleContentColor = TurqTextPrimary,
      textContentColor = TurqTextSecondary,
      title = { Text("Profile Picture") },
      text = {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          if (avatarFile != null) {
            AsyncImage(
              model = avatarFile,
              contentDescription = "Current account avatar",
              contentScale = ContentScale.Crop,
              placeholder = painterResource(id = R.drawable.img_user_avatar),
              error = painterResource(id = R.drawable.img_user_avatar),
              modifier =
                Modifier
                  .size(72.dp)
                  .clip(CircleShape)
                  .border(2.dp, TurqPrimary, CircleShape),
            )
          } else {
            Image(
              painter = painterResource(id = R.drawable.img_user_avatar),
              contentDescription = "Default account avatar",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier
                  .size(72.dp)
                  .clip(CircleShape)
                  .border(2.dp, TurqPrimary, CircleShape),
            )
          }
          Text(
            text = "Choose a profile picture from your device for ${state.profile.displayName}.",
            style = MaterialTheme.typography.bodySmall,
          )
          if (avatarFile != null) {
            TextButton(
              onClick = {
                showProfilePhotoDialog = false
                onRemoveProfilePhoto { _, msg -> onShowMessage(msg) }
              },
              modifier = Modifier.testTag("account_remove_photo_button"),
            ) {
              Text("Remove Photo", color = PnpError)
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showProfilePhotoDialog = false
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
          modifier = Modifier.testTag("account_choose_photo_button"),
        ) {
          Text("Upload Photo")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showProfilePhotoDialog = false },
          border = BorderStroke(1.dp, TurqPrimary),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TurqIcon),
        ) {
          Text("Cancel")
        }
      },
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
          .background(TurqSoft)
          .border(1.dp, TurqBorder, RoundedCornerShape(12.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = TurqIcon,
        modifier = Modifier.size(20.dp),
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall, color = TurqTextPrimary)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = TurqTextSecondary,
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
      tint = TurqTextSecondary,
    )
  }
}
