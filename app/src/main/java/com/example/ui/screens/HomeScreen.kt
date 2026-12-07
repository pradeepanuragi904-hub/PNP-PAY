package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import java.io.File
import com.example.model.CurrencyType
import com.example.model.DemoTransaction
import com.example.model.MINIMUM_WITHDRAWAL_ERROR
import com.example.model.PnpUiState
import com.example.model.PromoBanner
import com.example.model.USDT_CONFIGURED_RATE_LABEL
import com.example.model.isCashbackTransactionRecord
import com.example.model.isValidWithdrawalAmount
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpRoutes
import com.example.ui.components.RequestDepositDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatUsdt
import androidx.compose.ui.draw.shadow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.TurqBackground
import com.example.ui.theme.TurqBackgroundSecondary
import com.example.ui.theme.TurqBannerCyan
import com.example.ui.theme.TurqBannerMid
import com.example.ui.theme.TurqBannerTeal
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardShadow
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqHeaderEnd
import com.example.ui.theme.TurqHeaderStart
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqLight
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary
import com.example.ui.theme.TurqWalletEnd
import com.example.ui.theme.TurqWalletStart

@Composable
fun HomeScreen(
  state: PnpUiState,
  onNavigate: (String) -> Unit,
  onOpenUsdtPayments: () -> Unit,
  onOpenInrPaymentMethods: () -> Unit = { onNavigate(PnpRoutes.PAYMENT) },
  onDeposit: (Double, String) -> Unit,
  onWithdraw: (Double, String) -> Unit,
  onOpenWithdrawal: (() -> Unit)? = null,
  onUploadProfilePhoto: (Uri, (Boolean, String) -> Unit) -> Unit = { _, cb ->
    cb(false, "Photo upload unavailable")
  },
  onRemoveProfilePhoto: ((Boolean, String) -> Unit) -> Unit = { cb ->
    cb(false, "Photo removal unavailable")
  },
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var showDepositDialog by remember { mutableStateOf(false) }
  var showWithdrawDialog by remember { mutableStateOf(false) }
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

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(TurqBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top Header: Avatar, Username, User ID, Notification icon, Customer support icon
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (avatarFile != null) {
          AsyncImage(
            model = avatarFile,
            contentDescription = "User profile avatar",
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.img_user_avatar),
            error = painterResource(id = R.drawable.img_user_avatar),
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(2.dp, TurqPrimary, CircleShape)
                .clickable { showProfilePhotoDialog = true }
                .testTag("home_profile_avatar"),
          )
        } else {
          Image(
            painter = painterResource(id = R.drawable.img_user_avatar),
            contentDescription = "User profile avatar",
            contentScale = ContentScale.Crop,
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(2.dp, TurqPrimary, CircleShape)
                .clickable { showProfilePhotoDialog = true }
                .testTag("home_profile_avatar"),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = state.profile.displayName,
              style = MaterialTheme.typography.titleMedium,
              color = TurqTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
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
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = Icons.Default.ContentCopy,
              contentDescription = "Copy User ID",
              tint = TurqIcon,
              modifier = Modifier.size(13.dp),
            )
          }
        }
        IconButton(
          onClick = {
            val intent =
              Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/Pnppaylivechat")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
            runCatching { context.startActivity(intent) }.onFailure {
              onShowMessage("Unable to open https://t.me/Pnppaylivechat on this device.")
            }
          },
          modifier = Modifier.size(48.dp).testTag("home_support_button"),
        ) {
          Icon(
            imageVector = Icons.Default.SupportAgent,
            contentDescription = "Customer support",
            tint = TurqTextPrimary,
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
              tint = TurqTextPrimary,
            )
          }
        }
      }
    }

    // Promotional Cashback Banner Carousel (Cyan & Teal Gradient)
    item {
      PromoBannerCarousel(
        banners = state.banners,
        onBannerClick = { banner -> onNavigate(banner.targetRoute) },
      )
    }

    // Available Balance Card — Bright Turquoise Gradient, White Text, White Deposit & Withdrawal Buttons
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 0.dp,
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(
              elevation = 12.dp,
              shape = RoundedCornerShape(22.dp),
              ambientColor = TurqCardShadow.copy(alpha = 0.36f),
              spotColor = TurqCardShadow.copy(alpha = 0.36f),
            ),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(Brush.linearGradient(listOf(TurqWalletStart, TurqWalletEnd)))
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
              color = Color.White.copy(alpha = 0.14f),
              radius = size.height * 0.65f,
              center = Offset(size.width * 0.88f, size.height * 0.22f),
            )
            drawCircle(
              color = TurqHeaderStart.copy(alpha = 0.18f),
              radius = size.height * 0.50f,
              center = Offset(size.width * 0.84f, size.height * 0.82f),
            )
          }
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                  Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigate(PnpRoutes.WALLET) }
                    .padding(vertical = 2.dp)
                    .testTag("home_open_wallet_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.AccountBalanceWallet,
                  contentDescription = "Open My Wallet",
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "My Wallet →",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                )
              }
              DemoBadge(
                text = "NON-WITHDRAWABLE",
                darkBackdrop = true,
                useTurquoiseTheme = true,
              )
            }

            Column {
              Text(
                text = if (state.isOnline) formatInr(state.previewBalanceInr) else "--",
                style =
                  MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text =
                  if (state.isOnline) {
                    "≈ ${formatUsdt(state.previewBalanceUsdt)} • Requires verification before withdrawal"
                  } else {
                    "Internet connection required for live balance"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.94f),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = USDT_CONFIGURED_RATE_LABEL,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp).testTag("home_usdt_rate_label"),
                )
              }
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
                    containerColor = TurqCardWhite,
                    contentColor = TurqTextPrimary,
                  ),
                modifier = Modifier.weight(1f).height(48.dp).testTag("home_deposit_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.ArrowDownward,
                  contentDescription = null,
                  tint = TurqIcon,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Deposit", style = MaterialTheme.typography.labelLarge)
              }

              Button(
                onClick = { onOpenWithdrawal?.invoke() ?: run { showWithdrawDialog = true } },
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = TurqCardWhite,
                    contentColor = TurqTextPrimary,
                  ),
                modifier = Modifier.weight(1f).height(48.dp).testTag("home_withdrawal_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.ArrowUpward,
                  contentDescription = null,
                  tint = TurqIcon,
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
      PnpCard(useTurquoiseTheme = true) {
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
            onClick = { onNavigate(PnpRoutes.TASK_REWARD) },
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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Recent Transactions",
            style = MaterialTheme.typography.titleLarge,
            color = TurqTextPrimary,
          )
          Text(
            text = "Unverified entries • Live settlements require backend verification",
            style = MaterialTheme.typography.bodySmall,
            color = TurqTextSecondary,
          )
        }
        TextButton(
          onClick = { onNavigate(PnpRoutes.ORDER) },
          modifier = Modifier.testTag("home_see_all_button"),
        ) {
          Text(
            text = "See All",
            color = TurqPrimary,
            style = MaterialTheme.typography.labelLarge,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = TurqIcon,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    items(
      state.transactions.filterNot(::isCashbackTransactionRecord).take(4),
      key = { it.id },
    ) { tx ->
      HomeTransactionRow(
        tx = tx,
        onClick = { onNavigate(PnpRoutes.PAYMENT) },
      )
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }

  if (showDepositDialog) {
    RequestDepositDialog(
      onOpenUsdtNetworks = {
        showDepositDialog = false
        onNavigate(PnpRoutes.USDT_DEPOSIT)
      },
      onOpenInrMethods = {
        showDepositDialog = false
        onOpenInrPaymentMethods()
      },
      onConfirmDeposit = { amount, method ->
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
        "Minimum withdrawal must be more than ₹500. Real payouts require an authorized backend and verified payment provider.",
      actionLabel = "Check Eligibility",
      extraFieldLabel = "Payout UPI Handle",
      defaultExtraValue = state.profile.payoutUpi,
      isWithdrawal = true,
      onConfirm = { amount, target ->
        showWithdrawDialog = false
        onWithdraw(amount, target)
      },
      onDismiss = { showWithdrawDialog = false },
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
              contentDescription = "Current profile picture",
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
              contentDescription = "Default profile picture",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier
                  .size(72.dp)
                  .clip(CircleShape)
                  .border(2.dp, TurqPrimary, CircleShape),
            )
          }
          Text(
            text =
              "Select a photo from your device to save as your independent profile picture for ${state.profile.displayName}.",
            style = MaterialTheme.typography.bodySmall,
          )
          if (avatarFile != null) {
            TextButton(
              onClick = {
                showProfilePhotoDialog = false
                onRemoveProfilePhoto { _, msg -> onShowMessage(msg) }
              },
              modifier = Modifier.testTag("home_remove_photo_button"),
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
          colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = Color.White),
          modifier = Modifier.testTag("home_choose_photo_button"),
        ) {
          Text("Upload Photo")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = {
            showProfilePhotoDialog = false
            onNavigate(PnpRoutes.ACCOUNT)
          },
          border = BorderStroke(1.dp, TurqPrimary),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TurqIcon),
        ) {
          Text("My Account")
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
        if (banner.isPurpleTheme) listOf(TurqBannerCyan, TurqBannerMid, TurqBannerTeal)
        else listOf(TurqHeaderStart, TurqWalletStart, TurqWalletEnd)

      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .shadow(
              elevation = 10.dp,
              shape = RoundedCornerShape(20.dp),
              ambientColor = TurqCardShadow.copy(alpha = 0.34f),
              spotColor = TurqCardShadow.copy(alpha = 0.34f),
            )
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(gradientColors))
            .border(1.dp, TurqBorder.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
            .clickable { onBannerClick(banner) }
            .testTag("promo_banner_$page")
      ) {
        // Subtle cyan-white decorative circles
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawCircle(
            color = Color.White.copy(alpha = 0.16f),
            radius = size.height * 0.7f,
            center = Offset(size.width * 0.92f, size.height * 0.25f),
          )
          drawCircle(
            color = Color.White.copy(alpha = 0.12f),
            radius = size.height * 0.45f,
            center = Offset(size.width * 0.78f, size.height * 0.85f),
          )
        }

        Column(
          modifier = Modifier.fillMaxSize().padding(16.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          DemoBadge(text = banner.tag, darkBackdrop = true, useTurquoiseTheme = true)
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
              color = Color.White.copy(alpha = 0.94f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = TurqCardWhite,
          ) {
            Text(
              text = banner.ctaLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = TurqIcon,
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
              .background(if (selected) TurqPrimary else TurqBorder)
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
          .background(TurqSoft)
          .border(1.dp, TurqBorder, RoundedCornerShape(14.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = TurqIcon,
        modifier = Modifier.size(24.dp),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = TurqTextPrimary,
      maxLines = 1,
    )
  }
}

@Composable
private fun HomeTransactionRow(
  tx: DemoTransaction,
  onClick: () -> Unit,
) {
  PnpCard(onClick = onClick, useTurquoiseTheme = true) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(TurqLight)
            .border(1.dp, TurqBorder, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.AddCircleOutline,
          contentDescription = null,
          tint = TurqIcon,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = tx.title,
          style = MaterialTheme.typography.titleSmall,
          color = TurqTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${tx.orderCode} • ${tx.date}",
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
          color = TurqTextSecondary,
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
          color = TurqTextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        StatusPill(status = tx.status, useTurquoiseTheme = true)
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
  isWithdrawal: Boolean = false,
  secondarySwitchLabel: String? = null,
  onSecondarySwitch: (() -> Unit)? = null,
  onConfirm: (Double, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var amountText by remember { mutableStateOf(if (isWithdrawal) "501" else "200") }
  var extraText by remember { mutableStateOf(defaultExtraValue) }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TurqCardWhite,
    titleContentColor = TurqTextPrimary,
    textContentColor = TurqTextSecondary,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
        if (secondarySwitchLabel != null && onSecondarySwitch != null) {
          OutlinedButton(
            onClick = onSecondarySwitch,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, TurqPrimary),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = TurqSoft,
                contentColor = TurqIcon,
              ),
            modifier = Modifier.fillMaxWidth().testTag("dialog_switch_usdt_deposit"),
          ) {
            Text(secondarySwitchLabel, style = MaterialTheme.typography.labelMedium)
          }
        }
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
              focusedBorderColor = TurqPrimary,
              unfocusedBorderColor = TurqBorder,
              focusedContainerColor = TurqBackgroundSecondary,
              unfocusedContainerColor = TurqBackgroundSecondary,
              focusedLabelColor = TurqIcon,
              unfocusedLabelColor = TurqTextSecondary,
              focusedTextColor = TurqTextPrimary,
              unfocusedTextColor = TurqTextPrimary,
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
              focusedBorderColor = TurqPrimary,
              unfocusedBorderColor = TurqBorder,
              focusedContainerColor = TurqBackgroundSecondary,
              unfocusedContainerColor = TurqBackgroundSecondary,
              focusedLabelColor = TurqIcon,
              unfocusedLabelColor = TurqTextSecondary,
              focusedTextColor = TurqTextPrimary,
              unfocusedTextColor = TurqTextPrimary,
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
            isWithdrawal && !isValidWithdrawalAmount(parsed) -> errorText = MINIMUM_WITHDRAWAL_ERROR
            parsed > 50000.0 -> errorText = "Amount exceeds single request limit (₹50,000)."
            extraText.isBlank() -> errorText = "$extraFieldLabel cannot be empty."
            else -> onConfirm(parsed, extraText.trim())
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = Color.White),
        modifier = Modifier.testTag("dialog_submit_amount"),
      ) {
        Text(actionLabel)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, TurqPrimary),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TurqIcon),
      ) {
        Text("Cancel")
      }
    },
  )
}
