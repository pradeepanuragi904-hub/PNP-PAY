package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.LifetimeRewardItem
import com.example.model.PnpUiState
import com.example.model.RewardType
import com.example.model.formatIndianRupeesWhole
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpTopBar
import com.example.ui.i18n.t
import com.example.ui.theme.BlackCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpBackgroundSecondary
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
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

@Composable
fun TaskRewardScreen(
  state: PnpUiState,
  onClaimReward: (String, RewardType, (Boolean, String) -> Unit) -> Unit,
  onOpenCashback: () -> Unit,
  onBack: () -> Unit,
) {
  val data = state.taskRewards
  val unlockedLifetimeCount = data.lifetime.count { it.unlocked }
  val claimedCount = data.lifetime.count { it.claimed } + (if (data.daily.claimed) 1 else 0)

  var claimingRewardId by remember { mutableStateOf<String?>(null) }
  var claimStatusMessage by remember { mutableStateOf<String?>(null) }
  var claimStatusIsError by remember { mutableStateOf(false) }

  fun triggerClaim(rewardId: String, rewardType: RewardType) {
    if (claimingRewardId != null) return
    claimingRewardId = rewardId
    claimStatusMessage = null
    claimStatusIsError = false
    onClaimReward(rewardId, rewardType) { ok, msg ->
      claimingRewardId = null
      claimStatusMessage = msg
      claimStatusIsError = !ok
    }
  }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(title = t("Task & Reward", "टास्क और इनाम"), onBack = onBack)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Summary Hero Card
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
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
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = t("Task & Reward Milestones", "टास्क और इनाम माइलस्टोन"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                  )
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = Color.White.copy(alpha = 0.2f),
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                ) {
                  Text(
                    text = t("$claimedCount Claimed", "$claimedCount क्लेम किए गए"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                HeroStatBox(
                  label = t("Daily Adding", "दैनिक जोड़ना"),
                  value = formatIndianRupeesWhole(data.daily.currentAmount),
                  modifier = Modifier.weight(1f),
                )
                HeroStatBox(
                  label = t("Total Successful Adding", "कुल सफल जोड़ना"),
                  value = formatIndianRupeesWhole(state.lifetimeAddingInr),
                  modifier = Modifier.weight(1f),
                )
              }

              Text(
                text = t(
                  "Unlocked $unlockedLifetimeCount of ${data.lifetime.size} lifetime milestones. Claimed rewards require backend settlement before withdrawal.",
                  "${data.lifetime.size} में से $unlockedLifetimeCount लाइफटाइम माइलस्टोन अनलॉक। क्लेम किए गए इनाम की निकासी से पहले बैकएंड निपटान आवश्यक है।",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
              )
            }
          }
        }
      }

      // Daily Rewards Section
      item {
        PnpCard(modifier = Modifier.testTag("task_daily_card")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = PnpGreenSoft,
                border = BorderStroke(1.dp, PnpGreenBorder),
              ) {
                Icon(
                  imageVector = Icons.Default.Today,
                  contentDescription = null,
                  tint = PnpGreenDark,
                  modifier = Modifier.padding(8.dp).size(20.dp),
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = t("Daily Rewards", "दैनिक इनाम"),
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = PnpTextPrimary,
                )
                Text(
                  text = t("Complete daily adding goal", "दैनिक लक्ष्य पूरा करें"),
                  style = MaterialTheme.typography.bodySmall,
                  color = PnpTextSecondary,
                )
              }
            }

            RewardStatusChip(unlocked = data.daily.unlocked, claimed = data.daily.claimed)
          }

          Spacer(modifier = Modifier.height(12.dp))
          HorizontalDivider(color = PnpGreenBorder)
          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = t(
                  "Daily Adding: ${formatIndianRupeesWhole(data.daily.currentAmount)}",
                  "दैनिक जोड़ना: ${formatIndianRupeesWhole(data.daily.currentAmount)}",
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                color = PnpTextPrimary,
              )
              Text(
                text = t(
                  "Target: ${formatIndianRupeesWhole(data.daily.amount)}",
                  "लक्ष्य: ${formatIndianRupeesWhole(data.daily.amount)}",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = t("Reward", "इनाम"),
                style = MaterialTheme.typography.labelSmall,
                color = PnpTextSecondary,
              )
              Text(
                text = formatIndianRupeesWhole(data.daily.reward),
                style =
                  MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = PnpGreen,
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          LinearProgressIndicator(
            progress = { data.daily.progress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
            color = PnpGreen,
            trackColor = PnpGreenSoft,
            strokeCap = StrokeCap.Round,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = t(
              "${(data.daily.progress * 100).toInt()}% of ₹50,000 target",
              "₹50,000 लक्ष्य का ${(data.daily.progress * 100).toInt()}%",
            ),
            style = MaterialTheme.typography.labelSmall,
            color = PnpTextSecondary,
          )

          Spacer(modifier = Modifier.height(12.dp))

          val isDailyLoading = claimingRewardId == data.daily.id
          val dailyButtonText =
            when {
              data.daily.claimed -> t("✓ Claimed", "✓ क्लेम किया गया")
              isDailyLoading -> t("Claiming...", "क्लेम हो रहा है...")
              data.daily.unlocked -> t("Claim ₹300", "₹300 क्लेम करें")
              else -> t("Locked — Add ₹50,000", "लॉक — ₹50,000 जोड़ें")
            }
          Button(
            onClick = { triggerClaim(data.daily.id, RewardType.DAILY) },
            enabled = data.daily.unlocked && !data.daily.claimed && claimingRewardId == null,
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = PnpGreen,
                contentColor = Color.White,
                disabledContainerColor =
                  if (data.daily.claimed) PnpSuccessBg else PnpBackgroundSecondary,
                disabledContentColor = if (data.daily.claimed) PnpSuccess else PnpTextSecondary,
              ),
            modifier =
              Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("task_claim_daily"),
          ) {
            Icon(
              imageVector =
                when {
                  data.daily.claimed -> Icons.Default.CheckCircle
                  data.daily.unlocked -> Icons.Default.CardGiftcard
                  else -> Icons.Default.Lock
                },
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = dailyButtonText, style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      // Lifetime Rewards Heading + Total Successful Adding
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = t("Lifetime Rewards", "लाइफटाइम इनाम"),
            style = MaterialTheme.typography.titleLarge,
            color = PnpTextPrimary,
            modifier = Modifier.testTag("task_lifetime_heading"),
          )
          Text(
            text = t(
              "Total Successful Adding: ${formatIndianRupeesWhole(state.lifetimeAddingInr)}",
              "कुल सफल जोड़ना: ${formatIndianRupeesWhole(state.lifetimeAddingInr)}",
            ),
            style =
              MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
              ),
            color = PnpGreenDark,
            modifier = Modifier.testTag("task_lifetime_total"),
          )
        }
      }

      // 5 Lifetime Reward Milestones (including ₹1,00,000 Lifetime Adding / ₹1,500 Reward unlocked at ₹2,00,000)
      items(data.lifetime, key = { it.id }) { item ->
        LifetimeRewardRowCard(
          item = item,
          lifetimeAddingInr = state.lifetimeAddingInr,
          isClaimingThis = claimingRewardId == item.id,
          anyClaimInFlight = claimingRewardId != null,
          onClaim = { triggerClaim(item.id, RewardType.LIFETIME) },
        )
      }

      // Claim feedback banner (mirrors message state cleanly)
      if (!claimStatusMessage.isNullOrBlank()) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (claimStatusIsError) PnpErrorBg else PnpSuccessBg,
            border =
              BorderStroke(
                1.dp,
                if (claimStatusIsError) PnpError.copy(alpha = 0.45f) else PnpGreenBorder,
              ),
            modifier = Modifier.fillMaxWidth().testTag("task_claim_status_message"),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector =
                  if (claimStatusIsError) Icons.Default.Info else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (claimStatusIsError) PnpError else PnpSuccess,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = claimStatusMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = if (claimStatusIsError) PnpError else PnpSuccess,
              )
            }
          }
        }
      }

      // Quick access to 5.2% Cashback Orders
      item {
        PnpCard(containerColor = PnpBackgroundSecondary) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.LocalOffer,
                  contentDescription = null,
                  tint = PnpGreen,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = t("$CASHBACK_RATE_PERCENT% Cashback Orders", "$CASHBACK_RATE_PERCENT% कैशबैक ऑर्डर"),
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = PnpTextPrimary,
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = t(
                  "Browse order slots with $CASHBACK_RATE_PERCENT% estimated cashback rewards.",
                  "$CASHBACK_RATE_PERCENT% अनुमानित कैशबैक इनाम के साथ ऑर्डर स्लॉट देखें।",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            OutlinedButton(
              onClick = onOpenCashback,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, RedBorder),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = BlackCard,
                  contentColor = WhiteText,
                ),
              modifier = Modifier.heightIn(min = 48.dp).testTag("task_open_cashback_button"),
            ) {
              Text(t("Cashback", "कैशबैक"), style = MaterialTheme.typography.labelMedium)
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun HeroStatBox(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = Color.White.copy(alpha = 0.16f),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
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
          MaterialTheme.typography.titleMedium.copy(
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
private fun RewardStatusChip(
  unlocked: Boolean,
  claimed: Boolean,
) {
  val (label, bg, fg) =
    when {
      claimed -> Triple(t("Claimed", "क्लेम किया गया"), PnpSuccessBg, PnpSuccess)
      unlocked -> Triple(t("Unlocked", "अनलॉक"), PnpGreenLight, PnpGreenDark)
      else -> Triple(t("Locked", "लॉक"), PnpBackgroundSecondary, PnpTextSecondary)
    }
  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.dp, PnpGreenBorder),
  ) {
    Text(
      text = label,
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun LifetimeRewardRowCard(
  item: LifetimeRewardItem,
  lifetimeAddingInr: Double,
  isClaimingThis: Boolean,
  anyClaimInFlight: Boolean,
  onClaim: () -> Unit,
) {
  val progress = (lifetimeAddingInr / item.unlockAt).coerceIn(0.0, 1.0).toFloat()
  val clampedProgressInr = minOf(lifetimeAddingInr.coerceAtLeast(0.0), item.unlockAt)
  val isSpecial1500 = item.reward >= 1500.0 || item.unlockAt > item.amount

  PnpCard(
    containerColor = if (isSpecial1500) PnpGreenSoft else PnpCardWhite,
    borderColor = if (isSpecial1500) PnpGreen else PnpGreenBorder,
    modifier = Modifier.testTag("task_card_${item.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = t(
            "${formatIndianRupeesWhole(item.amount)} Lifetime Adding",
            "${formatIndianRupeesWhole(item.amount)} लाइफटाइम जोड़ना",
          ),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = PnpTextPrimary,
        )
        Text(
          text = t(
            "${formatIndianRupeesWhole(item.reward)} Reward",
            "${formatIndianRupeesWhole(item.reward)} इनाम",
          ),
          style =
            MaterialTheme.typography.titleLarge.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
          color = PnpGreenDark,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))
      RewardStatusChip(unlocked = item.unlocked, claimed = item.claimed)
    }

    if (isSpecial1500) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = t(
          "Unlock only after ₹2,00,000 lifetime adding.",
          "केवल ₹2,00,000 लाइफटाइम जोड़ने के बाद अनलॉक होगा।",
        ),
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = PnpGreenDark,
        modifier = Modifier.testTag("task_special_1500_rule"),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    LinearProgressIndicator(
      progress = { progress },
      modifier =
        Modifier
          .fillMaxWidth()
          .height(9.dp)
          .clip(RoundedCornerShape(10.dp))
          .border(0.5.dp, PnpGreenBorder, RoundedCornerShape(10.dp)),
      color = PnpGreen,
      trackColor = if (isSpecial1500) Color.White else PnpBackgroundSecondary,
      strokeCap = StrokeCap.Round,
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text =
        t(
          "Progress: ${formatIndianRupeesWhole(clampedProgressInr)} / ${formatIndianRupeesWhole(item.unlockAt)}",
          "प्रगति: ${formatIndianRupeesWhole(clampedProgressInr)} / ${formatIndianRupeesWhole(item.unlockAt)}",
        ),
      style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
      color = PnpTextSecondary,
      modifier = Modifier.testTag("task_progress_${item.id}"),
    )

    Spacer(modifier = Modifier.height(10.dp))

    when {
      item.claimed -> {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = PnpSuccessBg,
          border = BorderStroke(1.dp, PnpGreenBorder),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("task_claim_${item.id}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = PnpSuccess,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = t("✓ Claimed", "✓ क्लेम किया गया"),
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = PnpSuccess,
            )
          }
        }
      }

      item.unlocked -> {
        Button(
          onClick = onClaim,
          enabled = !anyClaimInFlight,
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = PnpGreen,
              contentColor = Color.White,
              disabledContainerColor = PnpGreenBorder,
              disabledContentColor = Color.White,
            ),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("task_claim_${item.id}"),
        ) {
          Icon(
            imageVector = Icons.Default.CardGiftcard,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (isClaimingThis) t("Claiming...", "क्लेम हो रहा है...")
              else t("Claim ${formatIndianRupeesWhole(item.reward)}", "${formatIndianRupeesWhole(item.reward)} क्लेम करें"),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      else -> {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (isSpecial1500) Color.White else PnpBackgroundSecondary,
          border = BorderStroke(1.dp, PnpGreenBorder),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("task_claim_${item.id}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = PnpTextSecondary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = t(
                "Locked — Add ${formatIndianRupeesWhole(item.unlockAt)}",
                "लॉक — ${formatIndianRupeesWhole(item.unlockAt)} जोड़ें",
              ),
              style = MaterialTheme.typography.labelLarge,
              color = PnpTextSecondary,
            )
          }
        }
      }
    }
  }
}
