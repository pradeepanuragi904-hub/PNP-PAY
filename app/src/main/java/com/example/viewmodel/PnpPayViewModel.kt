package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.PnpPreferencesRepository
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.CashbackCategory
import com.example.model.CashbackOffer
import com.example.model.TEAM_B_COMMISSION_RATE_PERCENT
import com.example.model.calculateCashbackReward
import com.example.model.calculateTeamBCommission
import com.example.model.CurrencyType
import com.example.model.DemoMessage
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.OrderStatus
import com.example.model.PnpUiState
import com.example.model.PromoBanner
import com.example.model.ScoreRecord
import com.example.model.TeamMember
import com.example.model.TeamStats
import com.example.model.TransactionTab
import com.example.model.TutorialItem
import com.example.model.TxStatus
import com.example.model.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class PnpPayViewModel(
  private val prefsRepository: PnpPreferencesRepository? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(createInitialState())
  val uiState: StateFlow<PnpUiState> = _uiState.asStateFlow()

  init {
    startOrderCountdownTicker()
    observePreferences()
  }

  private fun observePreferences() {
    val repo = prefsRepository ?: return
    viewModelScope.launch {
      repo.preferencesFlow.collect { prefs ->
        _uiState.update { state ->
          val rate =
            when {
              prefs.preferredScoreTier.contains("1.25") -> 1.25
              prefs.preferredScoreTier.contains("1.10") -> 1.10
              else -> 1.0
            }
          state.copy(
            preferredCurrency = prefs.preferredCurrency,
            scoreTier = prefs.preferredScoreTier,
            scoreConversionRate = rate,
          )
        }
      }
    }
  }

  private fun startOrderCountdownTicker() {
    viewModelScope.launch {
      while (true) {
        delay(1000L)
        _uiState.update { state ->
          val updatedOrders =
            state.orders.map { order ->
              if (
                order.status == OrderStatus.AWAITING_PAYMENT &&
                  order.expirySecondsRemaining > 0
              ) {
                order.copy(expirySecondsRemaining = order.expirySecondsRemaining - 1)
              } else {
                order
              }
            }
          state.copy(orders = updatedOrders)
        }
      }
    }
  }

  fun setPreferredCurrency(currency: CurrencyType) {
    _uiState.update { it.copy(preferredCurrency = currency) }
    viewModelScope.launch { prefsRepository?.savePreferredCurrency(currency) }
  }

  fun resetPreviewData() {
    viewModelScope.launch {
      setLoading(true, "Resetting preview state...")
      delay(400L)
      val currentCurrency = _uiState.value.preferredCurrency
      _uiState.value = createInitialState().copy(preferredCurrency = currentCurrency)
    }
  }

  fun requestDepositPreview(amountInr: Double, methodLabel: String, onDone: (String) -> Unit) {
    viewModelScope.launch {
      setLoading(true, "Validating deposit request...")
      delay(450L)
      val code = generateOrderCode("DEP")
      val newTx =
        DemoTransaction(
          id = "tx-${System.currentTimeMillis()}",
          orderCode = code,
          title = "Deposit Request ($methodLabel • Backend Required)",
          tab = TransactionTab.RECEIVE,
          currency = CurrencyType.INR,
          amount = amountInr,
          rewardAmount = 0.0,
          date = "2026-11-24 09:50",
          status = TxStatus.PENDING,
        )
      _uiState.update { state ->
        state.copy(
          previewPendingInr = (state.previewPendingInr + amountInr).roundToTwoDecimals(),
          transactions = listOf(newTx) + state.transactions,
          isLoading = false,
          loadingMessage = "",
        )
      }
      onDone("Preview deposit request $code logged as Pending. Balance stays ₹200.00 until backend verification.")
    }
  }

  fun requestWithdrawalPreview(amountInr: Double, targetUpi: String, onDone: (String) -> Unit) {
    viewModelScope.launch {
      setLoading(true, "Checking withdrawal eligibility...")
      delay(450L)
      _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
      onDone(
        "₹200.00 is a non-withdrawable preview balance. Connect an authorized backend & payment provider to withdraw ₹${formatAmount(amountInr)} to $targetUpi."
      )
    }
  }

  fun selectOrder(index: Int) {
    _uiState.update { state ->
      if (index in state.orders.indices) state.copy(activeOrderIndex = index) else state
    }
  }

  fun selectOrderByCode(orderCode: String): Boolean {
    val idx = _uiState.value.orders.indexOfFirst { it.orderCode == orderCode }
    return if (idx >= 0) {
      _uiState.update { it.copy(activeOrderIndex = idx) }
      true
    } else {
      false
    }
  }

  fun createNewPreviewOrder(amountInr: Double, onCreated: (String) -> Unit) {
    viewModelScope.launch {
      setLoading(true, "Creating preview order...")
      delay(400L)
      val code = generateOrderCode("ORD")
      val previewReward = calculateCashbackReward(amountInr)
      val newOrder =
        DemoOrder(
          orderCode = code,
          inrAmount = amountInr,
          rewardAmount = previewReward,
          expirySecondsRemaining = 900,
          instructions =
            "PREVIEW MODE ONLY: Do not enter real banking credentials or send real money. Attach a sample receipt or tap Continue to preview backend submission.",
          payeeAccount = "PREVIEW-ESCROW-0042",
          payeeName = "PNP Preview Merchant Desk",
          ifscCode = "PNPP0000001",
          paymentType = "UPI / IMPS (Preview)",
          payoutWallet = _uiState.value.profile.payoutWallet,
          payoutAccount = _uiState.value.profile.payoutAccount,
          payoutUpi = _uiState.value.profile.payoutUpi,
          status = OrderStatus.AWAITING_PAYMENT,
          createdAt = "2026-11-24 09:50",
        )
      _uiState.update { state ->
        state.copy(
          orders = listOf(newOrder) + state.orders,
          activeOrderIndex = 0,
          previewPendingInr = (state.previewPendingInr + amountInr).roundToTwoDecimals(),
          isLoading = false,
          loadingMessage = "",
        )
      }
      onCreated("Preview order $code created")
    }
  }

  fun attachOrderReceipt(orderCode: String, uriString: String?, useSample: Boolean) {
    _uiState.update { state ->
      val updated =
        state.orders.map { order ->
          if (order.orderCode == orderCode) {
            order.copy(
              voucherUri = uriString,
              hasSampleVoucher = useSample || uriString != null,
              status =
                if (order.status == OrderStatus.AWAITING_PAYMENT) {
                  OrderStatus.PENDING_REVIEW
                } else {
                  order.status
                },
            )
          } else {
            order
          }
        }
      state.copy(orders = updated)
    }
  }

  fun cancelOrder(orderCode: String, onDone: (String) -> Unit) {
    viewModelScope.launch {
      setLoading(true, "Cancelling preview order...")
      delay(350L)
      var cancelledAmount = 0.0
      _uiState.update { state ->
        val updatedOrders =
          state.orders.map { order ->
            if (order.orderCode == orderCode) {
              cancelledAmount = order.inrAmount
              order.copy(status = OrderStatus.CANCELLED, expirySecondsRemaining = 0)
            } else {
              order
            }
          }
        val cancelledTx =
          DemoTransaction(
            id = "tx-${System.currentTimeMillis()}",
            orderCode = orderCode,
            title = "Cancelled Preview Order",
            tab = TransactionTab.PURCHASE,
            currency = CurrencyType.INR,
            amount = cancelledAmount,
            rewardAmount = 0.0,
            date = "2026-11-24 09:52",
            status = TxStatus.FAILED,
          )
        state.copy(
          orders = updatedOrders,
          previewPendingInr =
            (state.previewPendingInr - cancelledAmount).coerceAtLeast(0.0).roundToTwoDecimals(),
          transactions = listOf(cancelledTx) + state.transactions,
          isLoading = false,
          loadingMessage = "",
        )
      }
      onDone("Preview order $orderCode cancelled")
    }
  }

  fun continueOrderPreview(orderCode: String, onDone: (String) -> Unit) {
    viewModelScope.launch {
      setLoading(true, "Submitting to preview review...")
      delay(500L)
      var orderAmount = 0.0
      var previewReward = 0.0
      _uiState.update { state ->
        val updatedOrders =
          state.orders.map { order ->
            if (order.orderCode == orderCode) {
              orderAmount = order.inrAmount
              previewReward = order.rewardAmount
              order.copy(
                status = OrderStatus.PENDING_REVIEW,
                hasSampleVoucher = true,
              )
            } else {
              order
            }
          }
        val pendingTx =
          DemoTransaction(
            id = "tx-${System.currentTimeMillis()}",
            orderCode = orderCode,
            title = "Order Submitted (Awaiting Verified Backend)",
            tab = TransactionTab.PURCHASE,
            currency = CurrencyType.INR,
            amount = orderAmount,
            rewardAmount = previewReward,
            date = "2026-11-24 09:53",
            status = TxStatus.PENDING,
          )
        state.copy(
          orders = updatedOrders,
          previewRewardInr = (state.previewRewardInr + previewReward).roundToTwoDecimals(),
          transactions = listOf(pendingTx) + state.transactions,
          isLoading = false,
          loadingMessage = "",
        )
      }
      onDone(
        "Order $orderCode moved to Pending Backend Review. Actual settlement requires an authorized payment provider."
      )
    }
  }

  fun updateCashbackQuantity(offerId: String, delta: Int) {
    _uiState.update { state ->
      val updated =
        state.cashbackOffers.map { offer ->
          if (offer.id == offerId) {
            val nextQty = (offer.selectedQuantity + delta).coerceIn(1, offer.maxQuantity)
            offer.copy(selectedQuantity = nextQty)
          } else {
            offer
          }
        }
      state.copy(cashbackOffers = updated)
    }
  }

  fun receiveCashbackOffer(offerId: String, onDone: (String) -> Unit) {
    val offer = _uiState.value.cashbackOffers.firstOrNull { it.id == offerId } ?: return
    val totalAmount = (offer.orderAmountInr * offer.selectedQuantity).roundToTwoDecimals()
    val totalPreviewReward = calculateCashbackReward(totalAmount)
    viewModelScope.launch {
      setLoading(true, "Preparing preview cashback order...")
      delay(400L)
      val code = generateOrderCode("CBK")
      val newOrder =
        DemoOrder(
          orderCode = code,
          inrAmount = totalAmount,
          rewardAmount = totalPreviewReward,
          expirySecondsRemaining = 900,
          instructions =
            "PREVIEW CASHBACK ORDER (${offer.title} × ${offer.selectedQuantity}): Estimated $CASHBACK_RATE_PERCENT% preview reward is ₹${formatAmount(totalPreviewReward)}. Payable rewards are ₹0.00 until backend verification.",
          payeeAccount = "PREVIEW-CBK-0091",
          payeeName = "PNP Preview Cashback Desk",
          ifscCode = "PNPP0000002",
          paymentType =
            if (offer.category == CashbackCategory.USDT) "USDT TRC20 (Preview)"
            else "UPI / IMPS (Preview)",
          payoutWallet = _uiState.value.profile.payoutWallet,
          payoutAccount = _uiState.value.profile.payoutAccount,
          payoutUpi = _uiState.value.profile.payoutUpi,
          status = OrderStatus.AWAITING_PAYMENT,
          createdAt = "2026-11-24 09:54",
        )
      _uiState.update { state ->
        val updatedOffers =
          state.cashbackOffers.map { item ->
            if (item.id == offerId) item.copy(isClaimed = true) else item
          }
        state.copy(
          cashbackOffers = updatedOffers,
          orders = listOf(newOrder) + state.orders,
          activeOrderIndex = 0,
          previewPendingInr = (state.previewPendingInr + totalAmount).roundToTwoDecimals(),
          previewRewardInr = (state.previewRewardInr + totalPreviewReward).roundToTwoDecimals(),
          isLoading = false,
          loadingMessage = "",
        )
      }
      onDone("Preview order $code prepared (+₹${formatAmount(totalPreviewReward)} preview reward)")
    }
  }

  fun cancelCashbackClaim(offerId: String, onDone: (String) -> Unit) {
    _uiState.update { state ->
      val updated =
        state.cashbackOffers.map { item ->
          if (item.id == offerId) item.copy(isClaimed = false, selectedQuantity = 1) else item
        }
      state.copy(cashbackOffers = updated)
    }
    onDone("Reset cashback selection")
  }

  fun confirmCashbackBatch(onDone: (String) -> Unit) {
    val activeOffers = _uiState.value.cashbackOffers.filter { it.isClaimed }
    val targetOffer = activeOffers.firstOrNull() ?: _uiState.value.cashbackOffers.firstOrNull()
    if (targetOffer != null) {
      receiveCashbackOffer(targetOffer.id, onDone)
    }
  }

  fun changeScoreTier(newTier: String, newRate: Double) {
    _uiState.update { it.copy(scoreTier = newTier, scoreConversionRate = newRate) }
    viewModelScope.launch { prefsRepository?.savePreferredScoreTier(newTier) }
  }

  fun rollOutScorePreview(pointsToRollOut: Double, onDone: (String) -> Unit) {
    viewModelScope.launch {
      setLoading(true, "Logging preview roll out...")
      delay(450L)
      val ref = generateOrderCode("SCR")
      val newRecord =
        ScoreRecord(
          id = "sc-${System.currentTimeMillis()}",
          title = "Preview Score Roll Out Request",
          date = "2026-11-24 09:55",
          monthTag = "Nov 2026",
          reference = ref,
          pointsDelta = -pointsToRollOut,
          isRollOut = true,
        )
      _uiState.update { state ->
        state.copy(
          currentScore =
            (state.currentScore - pointsToRollOut).coerceAtLeast(0.0).roundToTwoDecimals(),
          scoreHistory = listOf(newRecord) + state.scoreHistory,
          isLoading = false,
          loadingMessage = "",
        )
      }
      onDone(
        "Logged preview roll out for ${formatAmount(pointsToRollOut)} pts ($ref). ₹200.00 preview balance remains unchanged until backend payout."
      )
    }
  }

  fun markMessageRead(messageId: String) {
    _uiState.update { state ->
      state.copy(
        messages =
          state.messages.map { msg ->
            if (msg.id == messageId) msg.copy(isUnread = false) else msg
          }
      )
    }
  }

  fun markAllMessagesRead() {
    _uiState.update { state ->
      state.copy(messages = state.messages.map { it.copy(isUnread = false) })
    }
  }

  private fun setLoading(loading: Boolean, message: String) {
    _uiState.update { it.copy(isLoading = loading, loadingMessage = message) }
  }

  private fun generateOrderCode(prefix: String): String {
    val suffix = (100000..999999).random()
    return "$prefix-2026-$suffix"
  }

  private fun Double.roundToTwoDecimals(): Double = (this * 100.0).roundToInt() / 100.0

  private fun formatAmount(value: Double): String = String.format("%,.2f", value)

  class Factory(private val repo: PnpPreferencesRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return PnpPayViewModel(repo) as T
    }
  }

  companion object {
    private fun createInitialState(): PnpUiState {
      val profile = UserProfile()
      val banners =
        listOf(
          PromoBanner(
            id = "banner-1",
            tag = "PREVIEW CASHBACK",
            title = "$CASHBACK_RATE_PERCENT% Cashback Preview",
            subtitle = "Calculate $CASHBACK_RATE_PERCENT% simulated rewards across ₹200–₹10,000 order slots.",
            ctaLabel = "View Cashback",
            isPurpleTheme = true,
            targetRoute = "cashback",
          ),
          PromoBanner(
            id = "banner-2",
            tag = "GUIDES & TEAM",
            title = "Level B (2%) & C Referral Preview",
            subtitle = "Inspect 2% Level B & 1.5% Level C commission structure and UPI tutorials.",
            ctaLabel = "Open Tutorials",
            isPurpleTheme = false,
            targetRoute = "tutorials",
          ),
        )

      val orders =
        listOf(
          DemoOrder(
            orderCode = "ORD-2026-884120",
            inrAmount = 200.00,
            rewardAmount = calculateCashbackReward(200.00),
            expirySecondsRemaining = 865,
            instructions =
              "PREVIEW MODE: ₹200.00 preview order. Never submit real banking credentials or initiate real transfers here. Attach a sample receipt or tap Continue to test status updates.",
            payeeAccount = "PREVIEW-ESCROW-0042",
            payeeName = "PNP Preview Merchant Desk",
            ifscCode = "PNPP0000001",
            paymentType = "UPI / IMPS (Preview)",
            payoutWallet = profile.payoutWallet,
            payoutAccount = profile.payoutAccount,
            payoutUpi = profile.payoutUpi,
            status = OrderStatus.AWAITING_PAYMENT,
            createdAt = "2026-11-24 09:05",
          ),
          DemoOrder(
            orderCode = "ORD-2026-883905",
            inrAmount = 500.00,
            rewardAmount = calculateCashbackReward(500.00),
            expirySecondsRemaining = 0,
            instructions =
              "PREVIEW ORDER RECORD: Sample order awaiting verified backend confirmation.",
            payeeAccount = "PREVIEW-ESCROW-0042",
            payeeName = "PNP Preview Merchant Desk",
            ifscCode = "PNPP0000001",
            paymentType = "UPI (Preview)",
            payoutWallet = profile.payoutWallet,
            payoutAccount = profile.payoutAccount,
            payoutUpi = profile.payoutUpi,
            status = OrderStatus.PENDING_REVIEW,
            hasSampleVoucher = true,
            createdAt = "2026-11-23 18:40",
          ),
        )

      val transactions =
        listOf(
          DemoTransaction(
            id = "tx-1",
            orderCode = "ORD-2026-884120",
            title = "Preview Order Slot",
            tab = TransactionTab.PURCHASE,
            currency = CurrencyType.INR,
            amount = 200.00,
            rewardAmount = calculateCashbackReward(200.00),
            date = "2026-11-24 09:05",
            status = TxStatus.PENDING,
          ),
          DemoTransaction(
            id = "tx-2",
            orderCode = "RCV-2026-771204",
            title = "Sample Cashback Entry",
            tab = TransactionTab.RECEIVE,
            currency = CurrencyType.INR,
            amount = 200.00,
            rewardAmount = calculateCashbackReward(200.00),
            date = "2026-11-24 08:30",
            status = TxStatus.SUCCESS,
          ),
          DemoTransaction(
            id = "tx-3",
            orderCode = "UST-2026-662019",
            title = "USDT Preview Entry",
            tab = TransactionTab.RECEIVE,
            currency = CurrencyType.USDT,
            amount = 2.38,
            rewardAmount = calculateCashbackReward(2.38),
            date = "2026-11-23 21:15",
            status = TxStatus.SUCCESS,
          ),
          DemoTransaction(
            id = "tx-4",
            orderCode = "ORD-2026-883905",
            title = "Sample Payout Review",
            tab = TransactionTab.RECEIVE,
            currency = CurrencyType.INR,
            amount = 500.00,
            rewardAmount = calculateCashbackReward(500.00),
            date = "2026-11-23 18:40",
            status = TxStatus.PENDING,
          ),
          DemoTransaction(
            id = "tx-5",
            orderCode = "PUR-2026-550112",
            title = "Expired Preview Order",
            tab = TransactionTab.PURCHASE,
            currency = CurrencyType.INR,
            amount = 300.00,
            rewardAmount = 0.00,
            date = "2026-11-22 14:20",
            status = TxStatus.FAILED,
          ),
          DemoTransaction(
            id = "tx-6",
            orderCode = "UST-2026-441098",
            title = "Sample USDT Order",
            tab = TransactionTab.PURCHASE,
            currency = CurrencyType.USDT,
            amount = 5.00,
            rewardAmount = calculateCashbackReward(5.00),
            date = "2026-11-21 11:05",
            status = TxStatus.SUCCESS,
          ),
        )

      val teamMembers =
        listOf(
          TeamMember("m-1", "Rohan Verma (Sample)", "Level B", 3400.0, calculateTeamBCommission(3400.0), "2026-11-10", true),
          TeamMember("m-2", "Priya Nair (Sample)", "Level B", 2850.0, calculateTeamBCommission(2850.0), "2026-11-12", true),
          TeamMember("m-3", "Karan Patel (Sample)", "Level B", 3100.0, calculateTeamBCommission(3100.0), "2026-11-14", true),
          TeamMember("m-4", "Sneha Iyer (Sample)", "Level B", 2450.0, calculateTeamBCommission(2450.0), "2026-11-17", false),
          TeamMember("m-5", "Vikram Singh (Sample)", "Level C", 2100.0, 69.0, "2026-11-18", true),
          TeamMember("m-6", "Ananya Das (Sample)", "Level C", 1850.0, 58.0, "2026-11-19", true),
          TeamMember("m-7", "Devika Rao (Sample)", "Level C", 1500.0, 51.0, "2026-11-21", true),
          TeamMember("m-8", "Nikhil Joshi (Sample)", "Level C", 1150.0, 42.0, "2026-11-22", false),
        )

      val cashbackOffers =
        listOf(
          CashbackOffer(
            id = "cb-1",
            title = "Starter ₹200 Preview Slot",
            category = CashbackCategory.FAST_PAYOUT,
            orderAmountInr = 200.00,
            cashbackPercent = CASHBACK_RATE_PERCENT,
            rewardInr = calculateCashbackReward(200.00),
            maxQuantity = 5,
            selectedQuantity = 1,
            isTopPick = true,
          ),
          CashbackOffer(
            id = "cb-2",
            title = "Priority Payout Preview",
            category = CashbackCategory.FAST_PAYOUT,
            orderAmountInr = 1000.00,
            cashbackPercent = CASHBACK_RATE_PERCENT,
            rewardInr = calculateCashbackReward(1000.00),
            maxQuantity = 4,
            selectedQuantity = 1,
            isTopPick = true,
          ),
          CashbackOffer(
            id = "cb-3",
            title = "VIP Tier Preview Slot",
            category = CashbackCategory.VIP_TIER,
            orderAmountInr = 2500.00,
            cashbackPercent = CASHBACK_RATE_PERCENT,
            rewardInr = calculateCashbackReward(2500.00),
            maxQuantity = 3,
            selectedQuantity = 1,
            isTopPick = true,
          ),
          CashbackOffer(
            id = "cb-4",
            title = "USDT Settlement Preview",
            category = CashbackCategory.USDT,
            orderAmountInr = 5000.00,
            cashbackPercent = CASHBACK_RATE_PERCENT,
            rewardInr = calculateCashbackReward(5000.00),
            maxQuantity = 2,
            selectedQuantity = 1,
            isTopPick = false,
          ),
        )

      val scoreHistory =
        listOf(
          ScoreRecord(
            id = "sc-1",
            title = "Daily Preview Check-In",
            date = "2026-11-24 08:00",
            monthTag = "Nov 2026",
            reference = "REF-SC-20261124-01",
            pointsDelta = 50.00,
          ),
          ScoreRecord(
            id = "sc-2",
            title = "Level B Activity Sample",
            date = "2026-11-22 19:15",
            monthTag = "Nov 2026",
            reference = "REF-SC-20261122-08",
            pointsDelta = 180.00,
          ),
          ScoreRecord(
            id = "sc-3",
            title = "Preview Score Roll Out",
            date = "2026-11-18 14:40",
            monthTag = "Nov 2026",
            reference = "REF-SC-20261118-04",
            pointsDelta = -300.00,
            isRollOut = true,
          ),
          ScoreRecord(
            id = "sc-4",
            title = "October Streak Sample",
            date = "2026-10-31 23:50",
            monthTag = "Oct 2026",
            reference = "REF-SC-20261031-12",
            pointsDelta = 420.00,
          ),
        )

      val messages =
        listOf(
          DemoMessage(
            id = "msg-1",
            title = "Welcome to PNP Pay Preview",
            preview = "Your ₹200.00 non-withdrawable preview balance is ready to explore.",
            body =
              "PNP Pay displays a ₹200.00 preview balance (≈ 2.38 USDT) so you can explore every screen, filter, and interactive workflow. Actual deposits, withdrawals, and payment confirmations require a connected backend.",
            timestamp = "2026-11-24 09:00",
            category = "System",
            isUnread = true,
          ),
          DemoMessage(
            id = "msg-2",
            title = "Preview Order ORD-2026-884120",
            preview = "₹200.00 preview order active with live countdown.",
            body =
              "Open the Order tab to view payment instructions, copy preview references, attach a sample receipt, or cancel the preview order.",
            timestamp = "2026-11-24 09:05",
            category = "Order",
            isUnread = true,
          ),
          DemoMessage(
            id = "msg-3",
            title = "Team Commission Summary",
            preview = "Sample Level B (${TEAM_B_COMMISSION_RATE_PERCENT.toInt()}%) & C commission metrics updated.",
            body =
              "Review your Level B (${TEAM_B_COMMISSION_RATE_PERCENT.toInt()}% simulated rate) and Level C (1.5% simulated rate) preview breakdown in the Team screen.",
            timestamp = "2026-11-23 20:30",
            category = "Team",
            isUnread = false,
          ),
        )

      val tutorials =
        listOf(
          TutorialItem(
            id = "tut-1",
            title = "Sell Tutorial",
            subtitle = "Understand order layout, receipt upload, and preview status flow.",
            date = "2026-11-20",
            duration = "2 min guide",
            steps =
              listOf(
                "1. Open the Order tab from the center bottom navigation button.",
                "2. Check the ₹200.00 order amount, reference code, and expiry countdown.",
                "3. Copy the preview payment details using the Copy buttons.",
                "4. Upload a sample receipt via Photo Picker and tap Continue or Cancel.",
              ),
          ),
          TutorialItem(
            id = "tut-2",
            title = "Buy Payout Order",
            subtitle = "How to calculate cashback rewards and prepare payout orders.",
            date = "2026-11-21",
            duration = "3 min guide",
            steps =
              listOf(
                "1. Open Cashback from Home's Task shortcut or My Account.",
                "2. Switch between All, Fast Payout, VIP Tier, and USDT category tabs.",
                "3. Adjust the quantity selector to preview calculated rewards.",
                "4. Tap Receive or Confirm to open a preview order.",
              ),
          ),
          TutorialItem(
            id = "tut-3",
            title = "UPI Link Tutorial",
            subtitle = "Configure and copy your preview UPI handle safely.",
            date = "2026-11-22",
            duration = "2 min guide",
            steps =
              listOf(
                "1. View your UPI handle on My Account or inside any active Order.",
                "2. Tap the Copy icon to copy the preview UPI handle.",
                "3. Never enter real bank passwords or PINs inside preview screens.",
              ),
          ),
        )

      return PnpUiState(
        profile = profile,
        banners = banners,
        transactions = transactions,
        orders = orders,
        teamStats = TeamStats(),
        teamMembers = teamMembers,
        cashbackOffers = cashbackOffers,
        scoreHistory = scoreHistory,
        messages = messages,
        tutorials = tutorials,
      )
    }
  }
}
