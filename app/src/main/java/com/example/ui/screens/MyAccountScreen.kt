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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Translate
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
import com.example.model.AppLanguage
import com.example.model.CurrencyType
import com.example.model.PnpUiState
import com.example.model.USDT_RATE_DISPLAY_LABEL
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpRoutes
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.components.formatUsdt
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.heightIn
import com.example.ui.i18n.t
import com.example.ui.theme.BlackCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpWhite
import com.example.ui.theme.RedBorder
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
import com.example.ui.theme.WhiteText

@Composable
fun MyAccountScreen(
  state: PnpUiState,
  onNavigate: (String) -> Unit,
  onCurrencyPreferenceChange: (CurrencyType) -> Unit,
  onLanguagePreferenceChange: (AppLanguage) -> Unit = {},
  onResetPreviewData: () -> Unit = {},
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
    PnpTopBar(title = t("My Account", "मेरा खाता"), useTurquoiseTheme = true)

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
                  text = "UPI: ${state.profile.payoutUpi.ifBlank { t("Not configured", "सेट नहीं") }}",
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
                  contentDescription = t("Copy User ID", "यूज़र आईडी कॉपी करें"),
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
              text = t("Wallet Balance", "वॉलेट बैलेंस"),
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
              text = "$USDT_RATE_DISPLAY_LABEL (${t("App Rate", "ऐप दर")})",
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
              text = t("Score", "स्कोर"),
              style = MaterialTheme.typography.labelSmall,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${String.format("%,.0f", state.currentScore)} ${t("pts", "अंक")}",
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = TurqTextPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = t("Tap to manage", "प्रबंधित करने के लिए टैप करें"),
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
            text = t("PNP Pay Services", "PNP Pay सेवाएं"),
            style = MaterialTheme.typography.titleMedium,
            color = TurqTextPrimary,
          )
          Spacer(modifier = Modifier.height(8.dp))
          AccountMenuRow(
            icon = Icons.Default.AccountBalanceWallet,
            title = t("My Wallet", "मेरा वॉलेट"),
            subtitle = t("Add UPI IDs, Pay In & Payout requests", "UPI आईडी जोड़ें, भुगतान और निकासी अनुरोध"),
            tag = "account_menu_wallet",
            onClick = { onNavigate(PnpRoutes.WALLET) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.Stars,
            title = t("Score", "स्कोर"),
            subtitle = t("Score history, Change tier & Roll Out", "स्कोर इतिहास, स्तर बदलें और रोल आउट"),
            tag = "account_menu_score",
            onClick = { onNavigate(PnpRoutes.SCORE) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.Notifications,
            title = t("Messages", "संदेश"),
            subtitle =
              if (state.unreadMessageCount > 0)
                t("${state.unreadMessageCount} unread notifications", "${state.unreadMessageCount} अपठित सूचनाएं")
              else t("All notifications read", "सभी सूचनाएं पढ़ी गईं"),
            badgeCount = state.unreadMessageCount,
            tag = "account_menu_messages",
            onClick = { onNavigate(PnpRoutes.MESSAGES) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.MenuBook,
            title = t("Tutorials", "ट्यूटोरियल"),
            subtitle = t("Sell Tutorial, Buy Payout Order & UPI Link", "बिक्री ट्यूटोरियल, बाय पेआउट ऑर्डर और UPI लिंक"),
            tag = "account_menu_tutorials",
            onClick = { onNavigate(PnpRoutes.TUTORIALS) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.Groups,
            title = t("Team", "टीम"),
            subtitle = t("Invite & Earn ₹400, Level B & C commission details", "आमंत्रित करें और ₹400 कमाएं, लेवल B व C कमीशन"),
            tag = "account_menu_team",
            onClick = { onNavigate(PnpRoutes.TEAM) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.TaskAlt,
            title = t("Task & Reward", "कार्य और इनाम"),
            subtitle = t("Daily ₹300, Lifetime milestones & ₹1,500 Special", "दैनिक ₹300, आजीवन लक्ष्य और ₹1,500 विशेष"),
            tag = "account_menu_task_reward",
            onClick = { onNavigate(PnpRoutes.TASK_REWARD) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.LocalOffer,
            title = t("Cashback", "कैशबैक"),
            subtitle = t("5.2% Cashback rate & reward summary", "5.2% कैशबैक दर और इनाम सारांश"),
            tag = "account_menu_cashback",
            onClick = { onNavigate(PnpRoutes.CASHBACK) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.ReceiptLong,
            title = t("Order History", "ऑर्डर इतिहास"),
            subtitle = t("Received & Purchase order statuses", "प्राप्त और खरीद ऑर्डर स्थितियां"),
            tag = "account_menu_order",
            onClick = { onNavigate(PnpRoutes.ORDER) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.ShoppingBag,
            title = t("Buy Orders", "बाय ऑर्डर"),
            subtitle = t("30-day Buy Orders, cashback & payment codes", "30-दिन के बाय ऑर्डर, कैशबैक और भुगतान कोड"),
            tag = "account_menu_buy_orders",
            onClick = { onNavigate(PnpRoutes.BUY_ORDERS) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.CurrencyExchange,
            title = t("USDT Deposit", "USDT जमा"),
            subtitle = t("BSC (BEP20) & TRON (TRC20) • Min 10 USDT", "BSC (BEP20) और TRON (TRC20) • न्यूनतम 10 USDT"),
            tag = "account_menu_usdt_deposit",
            onClick = { onNavigate(PnpRoutes.USDT_DEPOSIT) },
          )
          HorizontalDivider(color = TurqBorder)
          AccountMenuRow(
            icon = Icons.Default.AccountBalanceWallet,
            title = t("Payment History", "भुगतान इतिहास"),
            subtitle = t("Receive & Purchase tabs • INR & USDT", "प्राप्त और खरीद टैब • INR व USDT"),
            tag = "account_menu_payment",
            onClick = { onNavigate(PnpRoutes.PAYMENT) },
          )
          if (state.isReferralAdminAuthorized) {
            HorizontalDivider(color = TurqBorder)
            AccountMenuRow(
              icon = Icons.Default.AdminPanelSettings,
              title = t("Admin Panel", "एडमिन पैनल"),
              subtitle = t("Order ID Search, Rewards, Withdrawals & Approvals", "ऑर्डर खोज, इनाम, निकासी और स्वीकृतियां"),
              tag = "account_menu_admin_panel",
              onClick = { onNavigate(PnpRoutes.ADMIN_PANEL) },
            )
          }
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
                text = t("Default Display Currency", "डिफ़ॉल्ट डिस्प्ले मुद्रा"),
                style = MaterialTheme.typography.titleSmall,
                color = TurqTextPrimary,
              )
              Text(
                text = t("Saved locally on device", "डिवाइस पर स्थानीय रूप से सहेजा गया"),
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
                    onShowMessage(
                      if (state.preferredLanguage == AppLanguage.HINDI) {
                        "डिफ़ॉल्ट मुद्रा सहेजी गई: ${currency.label}"
                      } else {
                        "Saved default currency: ${currency.label}"
                      }
                    )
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

      // Language / भाषा Switch Card (Strictly below Default Display Currency and above Sign Out)
      item {
        PnpCard(
          useTurquoiseTheme = true,
          modifier = Modifier.testTag("account_language_card"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                  imageVector = Icons.Default.Translate,
                  contentDescription = "Language / भाषा",
                  tint = TurqIcon,
                  modifier = Modifier.size(20.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Language / भाषा",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = TurqTextPrimary,
                )
                Text(
                  text = t("Choose your preferred app language.", "अपनी पसंदीदा ऐप भाषा चुनें।"),
                  style = MaterialTheme.typography.bodySmall,
                  color = TurqTextSecondary,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              val isEnglishSelected = state.preferredLanguage == AppLanguage.ENGLISH
              val isHindiSelected = state.preferredLanguage == AppLanguage.HINDI
              FilterChip(
                selected = isEnglishSelected,
                onClick = {
                  onLanguagePreferenceChange(AppLanguage.ENGLISH)
                  onShowMessage("Language switched to English")
                },
                label = {
                  Text(
                    text = "1. English",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  )
                },
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isEnglishSelected,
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
                modifier =
                  Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("language_option_english"),
              )
              FilterChip(
                selected = isHindiSelected,
                onClick = {
                  onLanguagePreferenceChange(AppLanguage.HINDI)
                  onShowMessage("भाषा हिन्दी में बदल दी गई है")
                },
                label = {
                  Text(
                    text = "2. हिन्दी",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  )
                },
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isHindiSelected,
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
                modifier =
                  Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("language_option_hindi"),
              )
            }
          }
        }
      }

      item {
        OutlinedButton(
          onClick = onLogout,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, RedBorder),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = BlackCard,
              contentColor = WhiteText,
            ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("account_sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(t("Sign Out", "साइन आउट"))
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showProfilePhotoDialog) {
    AlertDialog(
      onDismissRequest = { showProfilePhotoDialog = false },
      containerColor = TurqCardWhite,
      titleContentColor = TurqTextPrimary,
      textContentColor = TurqTextSecondary,
      title = { Text(t("Profile Picture", "प्रोफ़ाइल चित्र")) },
      text = {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          if (avatarFile != null) {
            AsyncImage(
              model = avatarFile,
              contentDescription = t("Current account avatar", "वर्तमान खाता फ़ोटो"),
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
              contentDescription = t("Default account avatar", "डिफ़ॉल्ट खाता फ़ोटो"),
              contentScale = ContentScale.Crop,
              modifier =
                Modifier
                  .size(72.dp)
                  .clip(CircleShape)
                  .border(2.dp, TurqPrimary, CircleShape),
            )
          }
          Text(
            text = t(
              "Choose a profile picture from your device for ${state.profile.displayName}.",
              "${state.profile.displayName} के लिए अपने डिवाइस से प्रोफ़ाइल चित्र चुनें।",
            ),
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
              Text(t("Remove Photo", "फ़ोटो हटाएं"), color = PnpError)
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
          Text(t("Upload Photo", "फ़ोटो अपलोड करें"))
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showProfilePhotoDialog = false },
          border = BorderStroke(1.dp, RedBorder),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
        ) {
          Text(t("Cancel", "रद्द करें"))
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
