package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CurrencyType
import com.example.model.DemoTransaction
import com.example.model.PnpUiState
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.model.USDT_CONFIGURED_RATE_LABEL
import com.example.model.USDT_RATE_DISPLAY_LABEL
import com.example.model.convertUsdtToInr
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatUsdt
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizeRuntimeMessage
import com.example.ui.i18n.t
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpBackgroundSecondary
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary

@Composable
fun PaymentHistoryScreen(
  state: PnpUiState,
  initialCurrency: CurrencyType = state.preferredCurrency,
  onCurrencySelected: (CurrencyType) -> Unit,
  onOpenOrderByCode: (String) -> Unit,
  onOpenUsdtDeposit: () -> Unit = {},
  onOpenWallet: () -> Unit = {},
  onShowMessage: (String) -> Unit,
  onBack: (() -> Unit)? = null,
) {
  val clipboard = LocalClipboardManager.current
  var selectedTab by remember { mutableStateOf(TransactionTab.RECEIVE) }
  var selectedCurrency by remember(initialCurrency) { mutableStateOf(initialCurrency) }
  var selectedStatusFilter by remember { mutableStateOf<TxStatus?>(null) }
  var searchQuery by remember { mutableStateOf("") }

  val filteredTransactions =
    remember(state.transactions, selectedTab, selectedCurrency, selectedStatusFilter, searchQuery) {
      state.transactions.filter { tx ->
        tx.tab == selectedTab &&
          tx.currency == selectedCurrency &&
          (selectedStatusFilter == null || tx.status == selectedStatusFilter) &&
          (searchQuery.isBlank() ||
            tx.orderCode.contains(searchQuery, ignoreCase = true) ||
            tx.title.contains(searchQuery, ignoreCase = true))
      }
    }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(title = t("Payment History", "भुगतान इतिहास"), onBack = onBack)

    // Receive and Purchase Tabs
    TabRow(
      selectedTabIndex = selectedTab.ordinal,
      containerColor = PnpCardWhite,
      contentColor = PnpGreen,
      divider = { HorizontalDivider(color = PnpGreenBorder) },
      indicator = { tabPositions ->
        TabRowDefaults.SecondaryIndicator(
          modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
          color = PnpGreen,
        )
      },
    ) {
      Tab(
        selected = selectedTab == TransactionTab.RECEIVE,
        onClick = { selectedTab = TransactionTab.RECEIVE },
        text = { Text(t("Receive", "प्राप्त"), fontWeight = FontWeight.SemiBold) },
        selectedContentColor = PnpGreen,
        unselectedContentColor = PnpTextSecondary,
        modifier = Modifier.testTag("payment_tab_receive"),
      )
      Tab(
        selected = selectedTab == TransactionTab.PURCHASE,
        onClick = { selectedTab = TransactionTab.PURCHASE },
        text = { Text(t("Purchase", "खरीद"), fontWeight = FontWeight.SemiBold) },
        selectedContentColor = PnpGreen,
        unselectedContentColor = PnpTextSecondary,
        modifier = Modifier.testTag("payment_tab_purchase"),
      )
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Balance Card (₹200 Preview), Reward Info, Pending Info
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color.Transparent,
          shadowElevation = 3.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(PnpGreen, PnpGreenDark)))
                .padding(16.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = t(
                      "Wallet Balance (${selectedCurrency.label})",
                      "वॉलेट बैलेंस (${selectedCurrency.label})",
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.9f),
                  )
                  Text(
                    text =
                      if (selectedCurrency == CurrencyType.INR) formatInr(state.previewBalanceInr)
                      else formatUsdt(state.previewBalanceUsdt),
                    style =
                      MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                      ),
                    color = Color.White,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text =
                      if (selectedCurrency == CurrencyType.INR)
                        "≈ ${formatUsdt(state.previewBalanceUsdt)} • $USDT_CONFIGURED_RATE_LABEL"
                      else
                        "≈ ${formatInr(convertUsdtToInr(state.previewBalanceUsdt))} • $USDT_CONFIGURED_RATE_LABEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.testTag("wallet_usdt_rate_label"),
                  )
                }
                DemoBadge(text = t("NON-WITHDRAWABLE", "निकासी-रहित"), darkBackdrop = true)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp),
                  color = Color.White.copy(alpha = 0.16f),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                      text = t("Rewards", "इनाम"),
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.88f),
                    )
                    Text(
                      text = formatInr(state.previewRewardInr),
                      style =
                        MaterialTheme.typography.titleSmall.copy(
                          fontFamily = JetBrainsMono,
                          fontWeight = FontWeight.Bold,
                        ),
                      color = Color.White,
                    )
                    Text(
                      text = t(
                        "Payable: ${formatInr(state.actualPayableRewardInr)}",
                        "देय: ${formatInr(state.actualPayableRewardInr)}",
                      ),
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.8f),
                    )
                  }
                }
                Surface(
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp),
                  color = Color.White.copy(alpha = 0.16f),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                      text = t("Pending", "लंबित"),
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.88f),
                    )
                    Text(
                      text = formatInr(state.previewPendingInr),
                      style =
                        MaterialTheme.typography.titleSmall.copy(
                          fontFamily = JetBrainsMono,
                          fontWeight = FontWeight.Bold,
                        ),
                      color = Color.White,
                    )
                    Text(
                      text = t("Verification Required", "सत्यापन आवश्यक"),
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.8f),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // INR & USDT Tabs + Search + Filter Chips
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CurrencyTabPill(
              label = "INR (₹)",
              selected = selectedCurrency == CurrencyType.INR,
              tag = "currency_tab_inr",
              modifier = Modifier.weight(1f),
              onClick = {
                selectedCurrency = CurrencyType.INR
                onCurrencySelected(CurrencyType.INR)
              },
            )
            CurrencyTabPill(
              label = "USDT (₮)",
              selected = selectedCurrency == CurrencyType.USDT,
              tag = "currency_tab_usdt",
              modifier = Modifier.weight(1f),
              onClick = {
                selectedCurrency = CurrencyType.USDT
                onCurrencySelected(CurrencyType.USDT)
              },
            )
          }

          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PnpGreen) },
            placeholder = {
              Text(
                t("Search transaction or order reference...", "लेनदेन या ऑर्डर संदर्भ खोजें..."),
                color = PnpTextSecondary,
              )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PnpGreen,
                unfocusedBorderColor = PnpGreenBorder,
                focusedContainerColor = PnpCardWhite,
                unfocusedContainerColor = PnpBackgroundSecondary,
              ),
            modifier = Modifier.fillMaxWidth().testTag("payment_search_input"),
          )

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = selectedStatusFilter == null,
                onClick = { selectedStatusFilter = null },
                label = { Text(t("All", "सभी")) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = PnpCardWhite,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = PnpGreen,
                    selectedLabelColor = Color.White,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedStatusFilter == null,
                    borderColor = PnpGreenBorder,
                    selectedBorderColor = PnpGreen,
                  ),
                modifier = Modifier.testTag("payment_filter_all"),
              )
            }
            item {
              FilterChip(
                selected = selectedStatusFilter == TxStatus.SUCCESS,
                onClick = {
                  selectedStatusFilter =
                    if (selectedStatusFilter == TxStatus.SUCCESS) null else TxStatus.SUCCESS
                },
                label = { Text(t("Successful", "सफल")) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = PnpCardWhite,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = PnpGreen,
                    selectedLabelColor = Color.White,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedStatusFilter == TxStatus.SUCCESS,
                    borderColor = PnpGreenBorder,
                    selectedBorderColor = PnpGreen,
                  ),
                modifier = Modifier.testTag("payment_filter_success"),
              )
            }
            item {
              FilterChip(
                selected = selectedStatusFilter == TxStatus.FAILED,
                onClick = {
                  selectedStatusFilter =
                    if (selectedStatusFilter == TxStatus.FAILED) null else TxStatus.FAILED
                },
                label = { Text(t("Failed", "विफल")) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = PnpCardWhite,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = PnpGreen,
                    selectedLabelColor = Color.White,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedStatusFilter == TxStatus.FAILED,
                    borderColor = PnpGreenBorder,
                    selectedBorderColor = PnpGreen,
                  ),
                modifier = Modifier.testTag("payment_filter_failed"),
              )
            }
            item {
              FilterChip(
                selected = selectedStatusFilter == TxStatus.PENDING,
                onClick = {
                  selectedStatusFilter =
                    if (selectedStatusFilter == TxStatus.PENDING) null else TxStatus.PENDING
                },
                label = { Text(t("Pending", "लंबित")) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = PnpCardWhite,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = PnpGreen,
                    selectedLabelColor = Color.White,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedStatusFilter == TxStatus.PENDING,
                    borderColor = PnpGreenBorder,
                    selectedBorderColor = PnpGreen,
                  ),
                modifier = Modifier.testTag("payment_filter_pending"),
              )
            }
          }
        }
      }

      item {
        PnpCard(containerColor = PnpGreenSoft) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = t("My Wallet & UPI Accounts", "मेरा वॉलेट और UPI खाते"),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PnpTextPrimary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = t(
                  "Add PhonePe, Navi, Google Pay, MobiKwik or IndusPay UPI IDs",
                  "PhonePe, Navi, Google Pay, MobiKwik या IndusPay UPI आईडी जोड़ें",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
              onClick = onOpenWallet,
              shape = RoundedCornerShape(10.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = PnpGreen,
                  contentColor = Color.White,
                ),
              modifier = Modifier.height(42.dp).testTag("payment_open_wallet_button"),
            ) {
              Text(t("Open Wallet", "वॉलेट खोलें"), style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }

      if (selectedCurrency == CurrencyType.USDT) {
        item {
          PnpCard(containerColor = PnpGreenSoft) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = t("USDT Deposit (Min 10 USDT)", "USDT जमा (न्यूनतम 10 USDT)"),
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = PnpTextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = t(
                    "BSC (BEP20) & TRON (TRC20) • $USDT_RATE_DISPLAY_LABEL (App Rate)",
                    "BSC (BEP20) और TRON (TRC20) • $USDT_RATE_DISPLAY_LABEL (ऐप दर)",
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = PnpTextSecondary,
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Button(
                onClick = onOpenUsdtDeposit,
                shape = RoundedCornerShape(10.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = PnpGreen,
                    contentColor = Color.White,
                  ),
                modifier = Modifier.height(42.dp).testTag("payment_usdt_deposit_button"),
              ) {
                Text(t("Deposit USDT", "USDT जमा करें"), style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }

      if (filteredTransactions.isEmpty()) {
        item {
          PnpCard {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.ReceiptLong,
                contentDescription = null,
                tint = PnpGreen,
                modifier = Modifier.size(40.dp),
              )
              Text(
                text = t("No matching transactions", "कोई मिलान लेनदेन नहीं"),
                style = MaterialTheme.typography.titleMedium,
                color = PnpTextPrimary,
              )
              Text(
                text = t(
                  "Adjust Receive/Purchase, INR/USDT, or status filters to view transactions.",
                  "लेनदेन देखने के लिए प्राप्त/खरीद, INR/USDT या स्थिति फ़िल्टर समायोजित करें।",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )
            }
          }
        }
      } else {
        items(filteredTransactions, key = { it.id }) { tx ->
          PaymentTransactionCard(
            tx = tx,
            onCopyCode = {
              clipboard.setText(AnnotatedString(tx.orderCode))
              onShowMessage("Order reference ${tx.orderCode} copied")
            },
            onOpenOrder = { onOpenOrderByCode(tx.orderCode) },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun CurrencyTabPill(
  label: String,
  selected: Boolean,
  tag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      modifier
        .height(44.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag(tag),
    shape = RoundedCornerShape(12.dp),
    color = if (selected) PnpGreen else PnpCardWhite,
    border = BorderStroke(1.dp, if (selected) PnpGreen else PnpGreenBorder),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) Color.White else PnpTextSecondary,
      )
    }
  }
}

@Composable
private fun PaymentTransactionCard(
  tx: DemoTransaction,
  onCopyCode: () -> Unit,
  onOpenOrder: () -> Unit,
) {
  PnpCard(onClick = onOpenOrder) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = localizeRuntimeMessage(tx.title, LocalAppLanguage.current),
        style = MaterialTheme.typography.titleSmall,
        color = PnpTextPrimary,
        modifier = Modifier.weight(1f),
      )
      StatusPill(status = tx.status)
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = t("Transaction Amount", "लेनदेन राशि"),
          style = MaterialTheme.typography.labelSmall,
          color = PnpTextSecondary,
        )
        Text(
          text =
            if (tx.currency == CurrencyType.INR) formatInr(tx.amount)
            else formatUsdt(tx.amount),
          style =
            MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
          color = PnpTextPrimary,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = t("Reward", "इनाम"),
          style = MaterialTheme.typography.labelSmall,
          color = PnpTextSecondary,
        )
        Text(
          text =
            if (tx.currency == CurrencyType.INR) "+${formatInr(tx.rewardAmount)}"
            else "+${formatUsdt(tx.rewardAmount)}",
          style =
            MaterialTheme.typography.titleSmall.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
            ),
          color = PnpGreen,
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(PnpBackgroundSecondary)
          .border(1.dp, PnpGreenBorder, RoundedCornerShape(10.dp))
          .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "${t("Ref", "संदर्भ")}: ${tx.orderCode}",
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
          color = PnpTextPrimary,
        )
        Text(
          text = "${t("Date & Time", "दिनांक और समय")}: ${tx.date}",
          style = MaterialTheme.typography.labelSmall,
          color = PnpTextSecondary,
        )
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = PnpCardWhite,
        border = BorderStroke(1.dp, PnpGreen),
        modifier = Modifier.clickable(onClick = onCopyCode),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = t("Copy reference", "संदर्भ कॉपी करें"),
            tint = PnpGreen,
            modifier = Modifier.size(13.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = t("Copy Ref", "संदर्भ कॉपी"),
            style = MaterialTheme.typography.labelSmall,
            color = PnpGreen,
          )
        }
      }
    }
  }
}
