package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CurrencyType
import com.example.model.FIRST_DEPOSIT_BONUS_INR
import com.example.model.FIRST_DEPOSIT_BONUS_THRESHOLD_INR
import com.example.model.PnpUiState
import com.example.model.UsdtNetwork
import com.example.model.WithdrawalMethodOption
import com.example.model.WithdrawalStatusStage
import com.example.model.WithdrawalValidationResult
import com.example.model.convertUsdtToInr
import com.example.model.isFirstDepositBonusEligible
import com.example.model.validateWithdrawalRequest
import com.example.ui.components.formatInr
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizeRuntimeMessage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedTitle
import com.example.ui.i18n.t
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
import com.example.ui.theme.TurqBackground
import com.example.ui.theme.TurqBackgroundSecondary
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardShadow
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqDeep
import com.example.ui.theme.TurqHeaderEnd
import com.example.ui.theme.TurqHeaderStart
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqLight
import com.example.ui.theme.TurqPending
import com.example.ui.theme.TurqPendingBg
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqSuccess
import com.example.ui.theme.TurqSuccessBg
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary

import com.example.ui.theme.BlackCard
import com.example.ui.theme.LightRedBackground
import com.example.ui.theme.RedBorder
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPremium
import com.example.ui.theme.WhiteText

private val WithdrawBoltGreen = RedPremium
private val WithdrawEditBlue = RedDark
private val WithdrawOptionSelectedBg = LightRedBackground
private val WithdrawOptionUnselectedBg = Color(0xFFFFFAFA)
private val WithdrawStatusBannerBg = LightRedBackground
private val TronGreen = Color(0xFF22A06B)
private val BscGold = Color(0xFFF3BA2F)
private val EthIndigo = Color(0xFF627EEA)

private data class NetworkChipUi(
  val network: UsdtNetwork,
  val title: String,
  val subtitle: String,
  val tag: String,
)

private val WITHDRAWAL_NETWORK_OPTIONS =
  listOf(
    NetworkChipUi(
      network = UsdtNetwork.TRON_TRC20,
      title = "TRC20",
      subtitle = "(TRON)",
      tag = "withdrawal_net_trc20",
    ),
    NetworkChipUi(
      network = UsdtNetwork.BSC_BEP20,
      title = "BEP20",
      subtitle = "(BSC)",
      tag = "withdrawal_net_bep20",
    ),
    NetworkChipUi(
      network = UsdtNetwork.ETH_ERC20,
      title = "ERC20",
      subtitle = "(Ethereum)",
      tag = "withdrawal_net_erc20",
    ),
  )

@Composable
fun WithdrawalScreen(
  state: PnpUiState,
  onSelectUsdtNetwork: (UsdtNetwork) -> Unit,
  onSubmitWithdrawal: (WithdrawalMethodOption, Double, String, UsdtNetwork, (Boolean, String) -> Unit) -> Unit,
  onOpenWallet: () -> Unit,
  onOpenNotifications: () -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
) {
  var selectedMode by remember { mutableStateOf(WithdrawalMethodOption.INR_AUTO) }
  var activeUsdtNetwork by
    remember(state.selectedUsdtNetwork) {
      mutableStateOf(
        if (state.selectedUsdtNetwork == UsdtNetwork.TON) UsdtNetwork.TRON_TRC20 else state.selectedUsdtNetwork
      )
    }
  var showRequestDialog by remember { mutableStateOf(false) }
  var feedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

  val bonusUnlocked = isFirstDepositBonusEligible(state.totalDepositsInr)

  Column(modifier = Modifier.fillMaxSize().background(TurqBackground)) {
    // Top Header
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Brush.horizontalGradient(listOf(TurqHeaderStart, TurqHeaderEnd)))
    ) {
      Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
          color = Color.White.copy(alpha = 0.14f),
          radius = size.height * 1.1f,
          center = Offset(size.width * 0.96f, size.height * 0.15f),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.size(48.dp).testTag("withdrawal_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = t("Back", "वापस"),
            tint = Color.White,
          )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
          Text(
            text = t("Withdrawal", "निकासी"),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
            color = Color.White,
            maxLines = 1,
          )
        }
        IconButton(
          onClick = onOpenNotifications,
          modifier = Modifier.size(48.dp).testTag("withdrawal_notifications_button"),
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
              contentDescription = t("Notifications", "सूचनाएं"),
              tint = Color.White,
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Available Balance Card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = TurqCardWhite,
          border = BorderStroke(1.dp, TurqBorder),
          modifier =
            Modifier
              .fillMaxWidth()
              .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = TurqCardShadow.copy(alpha = 0.25f),
                spotColor = TurqCardShadow.copy(alpha = 0.25f),
              )
              .clip(RoundedCornerShape(16.dp))
              .clickable { onOpenWallet() }
              .testTag("withdrawal_balance_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            WalletCoinsIllustration(modifier = Modifier.size(50.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = t("Available Balance", "उपलब्ध बैलेंस"),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = TurqTextSecondary,
              )
              Text(
                text = formatInr(state.previewBalanceInr),
                style =
                  MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                  ),
                color = TurqDeep,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("withdrawal_available_balance"),
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = t("Open Wallet", "वॉलेट खोलें"),
              tint = TurqTextSecondary,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      // Live Feedback Banner
      if (feedbackBanner != null) {
        item {
          val (isSuccess, msg) = feedbackBanner!!
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isSuccess) TurqSuccessBg else PnpErrorBg,
            border = BorderStroke(1.dp, if (isSuccess) TurqBorder else PnpError.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("withdrawal_feedback_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Info,
                contentDescription = null,
                tint = if (isSuccess) TurqSuccess else PnpError,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = localizeRuntimeMessage(msg, LocalAppLanguage.current),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = if (isSuccess) TurqTextPrimary else PnpError,
              )
            }
          }
        }
      }

      // INR Withdrawal Card
      item {
        CompactSectionCard(
          headerTitle = t("INR Withdrawal", "INR निकासी"),
          headerBadgeContent = {
            Text(
              text = "₹",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
              color = TurqIcon,
            )
          },
          modifier = Modifier.testTag("withdrawal_inr_card"),
        ) {
          WithdrawalOptionRow(
            icon = Icons.Default.Bolt,
            iconTint = WithdrawBoltGreen,
            title = t("Automatic Withdrawal", "स्वचालित निकासी"),
            subtitle = t("Min. ₹1,000 • Auto Process", "न्यूनतम ₹1,000 • स्वचालित प्रक्रिया"),
            extraLine = t(
              "Eligible verified cashback: ${formatInr(state.actualPayableRewardInr)}",
              "पात्र सत्यापित कैशबैक: ${formatInr(state.actualPayableRewardInr)}",
            ),
            selected = selectedMode == WithdrawalMethodOption.INR_AUTO,
            tag = "withdrawal_option_inr_auto",
            onClick = { selectedMode = WithdrawalMethodOption.INR_AUTO },
          )

          Spacer(modifier = Modifier.height(8.dp))

          WithdrawalOptionRow(
            icon = Icons.Default.Edit,
            iconTint = WithdrawEditBlue,
            title = t("Manual Withdrawal", "मैनुअल निकासी"),
            subtitle = t("Min. ₹500 • First Deposit ₹2,500", "न्यूनतम ₹500 • पहला जमा ₹2,500"),
            extraLine = t("Bonus: ₹200", "बोनस: ₹200"),
            extraAccent = true,
            selected = selectedMode == WithdrawalMethodOption.INR_MANUAL,
            tag = "withdrawal_option_inr_manual",
            onClick = { selectedMode = WithdrawalMethodOption.INR_MANUAL },
          )

          Spacer(modifier = Modifier.height(8.dp))

          // Clear First Deposit Bonus & Own Funds Disclosure
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = TurqSoft,
            border = BorderStroke(1.dp, TurqBorder),
            modifier = Modifier.fillMaxWidth().testTag("withdrawal_bonus_conditions_box"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = t(
                    "First Deposit Bonus: ₹200 (₹2,500 qualifying deposit)",
                    "पहला जमा बोनस: ₹200 (₹2,500 योग्य जमा पर)",
                  ),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
                  color = TurqTextPrimary,
                  modifier = Modifier.weight(1f),
                )
                Surface(
                  shape = RoundedCornerShape(50),
                  color = if (bonusUnlocked) TurqSuccessBg else TurqCardWhite,
                  border = BorderStroke(1.dp, TurqBorder),
                ) {
                  Text(
                    text = if (bonusUnlocked) t("Bonus Eligible", "बोनस पात्र") else t("Optional Bonus", "वैकल्पिक बोनस"),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                    color = if (bonusUnlocked) TurqSuccess else TurqTextSecondary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text = t(
                  "Your own deposited funds never require an additional deposit to release or withdraw.",
                  "आपकी अपनी जमा की गई राशि को निकालने या रिलीज़ करने के लिए कभी किसी अतिरिक्त जमा की आवश्यकता नहीं होती।",
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                color = TurqTextSecondary,
              )
            }
          }
        }
      }

      // USDT Withdrawal Card
      item {
        CompactSectionCard(
          headerTitle = t("USDT Withdrawal", "USDT निकासी"),
          headerBadgeContent = {
            Text(
              text = "₮",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
              color = TurqIcon,
            )
          },
          modifier = Modifier.testTag("withdrawal_usdt_card"),
        ) {
          WithdrawalOptionRow(
            icon = Icons.Default.Bolt,
            iconTint = WithdrawBoltGreen,
            title = t("Automatic Withdrawal", "स्वचालित निकासी"),
            subtitle = t("Min. $10 • Max. $1,000", "न्यूनतम $10 • अधिकतम $1,000"),
            selected = selectedMode == WithdrawalMethodOption.USDT_AUTO,
            tag = "withdrawal_option_usdt_auto",
            onClick = { selectedMode = WithdrawalMethodOption.USDT_AUTO },
          )

          Spacer(modifier = Modifier.height(8.dp))

          WithdrawalOptionRow(
            icon = Icons.Default.Edit,
            iconTint = WithdrawEditBlue,
            title = t("Manual Withdrawal", "मैनुअल निकासी"),
            subtitle = t("Min. $30 • Enter Amount", "न्यूनतम $30 • राशि दर्ज करें"),
            extraLine = t("Wallet Address Required", "वॉलेट पता आवश्यक"),
            selected = selectedMode == WithdrawalMethodOption.USDT_MANUAL,
            tag = "withdrawal_option_usdt_manual",
            onClick = { selectedMode = WithdrawalMethodOption.USDT_MANUAL },
          )
        }
      }

      // USDT Network Card
      item {
        CompactSectionCard(
          headerTitle = t("USDT Network", "USDT नेटवर्क"),
          headerBadgeContent = {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = null,
              tint = TurqIcon,
              modifier = Modifier.size(16.dp),
            )
          },
          modifier = Modifier.testTag("withdrawal_network_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WITHDRAWAL_NETWORK_OPTIONS.forEach { chip ->
              val isSelected = activeUsdtNetwork == chip.network
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) TurqSoft else TurqCardWhite,
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) TurqPrimary else TurqBorder),
                modifier =
                  Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      activeUsdtNetwork = chip.network
                      onSelectUsdtNetwork(chip.network)
                    }
                    .testTag(chip.tag),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  NetworkMiniLogo(network = chip.network)
                  Spacer(modifier = Modifier.width(5.dp))
                  Column {
                    Text(
                      text = chip.title,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                      color = TurqTextPrimary,
                      maxLines = 1,
                    )
                    Text(
                      text = chip.subtitle,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                      color = TurqTextSecondary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Withdrawal Status Banner + Live Latest Status
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = WithdrawStatusBannerBg,
          border = BorderStroke(1.dp, TurqBorder),
          modifier = Modifier.fillMaxWidth().testTag("withdrawal_status_banner"),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier.size(24.dp).clip(CircleShape).background(WithdrawEditBlue),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Info,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = t("Withdrawal Status:", "निकासी स्थिति:"),
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                  color = TurqTextPrimary,
                )
                Text(
                  text = t(
                    "Pending • Processing • Completed • Withdrawal Received • Failed",
                    "लंबित • प्रोसेसिंग • पूर्ण • निकासी प्राप्त • विफल",
                  ),
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                  color = TurqTextSecondary,
                )
              }
            }

            val latestWithdrawal = state.withdrawalRequests.firstOrNull()
            if (latestWithdrawal != null) {
              val (pillBg, pillFg) =
                when (latestWithdrawal.status) {
                  WithdrawalStatusStage.COMPLETED,
                  WithdrawalStatusStage.WITHDRAWAL_RECEIVED -> TurqSuccessBg to TurqSuccess
                  WithdrawalStatusStage.PROCESSING,
                  WithdrawalStatusStage.PENDING -> TurqPendingBg to TurqPending
                  WithdrawalStatusStage.FAILED -> PnpErrorBg to PnpError
                }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = TurqCardWhite,
                border = BorderStroke(1.dp, TurqBorder),
                modifier = Modifier.fillMaxWidth().testTag("withdrawal_latest_record"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text =
                        if (latestWithdrawal.currency == CurrencyType.USDT) {
                          "${latestWithdrawal.mode.localizedTitle()} • ${String.format("%.2f", latestWithdrawal.amount)} USDT"
                        } else {
                          "${latestWithdrawal.mode.localizedTitle()} • ${formatInr(latestWithdrawal.amount)}"
                        },
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                      color = TurqTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${latestWithdrawal.destination} • ${latestWithdrawal.createdAt}",
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                      color = TurqTextSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.width(6.dp))
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = pillBg,
                    border = BorderStroke(1.dp, pillFg.copy(alpha = 0.35f)),
                  ) {
                    Text(
                      text = latestWithdrawal.status.localizedLabel(),
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                      color = pillFg,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Primary Withdraw Request CTA Button
      item {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color.Transparent,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(50.dp)
              .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(50),
                ambientColor = TurqCardShadow.copy(alpha = 0.35f),
                spotColor = TurqCardShadow.copy(alpha = 0.35f),
              )
              .clip(RoundedCornerShape(50))
              .background(Brush.horizontalGradient(listOf(TurqHeaderStart, TurqHeaderEnd)))
              .clickable { showRequestDialog = true }
              .testTag("withdrawal_submit_cta"),
        ) {
          Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = t("Withdraw Request", "निकासी अनुरोध"),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
              color = Color.White,
            )
          }
        }
      }

      item { Spacer(modifier = Modifier.height(10.dp)) }
    }
  }

  if (showRequestDialog) {
    WithdrawalRequestDialog(
      state = state,
      selectedMode = selectedMode,
      selectedUsdtNetwork = activeUsdtNetwork,
      onDismiss = { showRequestDialog = false },
      onSubmit = { amount, destination ->
        onSubmitWithdrawal(selectedMode, amount, destination, activeUsdtNetwork) { ok, msg ->
          showRequestDialog = false
          feedbackBanner = ok to msg
          onShowMessage(msg)
        }
      },
    )
  }
}

@Composable
private fun CompactSectionCard(
  headerTitle: String,
  headerBadgeContent: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = TurqCardWhite,
    border = BorderStroke(1.dp, TurqBorder),
    modifier =
      modifier
        .fillMaxWidth()
        .shadow(
          elevation = 7.dp,
          shape = RoundedCornerShape(16.dp),
          ambientColor = TurqCardShadow.copy(alpha = 0.22f),
          spotColor = TurqCardShadow.copy(alpha = 0.22f),
        ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(TurqHeaderStart, TurqHeaderEnd)))
            .padding(horizontal = 12.dp, vertical = 8.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            shape = CircleShape,
            color = Color.White,
            modifier = Modifier.size(28.dp),
          ) {
            Box(contentAlignment = Alignment.Center) { headerBadgeContent() }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = headerTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
            color = Color.White,
          )
        }
      }
      Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
        content()
      }
    }
  }
}

@Composable
private fun WithdrawalOptionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
  extraLine: String? = null,
  extraAccent: Boolean = false,
  selected: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (selected) WithdrawOptionSelectedBg else WithdrawOptionUnselectedBg,
    border = BorderStroke(1.dp, if (selected) TurqPrimary else TurqBorder.copy(alpha = 0.7f)),
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag(tag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp),
          color = TurqTextPrimary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
          color = TurqTextSecondary,
        )
        AnimatedVisibility(visible = !extraLine.isNullOrBlank()) {
          Text(
            text = extraLine.orEmpty(),
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (extraAccent) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
              ),
            color = if (extraAccent) TurqIcon else TurqTextSecondary,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      if (selected) {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = t("Selected", "चयनित"),
          tint = WithdrawBoltGreen,
          modifier = Modifier.size(22.dp),
        )
      } else {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = t("Select", "चुनें"),
          tint = TurqTextSecondary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun WithdrawalRequestDialog(
  state: PnpUiState,
  selectedMode: WithdrawalMethodOption,
  selectedUsdtNetwork: UsdtNetwork,
  onDismiss: () -> Unit,
  onSubmit: (Double, String) -> Unit,
) {
  val defaultAmount =
    when (selectedMode) {
      WithdrawalMethodOption.INR_AUTO -> "1000"
      WithdrawalMethodOption.INR_MANUAL -> "500"
      WithdrawalMethodOption.USDT_AUTO -> "10"
      WithdrawalMethodOption.USDT_MANUAL -> "30"
    }
  val defaultDestination =
    if (selectedMode.isUsdt) ""
    else state.upiAccounts.firstOrNull { it.isActiveAndVerified() }?.upiId ?: state.profile.payoutUpi
  var amountInput by remember(selectedMode) { mutableStateOf(defaultAmount) }
  var destinationInput by remember(selectedMode) { mutableStateOf(defaultDestination) }
  var errorText by remember(selectedMode) { mutableStateOf<String?>(null) }

  val parsedAmt = amountInput.trim().toDoubleOrNull()
  val bonusEligible = isFirstDepositBonusEligible(state.totalDepositsInr)
  val invalidAmountError = t("Enter a valid positive withdrawal amount.", "वैध सकारात्मक निकासी राशि दर्ज करें।")
  val activeLanguage = LocalAppLanguage.current

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TurqCardWhite,
    titleContentColor = TurqTextPrimary,
    textContentColor = TurqTextSecondary,
    title = {
      Text(
        text = selectedMode.localizedTitle(),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val ruleText =
          when (selectedMode) {
            WithdrawalMethodOption.INR_AUTO ->
              t(
                "Minimum ₹1,000 • Processes eligible verified cashback (${formatInr(state.actualPayableRewardInr)}).",
                "न्यूनतम ₹1,000 • पात्र सत्यापित कैशबैक (${formatInr(state.actualPayableRewardInr)}) प्रोसेस करता है।",
              )
            WithdrawalMethodOption.INR_MANUAL ->
              t(
                "Minimum ₹500 • First Deposit Bonus ₹${FIRST_DEPOSIT_BONUS_INR.toInt()} on ₹${FIRST_DEPOSIT_BONUS_THRESHOLD_INR.toInt()} qualifying deposit. Your own deposited funds never require another deposit to withdraw.",
                "न्यूनतम ₹500 • ₹${FIRST_DEPOSIT_BONUS_THRESHOLD_INR.toInt()} योग्य जमा पर ₹${FIRST_DEPOSIT_BONUS_INR.toInt()} पहला जमा बोनस। आपकी अपनी जमा राशि निकालने के लिए कभी और जमा आवश्यक नहीं है।",
              )
            WithdrawalMethodOption.USDT_AUTO ->
              t(
                "Min. $10 • Max. $1,000 • Network: ${selectedUsdtNetwork.displayName}.",
                "न्यूनतम $10 • अधिकतम $1,000 • नेटवर्क: ${selectedUsdtNetwork.displayName}।",
              )
            WithdrawalMethodOption.USDT_MANUAL ->
              t(
                "Min. $30 • Enter Amount & Wallet Address Required • Network: ${selectedUsdtNetwork.displayName}.",
                "न्यूनतम $30 • राशि दर्ज करें और वॉलेट पता आवश्यक • नेटवर्क: ${selectedUsdtNetwork.displayName}।",
              )
          }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = TurqSoft,
          border = BorderStroke(1.dp, TurqBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = ruleText,
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
              color = TurqTextPrimary,
            )
            if (selectedMode == WithdrawalMethodOption.INR_MANUAL) {
              Text(
                text =
                  if (bonusEligible) t("First Deposit Bonus Status: ₹200 Eligible", "पहला जमा बोनस स्थिति: ₹200 पात्र")
                  else t(
                    "Qualifying first deposit progress: ${formatInr(state.totalDepositsInr)} / ₹2,500",
                    "योग्य प्रथम जमा प्रगति: ${formatInr(state.totalDepositsInr)} / ₹2,500",
                  ),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp),
                color = if (bonusEligible) TurqSuccess else TurqIcon,
              )
            }
          }
        }

        OutlinedTextField(
          value = amountInput,
          onValueChange = {
            amountInput = it
            errorText = null
          },
          label = { Text(if (selectedMode.isUsdt) t("Amount (USDT)", "राशि (USDT)") else t("Amount (₹)", "राशि (₹)")) },
          placeholder = { Text(defaultAmount) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          isError = errorText != null,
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
          modifier = Modifier.fillMaxWidth().testTag("withdrawal_dialog_amount_input"),
        )

        if (selectedMode.isUsdt && parsedAmt != null && parsedAmt > 0.0) {
          Text(
            text = "≈ ${formatInr(convertUsdtToInr(parsedAmt))} (${selectedUsdtNetwork.shortName})",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
            color = TurqIcon,
          )
        }

        OutlinedTextField(
          value = destinationInput,
          onValueChange = {
            destinationInput = it
            errorText = null
          },
          label = {
            Text(
              if (selectedMode.isUsdt) t("${selectedUsdtNetwork.shortName} Wallet Address", "${selectedUsdtNetwork.shortName} वॉलेट पता")
              else t("UPI Handle", "UPI हैंडल")
            )
          },
          placeholder = {
            Text(
              when {
                !selectedMode.isUsdt -> "example@upi"
                selectedUsdtNetwork == UsdtNetwork.TRON_TRC20 -> t("T... TRC20 wallet address", "T... TRC20 वॉलेट पता")
                else -> t("0x... ${selectedUsdtNetwork.shortName} wallet address", "0x... ${selectedUsdtNetwork.shortName} वॉलेट पता")
              }
            )
          },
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
          modifier = Modifier.fillMaxWidth().testTag("withdrawal_dialog_destination_input"),
        )

        if (errorText != null) {
          Text(
            text = errorText!!,
            color = PnpError,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.testTag("withdrawal_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = amountInput.trim().toDoubleOrNull()
          if (amt == null) {
            errorText = invalidAmountError
            return@Button
          }
          when (
            val check =
              validateWithdrawalRequest(
                mode = selectedMode,
                amount = amt,
                destination = destinationInput,
                usdtNetwork = selectedUsdtNetwork,
                availableBalanceInr = state.previewBalanceInr,
                eligibleVerifiedCashbackInr = state.actualPayableRewardInr,
              )
          ) {
            is WithdrawalValidationResult.Invalid ->
              errorText = localizeRuntimeMessage(check.reason, activeLanguage)
            is WithdrawalValidationResult.Valid -> onSubmit(amt, destinationInput.trim())
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = Color.White),
        modifier = Modifier.heightIn(min = 48.dp).testTag("withdrawal_dialog_confirm"),
      ) {
        Text(t("Submit Request", "अनुरोध सबमिट करें"))
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, RedBorder),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = BlackCard, contentColor = WhiteText),
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text(t("Cancel", "रद्द करें"))
      }
    },
  )
}

@Composable
private fun WalletCoinsIllustration(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    // Coins peeking above wallet
    drawCircle(color = Color(0xFFF59E0B), radius = w * 0.14f, center = Offset(w * 0.42f, h * 0.24f))
    drawCircle(color = Color(0xFFFBBF24), radius = w * 0.11f, center = Offset(w * 0.42f, h * 0.24f))
    drawCircle(color = Color(0xFFF59E0B), radius = w * 0.13f, center = Offset(w * 0.65f, h * 0.28f))
    drawCircle(color = Color(0xFFFCD34D), radius = w * 0.10f, center = Offset(w * 0.65f, h * 0.28f))

    // Wallet body
    drawRoundRect(
      brush = Brush.linearGradient(listOf(TurqHeaderStart, TurqHeaderEnd)),
      topLeft = Offset(w * 0.10f, h * 0.28f),
      size = Size(w * 0.78f, h * 0.56f),
      cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
    )
    // Clasp strap
    drawRoundRect(
      color = BlackCard,
      topLeft = Offset(w * 0.58f, h * 0.45f),
      size = Size(w * 0.32f, h * 0.22f),
      cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
    )
    drawCircle(color = Color.White, radius = w * 0.045f, center = Offset(w * 0.68f, h * 0.56f))
  }
}

@Composable
private fun NetworkMiniLogo(network: UsdtNetwork) {
  val color =
    when (network) {
      UsdtNetwork.TRON_TRC20 -> TronGreen
      UsdtNetwork.BSC_BEP20 -> BscGold
      UsdtNetwork.ETH_ERC20 -> EthIndigo
      UsdtNetwork.TON -> TurqPrimary
    }
  Canvas(modifier = Modifier.size(20.dp)) {
    drawCircle(color = color.copy(alpha = 0.14f))
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.34f
    when (network) {
      UsdtNetwork.TRON_TRC20 -> {
        val path = Path().apply {
          moveTo(cx - r, cy - r * 0.7f)
          lineTo(cx + r, cy - r * 0.4f)
          lineTo(cx, cy + r)
          close()
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
      }
      UsdtNetwork.BSC_BEP20,
      UsdtNetwork.ETH_ERC20,
      UsdtNetwork.TON -> {
        val path = Path().apply {
          moveTo(cx, cy - r)
          lineTo(cx + r * 0.78f, cy)
          lineTo(cx, cy + r)
          lineTo(cx - r * 0.78f, cy)
          close()
        }
        drawPath(path, color = color)
      }
    }
  }
}
