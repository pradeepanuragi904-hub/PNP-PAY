package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReferralAttributionHelper
import com.example.model.AccountRole
import com.example.model.PnpUiState
import com.example.model.REFERRAL_BONUS_INR
import com.example.model.REFERRAL_DEPOSIT_TARGET_INR
import com.example.model.ReferralRecord
import com.example.model.ReferralStatus
import com.example.model.TeamMember
import com.example.model.normalizeInvitationLink
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpConfirmDialog
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.i18n.t
import com.example.ui.theme.BlackCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpBackgroundSecondary
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenLight
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpSuccess
import com.example.ui.theme.PnpSuccessBg
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary
import com.example.ui.theme.RedBorder
import com.example.ui.theme.WhiteText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScreen(
  state: PnpUiState,
  onResetTeamData: ((Boolean, String) -> Unit) -> Unit = { cb ->
    cb(false, "Unauthorized: Only the platform Owner can reset Team data.")
  },
  onBack: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  var selectedLevelSheet by remember { mutableStateOf<String?>(null) }
  var memberSearch by remember { mutableStateOf("") }
  var showCommissionDetailsDialog by remember { mutableStateOf(false) }
  var showResetTeamDialog by remember { mutableStateOf(false) }

  val displayInvitationLink = remember(state.profile.invitationLink) {
    normalizeInvitationLink(state.profile.invitationLink)
  }

  fun shareInviteVia(channel: String) {
    val launched =
      ReferralAttributionHelper.shareInviteIntent(
        context = context,
        invitationLink = displayInvitationLink,
        invitationCode = state.profile.invitationCode,
        channelName = channel,
      )
    if (!launched) {
      clipboard.setText(
        AnnotatedString(
          ReferralAttributionHelper.buildReferralShareText(
            invitationLink = displayInvitationLink,
            invitationCode = state.profile.invitationCode,
          )
        )
      )
      onShowMessage("Share sheet unavailable; referral invite copied")
    } else {
      onShowMessage("Prepared invite for $channel")
    }
  }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(title = t("Team", "टीम"), onBack = onBack)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Commissions & Team Summary Hero — Green Gradient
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
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = t("My Total Commissions", "मेरा कुल कमीशन"),
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                )
              }
              Text(
                text = formatInr(state.teamStats.myTotalCommissions),
                style =
                  MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = Color.White,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                TeamHeroStatBox(
                  label = t("Commission Yesterday", "कल का कमीशन"),
                  value = formatInr(state.teamStats.commissionYesterday),
                  modifier = Modifier.weight(1f),
                )
                TeamHeroStatBox(
                  label = t("Commission Today", "आज का कमीशन"),
                  value = formatInr(state.teamStats.commissionToday),
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                TeamHeroStatBox(
                  label = t("Total Team Members", "कुल टीम सदस्य"),
                  value = t("${state.teamStats.totalTeamMembers} Members", "${state.teamStats.totalTeamMembers} सदस्य"),
                  modifier = Modifier.weight(1f),
                )
                TeamHeroStatBox(
                  label = t("Total Team Deposit", "कुल टीम जमा"),
                  value = formatInr(state.teamStats.totalTeamDeposit),
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      // Invitation Link + Copy + WhatsApp/Telegram/Facebook Sharing
      item {
        PnpCard {
          Text(
            text = t("Invitation Link", "आमंत्रण लिंक"),
            style = MaterialTheme.typography.titleMedium,
            color = PnpTextPrimary,
          )
          Spacer(modifier = Modifier.height(8.dp))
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
            Text(
              text = displayInvitationLink,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
              color = PnpTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).testTag("team_invitation_link_value"),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = {
                clipboard.setText(AnnotatedString(displayInvitationLink))
                onShowMessage("Invitation link copied")
              },
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = Color.White),
              modifier = Modifier.height(38.dp).testTag("team_copy_link_button"),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            ) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(t("Copy Link", "लिंक कॉपी करें"), style = MaterialTheme.typography.labelSmall)
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = t("My Invite Code", "मेरा आमंत्रण कोड"),
            style = MaterialTheme.typography.titleSmall,
            color = PnpTextSecondary,
          )
          Spacer(modifier = Modifier.height(6.dp))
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
            Text(
              text = state.profile.invitationCode,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold),
              color = PnpTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).testTag("team_invite_code_value"),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = {
                clipboard.setText(AnnotatedString(state.profile.invitationCode))
                onShowMessage("Invite code copied")
              },
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = Color.White),
              modifier = Modifier.height(38.dp).testTag("team_copy_invite_code_button"),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            ) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = t("Copy invite code", "आमंत्रण कोड कॉपी करें"),
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(t("Copy Code", "कोड कॉपी करें"), style = MaterialTheme.typography.labelSmall)
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = t("Share App", "ऐप साझा करें"),
            style = MaterialTheme.typography.titleSmall,
            color = PnpTextSecondary,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            ShareChannelButton(
              label = "WhatsApp",
              icon = Icons.Default.Share,
              tag = "share_whatsapp",
              modifier = Modifier.weight(1f),
              onClick = { shareInviteVia("WhatsApp") },
            )
            ShareChannelButton(
              label = "Telegram",
              icon = Icons.AutoMirrored.Filled.Send,
              tag = "share_telegram",
              modifier = Modifier.weight(1f),
              onClick = { shareInviteVia("Telegram") },
            )
            ShareChannelButton(
              label = "Facebook",
              icon = Icons.Default.Public,
              tag = "share_facebook",
              modifier = Modifier.weight(1f),
              onClick = { shareInviteVia("Facebook") },
            )
            ShareChannelButton(
              label = t("Copy Link", "लिंक कॉपी"),
              icon = Icons.Default.ContentCopy,
              tag = "share_copy_link",
              modifier = Modifier.weight(1f),
              onClick = {
                clipboard.setText(AnnotatedString(displayInvitationLink))
                onShowMessage("Invitation link copied")
              },
            )
          }

          Spacer(modifier = Modifier.height(12.dp))
          OutlinedButton(
            onClick = {
              val opened =
                ReferralAttributionHelper.openApkDownload(
                  context = context,
                  referralCode = state.profile.invitationCode,
                )
              if (!opened) {
                onShowMessage("APK download URL is not configured yet.")
              }
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, RedBorder),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = BlackCard,
                contentColor = WhiteText,
              ),
            modifier = Modifier.fillMaxWidth().testTag("team_download_apk_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Download,
              contentDescription = t("Download APK", "APK डाउनलोड करें"),
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (ReferralAttributionHelper.isApkDownloadConfigured()) t("Download PNP Pay APK", "PNP Pay APK डाउनलोड करें")
                else t("APK Download (Set Release URL)", "APK डाउनलोड (रिलीज़ URL सेट करें)"),
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            )
          }
        }
      }

      // ₹400 Referral Bonus Progress & Referred Users
      item {
        val totalReferralBonusCredited =
          state.referralRecords
            .filter { it.status == ReferralStatus.BONUS_CREDITED || it.bonusCredited }
            .sumOf { it.bonusAmountInr }
        PnpCard(modifier = Modifier.testTag("team_referral_bonus_card")) {
          Text(
            text = t(
              "Invite & Earn ₹${REFERRAL_BONUS_INR.toInt()}",
              "आमंत्रित करें और ₹${REFERRAL_BONUS_INR.toInt()} कमाएं",
            ),
            style = MaterialTheme.typography.titleMedium,
            color = PnpTextPrimary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = t(
              "Earn ₹${REFERRAL_BONUS_INR.toInt()} when your invited friend reaches ₹${String.format("%,.0f", REFERRAL_DEPOSIT_TARGET_INR)} in verified deposits.",
              "जब आपका आमंत्रित मित्र ₹${String.format("%,.0f", REFERRAL_DEPOSIT_TARGET_INR)} सत्यापित जमा तक पहुँचता है, तो ₹${REFERRAL_BONUS_INR.toInt()} कमाएं।",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = PnpTextSecondary,
          )
          Spacer(modifier = Modifier.height(10.dp))
          DetailMetricRow(
            label = t("Referral Bonus", "रेफरल बोनस"),
            value = "₹${REFERRAL_BONUS_INR.toInt()}",
          )
          Spacer(modifier = Modifier.height(4.dp))
          DetailMetricRow(
            label = t("Required Deposit", "आवश्यक जमा"),
            value = "₹${String.format("%,.0f", REFERRAL_DEPOSIT_TARGET_INR)}",
          )
          Spacer(modifier = Modifier.height(4.dp))
          DetailMetricRow(
            label = t("Credited Referral Rewards", "क्रेडिट रेफरल इनाम"),
            value = formatInr(totalReferralBonusCredited),
          )
          Spacer(modifier = Modifier.height(10.dp))
          if (state.referralRecords.isEmpty()) {
            Text(
              text = t(
                "No invited referrals recorded yet. Share your link to start earning ₹${REFERRAL_BONUS_INR.toInt()} per qualified referral.",
                "अभी तक कोई आमंत्रित रेफरल दर्ज नहीं है। प्रति योग्य रेफरल ₹${REFERRAL_BONUS_INR.toInt()} कमाने के लिए अपना लिंक साझा करें।",
              ),
              style = MaterialTheme.typography.bodySmall,
              color = PnpTextSecondary,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              state.referralRecords.forEach { rec ->
                ReferralProgressCardRow(record = rec)
              }
            }
          }
        }
      }

      // Commission Details Card
      item {
        PnpCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = t("Commission Details", "कमीशन विवरण"),
              style = MaterialTheme.typography.titleMedium,
              color = PnpTextPrimary,
            )
            TextButton(
              onClick = { showCommissionDetailsDialog = true },
              modifier = Modifier.testTag("team_commission_breakdown_btn"),
            ) {
              Text(t("View Rules", "नियम देखें"), color = PnpGreen)
            }
          }
          HorizontalDivider(color = PnpGreenBorder, modifier = Modifier.padding(vertical = 8.dp))
          DetailMetricRow(
            label = t("Total Team Deposit", "कुल टीम जमा"),
            value = formatInr(state.teamStats.totalTeamDeposit),
          )
          Spacer(modifier = Modifier.height(6.dp))
          DetailMetricRow(
            label = t("My Total Commissions", "मेरा कुल कमीशन"),
            value = formatInr(state.teamStats.myTotalCommissions),
          )
          Spacer(modifier = Modifier.height(6.dp))
          DetailMetricRow(
            label = t("Invitation Code", "आमंत्रण कोड"),
            value = state.profile.invitationCode,
          )
        }
      }

      // Level B Section
      item {
        TeamLevelCard(
          levelTitle = t("Level B", "लेवल B"),
          membersCount = state.teamStats.levelBCount,
          depositInr = state.teamStats.levelBDeposit,
          commissionInr = state.teamStats.levelBCommission,
          ratePercent = state.teamStats.levelBRatePercent,
          tag = "team_level_b_details",
          onViewDetails = {
            memberSearch = ""
            selectedLevelSheet = "Level B"
          },
        )
      }

      // Level C Section
      item {
        TeamLevelCard(
          levelTitle = t("Level C", "लेवल C"),
          membersCount = state.teamStats.levelCCount,
          depositInr = state.teamStats.levelCDeposit,
          commissionInr = state.teamStats.levelCCommission,
          ratePercent = state.teamStats.levelCRatePercent,
          tag = "team_level_c_details",
          onViewDetails = {
            memberSearch = ""
            selectedLevelSheet = "Level C"
          },
        )
      }

      // Owner-Only Team Reset Control
      if (state.accountRole == AccountRole.OWNER) {
        item {
          PnpCard {
            Text(
              text = t("Owner Team Controls", "ओनर टीम नियंत्रण"),
              style = MaterialTheme.typography.titleMedium,
              color = PnpTextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = t(
                "Reset Team commissions and member roster. Restricted to Owner role only.",
                "टीम कमीशन और सदस्य सूची रीसेट करें। केवल ओनर भूमिका तक सीमित।",
              ),
              style = MaterialTheme.typography.bodySmall,
              color = PnpTextSecondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = { showResetTeamDialog = true },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, PnpError),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = PnpCardWhite,
                  contentColor = PnpError,
                ),
              modifier = Modifier.fillMaxWidth().testTag("team_reset_button"),
            ) {
              Text(t("Reset Team Data", "टीम डेटा रीसेट करें"))
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (selectedLevelSheet != null) {
    val levelName = selectedLevelSheet!!
    val displayLevelName = if (levelName == "Level B") t("Level B", "लेवल B") else t("Level C", "लेवल C")
    val filteredMembers =
      state.teamMembers.filter {
        it.level == levelName &&
          (memberSearch.isBlank() || it.name.contains(memberSearch, ignoreCase = true))
      }

    ModalBottomSheet(
      onDismissRequest = { selectedLevelSheet = null },
      containerColor = PnpCardWhite,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = t("$levelName Members", "$displayLevelName सदस्य"),
            style = MaterialTheme.typography.titleLarge,
            color = PnpTextPrimary,
          )
        }
        OutlinedTextField(
          value = memberSearch,
          onValueChange = { memberSearch = it },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PnpGreen) },
          placeholder = { Text(t("Search $levelName member...", "$displayLevelName सदस्य खोजें..."), color = PnpTextSecondary) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = PnpGreen,
              unfocusedBorderColor = PnpGreenBorder,
              focusedContainerColor = PnpCardWhite,
              unfocusedContainerColor = PnpBackgroundSecondary,
            ),
          modifier = Modifier.fillMaxWidth().testTag("team_member_search"),
        )
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(280.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filteredMembers, key = { it.id }) { member ->
            TeamMemberRow(member = member)
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showCommissionDetailsDialog) {
    AlertDialog(
      onDismissRequest = { showCommissionDetailsDialog = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text(t("Commission Tier Rules", "कमीशन स्तर नियम")) },
      text = {
        val levelBLabel = formatRatePercent(state.teamStats.levelBRatePercent)
        val levelCLabel = formatRatePercent(state.teamStats.levelCRatePercent)
        Text(
          t(
            "• Level B (Direct Referrals): $levelBLabel rate (Eligible Amount × 2 / 100).\n" +
              "• Level C (Secondary Referrals): $levelCLabel rate.\n\n" +
              "Actual commission payouts require backend verification and settlement.",
            "• लेवल B (सीधे रेफरल): $levelBLabel दर (पात्र राशि × 2 / 100)।\n" +
              "• लेवल C (द्वितीयक रेफरल): $levelCLabel दर।\n\n" +
              "वास्तविक कमीशन भुगतान के लिए बैकएंड सत्यापन और निपटान आवश्यक है।",
          ),
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = { showCommissionDetailsDialog = false },
          colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = Color.White),
        ) {
          Text(t("Got It", "समझ गया"))
        }
      },
    )
  }

  if (showResetTeamDialog) {
    PnpConfirmDialog(
      title = t("Reset Team Data?", "टीम डेटा रीसेट करें?"),
      message = t(
        "Clear team commissions and member counts to ₹0.00 / 0 Members? Only Owner accounts can execute this action.",
        "टीम कमीशन और सदस्य संख्या ₹0.00 / 0 सदस्य पर रीसेट करें? केवल ओनर खाता ही यह क्रिया कर सकता है।",
      ),
      confirmLabel = t("Reset Team", "टीम रीसेट करें"),
      isDestructive = true,
      onConfirm = {
        showResetTeamDialog = false
        onResetTeamData { _, msg -> onShowMessage(msg) }
      },
      onDismiss = { showResetTeamDialog = false },
    )
  }
}

@Composable
private fun TeamHeroStatBox(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = Color.White.copy(alpha = 0.16f),
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.88f),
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
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ShareChannelButton(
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
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 6.dp)
        .testTag(tag),
  ) {
    Box(
      modifier =
        Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(PnpGreenSoft)
          .border(1.dp, PnpGreenBorder, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = PnpGreen,
        modifier = Modifier.size(20.dp),
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = PnpTextPrimary,
      maxLines = 1,
    )
  }
}

@Composable
private fun DetailMetricRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = PnpTextSecondary,
    )
    Text(
      text = value,
      style =
        MaterialTheme.typography.bodyMedium.copy(
          fontFamily = JetBrainsMono,
          fontWeight = FontWeight.SemiBold,
        ),
      color = PnpTextPrimary,
    )
  }
}

@Composable
private fun TeamLevelCard(
  levelTitle: String,
  membersCount: Int,
  depositInr: Double,
  commissionInr: Double,
  ratePercent: Double,
  tag: String,
  onViewDetails: () -> Unit,
) {
  PnpCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(PnpGreenLight)
              .border(1.dp, PnpGreenBorder, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Groups,
            contentDescription = null,
            tint = PnpGreenDark,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = t("$levelTitle • ${formatRatePercent(ratePercent)} Rate", "$levelTitle • ${formatRatePercent(ratePercent)} दर"),
            style = MaterialTheme.typography.titleMedium,
            color = PnpTextPrimary,
          )
          Text(
            text = t("$membersCount Members", "$membersCount सदस्य"),
            style = MaterialTheme.typography.bodySmall,
            color = PnpTextSecondary,
          )
        }
      }
      OutlinedButton(
        onClick = onViewDetails,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, RedBorder),
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = BlackCard,
            contentColor = WhiteText,
          ),
        modifier = Modifier.height(38.dp).testTag(tag),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Visibility,
          contentDescription = null,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(t("View Details", "विवरण देखें"), style = MaterialTheme.typography.labelSmall)
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(
        modifier =
          Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(PnpBackgroundSecondary)
            .border(1.dp, PnpGreenBorder, RoundedCornerShape(10.dp))
            .padding(10.dp)
      ) {
        Text(
          text = t("Team Deposit", "टीम जमा"),
          style = MaterialTheme.typography.labelSmall,
          color = PnpTextSecondary,
        )
        Text(
          text = formatInr(depositInr),
          style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
          color = PnpTextPrimary,
        )
      }
      Column(
        modifier =
          Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(PnpGreenSoft)
            .border(1.dp, PnpGreenBorder, RoundedCornerShape(10.dp))
            .padding(10.dp)
      ) {
        Text(
          text = t("Commission", "कमीशन"),
          style = MaterialTheme.typography.labelSmall,
          color = PnpGreenDark,
        )
        Text(
          text = formatInr(commissionInr),
          style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
          color = PnpGreenDark,
        )
      }
    }
  }
}

@Composable
private fun TeamMemberRow(member: TeamMember) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = PnpBackgroundSecondary,
    border = BorderStroke(1.dp, PnpGreenBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = member.name,
            style = MaterialTheme.typography.titleSmall,
            color = PnpTextPrimary,
          )
          Spacer(modifier = Modifier.width(6.dp))
          if (member.isActive) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = t("Active", "सक्रिय"),
              tint = PnpSuccess,
              modifier = Modifier.size(14.dp),
            )
          }
        }
        Text(
          text =
            t(
              "Joined ${member.joinedDate} • ${if (member.level == "Level B") "2%" else "1.5%"} Rate",
              "शामिल हुए ${member.joinedDate} • ${if (member.level == "Level B") "2%" else "1.5%"} दर",
            ),
          style = MaterialTheme.typography.bodySmall,
          color = PnpTextSecondary,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = formatInr(member.totalDepositInr),
          style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
          color = PnpTextPrimary,
        )
        Surface(shape = RoundedCornerShape(50), color = PnpSuccessBg) {
          Text(
            text = "+${formatInr(member.commissionEarnedInr)}",
            style = MaterialTheme.typography.labelSmall,
            color = PnpGreenDark,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ReferralProgressCardRow(record: ReferralRecord) {
  val targetInr =
    if (record.targetDepositInr > 0.0) record.targetDepositInr else REFERRAL_DEPOSIT_TARGET_INR
  val progress =
    (record.verifiedCumulativeDepositInr / targetInr).toFloat().coerceIn(0f, 1f)
  val statusKey =
    when {
      record.status == ReferralStatus.BONUS_CREDITED || record.bonusCredited -> "Credited"
      record.status == ReferralStatus.QUALIFIED -> "Qualified"
      record.suspiciousFlag || record.status == ReferralStatus.REJECTED -> "Flagged"
      else -> "Locked"
    }
  val statusLabel =
    when (statusKey) {
      "Credited" -> t("Credited", "क्रेडिट")
      "Qualified" -> t("Qualified", "योग्य")
      "Flagged" -> t("Flagged", "फ्लैग्ड")
      else -> t("Locked", "लॉक")
    }
  val statusBg =
    when (statusKey) {
      "Credited", "Qualified" -> PnpSuccessBg
      "Flagged" -> Color(0xFFFEE2E2)
      else -> PnpBackgroundSecondary
    }
  val statusFg =
    when (statusKey) {
      "Credited", "Qualified" -> PnpGreenDark
      "Flagged" -> PnpError
      else -> PnpTextSecondary
    }
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = PnpBackgroundSecondary,
    border = BorderStroke(1.dp, PnpGreenBorder),
    modifier = Modifier.fillMaxWidth().testTag("referral_record_${record.referralId}"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = record.referredDisplayName.ifBlank { record.referredUserId.ifBlank { t("Member", "सदस्य") } },
          style = MaterialTheme.typography.titleSmall,
          color = PnpTextPrimary,
        )
        Surface(shape = RoundedCornerShape(50), color = statusBg) {
          Text(
            text = t("Status: $statusLabel", "स्थिति: $statusLabel"),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = statusFg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }
      Text(
        text = t(
          "Current Verified Deposit: ${formatInr(record.verifiedCumulativeDepositInr)}",
          "वर्तमान सत्यापित जमा: ${formatInr(record.verifiedCumulativeDepositInr)}",
        ),
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
        color = PnpTextPrimary,
      )
      LinearProgressIndicator(
        progress = { progress },
        color = PnpGreen,
        trackColor = PnpGreenLight,
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
      )
      Text(
        text = t(
          "Referral Bonus: ₹${record.bonusAmountInr.toInt()} • Required Deposit: ₹${String.format("%,.0f", targetInr)}",
          "रेफरल बोनस: ₹${record.bonusAmountInr.toInt()} • आवश्यक जमा: ₹${String.format("%,.0f", targetInr)}",
        ),
        style = MaterialTheme.typography.labelSmall,
        color = PnpTextSecondary,
      )
    }
  }
}

private fun formatRatePercent(ratePercent: Double): String =
  if (ratePercent % 1.0 == 0.0) "${ratePercent.toInt()}%" else "$ratePercent%"
