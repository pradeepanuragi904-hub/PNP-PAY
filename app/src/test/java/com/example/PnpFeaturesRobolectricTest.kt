package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultAuthAccountService
import com.example.data.DepositPointsResult
import com.example.data.InMemoryAuthDatabaseBackend
import com.example.data.ProfilePhotoStorage
import com.example.data.RegisterResult
import com.example.data.UnconfiguredSmsOtpGateway
import com.example.model.AccountRole
import com.example.model.BuyOrderRecord
import com.example.model.BuyOrderStatus
import com.example.model.CurrencyType
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.MINIMUM_WITHDRAWAL_ERROR
import com.example.model.OrderStatus
import com.example.model.PnpUiState
import com.example.model.TeamStats
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.model.WithdrawalMethodOption
import com.example.ui.components.PnpRoutes
import com.example.ui.screens.BuyOrdersHistoryScreen
import com.example.ui.screens.CashbackScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrderHistoryScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TeamScreen
import com.example.ui.screens.WithdrawalScreen
import com.example.ui.theme.PnpPayTheme
import com.example.viewmodel.PnpPayViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PnpFeaturesRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private val testDispatcher = StandardTestDispatcher()

  @OptIn(ExperimentalCoroutinesApi::class)
  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  private fun scrollToTag(tag: String) {
    composeTestRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag(tag))
    composeTestRule.onNodeWithTag(tag).performScrollTo()
  }

  @Test
  fun homeScreen_supportButtonOpensTelegramLiveChat_excludesCashbackAndRoutesSeeAllToOrder() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).clearStartedServices()
    var navigatedRoute: String? = null
    val state =
      PnpUiState(
        isAuthenticated = true,
        transactions =
          listOf(
            DemoTransaction(
              id = "tx-cbk-home",
              orderCode = "CBK-HOME-1",
              title = "Cashback Reward Entry",
              tab = TransactionTab.RECEIVE,
              currency = CurrencyType.INR,
              amount = 200.0,
              rewardAmount = 10.4,
              date = "2026-11-26 10:00",
              status = TxStatus.SUCCESS,
              isCashbackOrder = true,
            ),
            DemoTransaction(
              id = "tx-ord-home",
              orderCode = "ORD-HOME-1",
              title = "Order Slot Payment",
              tab = TransactionTab.PURCHASE,
              currency = CurrencyType.INR,
              amount = 500.0,
              rewardAmount = 26.0,
              date = "2026-11-26 11:00",
              status = TxStatus.PENDING,
              isCashbackOrder = false,
            ),
          ),
      )

    var withdrawCallbackInvoked = false
    composeTestRule.setContent {
      PnpPayTheme {
        HomeScreen(
          state = state,
          onNavigate = { navigatedRoute = it },
          onOpenUsdtPayments = {},
          onDeposit = { _, _ -> },
          onWithdraw = { _, _ -> withdrawCallbackInvoked = true },
          onUploadProfilePhoto = { _, _ -> },
          onRemoveProfilePhoto = {},
          onShowMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    // Cashback row excluded from Home Recent Transactions; regular Order row displayed
    composeTestRule.onNodeWithText("Cashback Reward Entry").assertDoesNotExist()
    scrollToTag("home_see_all_button")
    composeTestRule.onNodeWithTag("home_see_all_button").performClick()
    assertEquals(PnpRoutes.ORDER, navigatedRoute)

    // Withdrawal dialog rejects <= ₹500 without invoking onWithdraw
    scrollToTag("home_withdrawal_button")
    composeTestRule.onNodeWithTag("home_withdrawal_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dialog_amount_input").performTextReplacement("500")
    composeTestRule.onNodeWithTag("dialog_submit_amount").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText(MINIMUM_WITHDRAWAL_ERROR).assertExists()
    assertTrue(!withdrawCallbackInvoked)
    composeTestRule.onNodeWithText("Cancel").performClick()
    composeTestRule.waitForIdle()

    // Support icon opens Telegram link
    scrollToTag("home_support_button")
    composeTestRule.onNodeWithTag("home_support_button").assertIsDisplayed().performClick()
    val startedIntent = Shadows.shadowOf(app).nextStartedActivity
    assertNotNull(startedIntent)
    assertEquals(Intent.ACTION_VIEW, startedIntent.action)
    assertEquals("https://t.me/Pnppaylivechat", startedIntent.dataString)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun statisticsScreen_removes6MShowsCoinsAndCompletesPointsAndCoinRedemption() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val reg =
      (authService.registerAccount(
        fullName = "Priya Sharma",
        rawMobile = "+919855566677",
        password = "StrongPass9",
        confirmPassword = "StrongPass9",
        otpCode = null,
        referralCode = "",
      ) as RegisterResult.Success).account
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    vm.loginWithPassword(
      fullMobile = "+919855566677",
      password = "StrongPass9",
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    // 1,000 registration pts + 2,000 verified deposit pts = 3,000 pts, plus 200 purchase Coins
    assertEquals(0.0, vm.uiState.value.previewRewardInr, 0.001)
    assertEquals(1000.0, vm.uiState.value.currentScore, 0.001)
    authService.awardVerifiedDepositPoints(
      userId = reg.userId,
      depositTxId = "dep-ui-10k",
      verifiedAmountInr = 10000.0,
      referenceCode = "UI10K",
      noteTitle = "Verified Deposit",
    ) as DepositPointsResult.Awarded
    authService.awardVerifiedPurchaseCoins(
      userId = reg.userId,
      orderCode = "BUY-UI-1",
      verifiedPurchaseInr = 1000.0,
    )
    vm.loginWithPassword(
      fullMobile = "+919855566677",
      password = "StrongPass9",
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    var redeemedMessage = ""
    composeTestRule.setContent {
      PnpPayTheme {
        StatisticsScreen(
          state = vm.uiState.value,
          onNavigate = {},
          onRedeemPoints = { pts, reqId, onDone ->
            vm.redeemPoints(pts, reqId) { ok, msg ->
              redeemedMessage = msg
              onDone(ok, msg)
            }
          },
          onRedeemCoins = { coins, reqId, onDone ->
            vm.redeemCoins(coins, reqId) { ok, msg ->
              redeemedMessage = msg
              onDone(ok, msg)
            }
          },
        )
      }
    }

    composeTestRule.waitForIdle()
    // 6M option removed; 7D preserved
    composeTestRule.onNodeWithTag("stats_filter_7d").assertIsDisplayed()
    composeTestRule.onNodeWithTag("stats_filter_6m").assertDoesNotExist()
    composeTestRule.onNodeWithText("6M").assertDoesNotExist()

    composeTestRule.onNodeWithTag("stats_dashboard_balance").assertTextContains("₹0.00")
    scrollToTag("stats_available_points_value")
    composeTestRule.onNodeWithTag("stats_available_points_value").assertTextContains("3,000", substring = true)
    scrollToTag("stats_available_coins_value")
    composeTestRule.onNodeWithTag("stats_available_coins_value").assertTextContains("200.00", substring = true)

    // Redeem 500 pts -> +₹5.00
    scrollToTag("stats_redeem_points_button")
    composeTestRule.onNodeWithTag("stats_redeem_points_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("stats_redeem_points_input").performTextReplacement("500")
    composeTestRule.onNodeWithTag("stats_redeem_continue_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Confirm Points Redemption").assertIsDisplayed()
    composeTestRule.onNodeWithTag("stats_redeem_confirm_button").performClick()
    advanceUntilIdle()
    composeTestRule.waitForIdle()

    assertTrue(redeemedMessage.contains("500 pts"))
    assertEquals(2500.0, vm.uiState.value.currentScore, 0.001)
    assertEquals(500.0, vm.uiState.value.redeemedPoints, 0.001)
    assertEquals(205.00, vm.uiState.value.previewBalanceInr, 0.001)

    // Redeem 100 Coins at 2% -> +₹2.00
    scrollToTag("stats_redeem_coins_button")
    composeTestRule.onNodeWithTag("stats_redeem_coins_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("stats_redeem_coins_input").performTextReplacement("100")
    composeTestRule.onNodeWithTag("stats_redeem_coins_continue_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Confirm Coins Redemption (2%)").assertIsDisplayed()
    composeTestRule.onNodeWithTag("stats_redeem_coins_confirm_button").performClick()
    advanceUntilIdle()
    composeTestRule.waitForIdle()

    assertEquals(100.0, vm.uiState.value.coins, 0.001)
    assertEquals(100.0, vm.uiState.value.redeemedCoins, 0.001)
    assertEquals(207.00, vm.uiState.value.previewBalanceInr, 0.001)
  }

  @Test
  fun cashbackScreen_removesFiltersAndOrderListWhilePreservingFivePointTwoRate() {
    composeTestRule.setContent {
      PnpPayTheme {
        CashbackScreen(
          state = PnpUiState(previewBalanceInr = 200.0, previewRewardInr = 26.0),
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("cashback_rate_headline").assertTextContains("5.2% Cashback")
    composeTestRule.onNodeWithTag("cashback_program_details").assertIsDisplayed()
    composeTestRule.onNodeWithText("Fast Payout").assertDoesNotExist()
    composeTestRule.onNodeWithText("VIP Tier").assertDoesNotExist()
    composeTestRule.onNodeWithText("Order List").assertDoesNotExist()
  }

  @Test
  fun orderHistoryScreen_displaysTabsNoticeFiltersAllStatusesNoNewOrderAndExcludesCashback() {
    val nowMs = 1764170000000L
    var openedOrder: String? = null
    val sampleOrders =
      listOf(
        DemoOrder(
          orderCode = "PNP783452",
          inrAmount = 1000.0,
          rewardAmount = 52.0,
          expirySecondsRemaining = 800,
          instructions = "Pay",
          payeeAccount = "ACC1",
          payeeName = "Desk",
          ifscCode = "PNPP001",
          paymentType = "IMPS",
          payoutWallet = "PhonePe",
          payoutAccount = "A1",
          payoutUpi = "u@ybl",
          status = OrderStatus.AWAITING_PAYMENT,
          voucherUri = null,
          hasSampleVoucher = false,
          createdAt = "2026-11-26 21:15",
          createdAtEpochMs = nowMs,
        ),
        DemoOrder(
          orderCode = "RCV783451",
          inrAmount = 2000.0,
          rewardAmount = 104.0,
          expirySecondsRemaining = 0,
          instructions = "Wait",
          payeeAccount = "ACC2",
          payeeName = "Desk",
          ifscCode = "PNPP001",
          paymentType = "Payout Verification",
          payoutWallet = "PhonePe",
          payoutAccount = "A1",
          payoutUpi = "u@ybl",
          status = OrderStatus.PENDING_REVIEW,
          voucherUri = "content://picker/1.jpg",
          hasSampleVoucher = true,
          createdAt = "2026-11-26 20:50",
          createdAtEpochMs = nowMs - 1000,
        ),
        DemoOrder(
          orderCode = "CBK-EXCLUDED-99",
          inrAmount = 5000.0,
          rewardAmount = 260.0,
          expirySecondsRemaining = 900,
          instructions = "CASHBACK ORDER",
          payeeAccount = "CBK",
          payeeName = "Desk",
          ifscCode = "PNPP002",
          paymentType = "UPI",
          payoutWallet = "PhonePe",
          payoutAccount = "A1",
          payoutUpi = "u@ybl",
          status = OrderStatus.AWAITING_PAYMENT,
          createdAt = "2026-11-26 19:00",
          isCashbackOrder = true,
          createdAtEpochMs = nowMs - 2000,
        ),
      )

    composeTestRule.setContent {
      PnpPayTheme {
        OrderHistoryScreen(
          state = PnpUiState(orders = sampleOrders, transactions = emptyList()),
          onOpenOrderDetail = { openedOrder = it },
          onOpenMessages = {},
          onOpenProfile = {},
          onSelectOrderByCode = { true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("order_history_banner_title").assertTextContains("Order History")
    composeTestRule.onNodeWithTag("order_history_important_notice").assertIsDisplayed()
    composeTestRule.onNodeWithText("New Order").assertDoesNotExist()
    composeTestRule.onNodeWithText("CBK-EXCLUDED-99").assertDoesNotExist()

    // Received tab active by default
    composeTestRule.onNodeWithTag("order_history_card_RCV783451").assertIsDisplayed()
    composeTestRule.onNodeWithText("Under Review").assertIsDisplayed()
    composeTestRule.onNodeWithText("Please Wait...").assertIsDisplayed()

    // Switch to Purchase tab -> shows unpaid no-screenshot order
    composeTestRule.onNodeWithTag("order_history_tab_purchase").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("order_history_card_PNP783452").assertIsDisplayed()
    composeTestRule.onNodeWithText("Screenshot Not Uploaded").assertIsDisplayed()

    composeTestRule.onNodeWithTag("order_history_card_PNP783452").performClick()
    assertEquals("PNP783452", openedOrder)
  }

  @Test
  fun buyOrdersHistoryScreen_displaysTotalPriceCashbackTotalGetAndPaymentCodeOnly() {
    val buyOrder =
      BuyOrderRecord(
        id = "bo-1",
        orderCode = "BUY-9001",
        paymentCode = "PAY-554433",
        totalPriceInr = 1000.0,
        cashbackInr = 52.0,
        totalGetInr = 1052.0,
        status = BuyOrderStatus.COMPLETED,
        createdAtLabel = "2026-11-26 20:00",
        createdAtEpochMs = System.currentTimeMillis(),
        coinsEarned = 200.0,
      )
    var copiedMsg = ""
    composeTestRule.setContent {
      PnpPayTheme {
        BuyOrdersHistoryScreen(
          state = PnpUiState(buyOrders = listOf(buyOrder)),
          onBack = {},
          onShowMessage = { copiedMsg = it },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("buy_orders_30_days_chip").assertIsDisplayed()
    scrollToTag("buy_order_copy_bo-1")
    composeTestRule.onNodeWithTag("buy_order_card_bo-1").assertIsDisplayed()
    composeTestRule.onNodeWithText("PAY-554433").assertIsDisplayed()
    composeTestRule.onNodeWithTag("buy_order_copy_bo-1").performClick()
    assertTrue(copiedMsg.contains("PAY-554433"))
  }

  @Test
  fun teamScreen_hidesResetForUserAndShowsResetForOwnerOnly() {
    composeTestRule.setContent {
      PnpPayTheme {
        TeamScreen(
          state = PnpUiState(accountRole = AccountRole.USER, teamStats = TeamStats(totalTeamMembers = 2)),
          onBack = {},
          onShowMessage = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("team_reset_button").assertDoesNotExist()
  }

  @Test
  fun teamScreen_showsResetButtonAndConfirmationForOwner() {
    var resetInvoked = false
    composeTestRule.setContent {
      PnpPayTheme {
        TeamScreen(
          state = PnpUiState(accountRole = AccountRole.OWNER, teamStats = TeamStats(totalTeamMembers = 3)),
          onResetTeamData = { cb ->
            resetInvoked = true
            cb(true, "Reset")
          },
          onBack = {},
          onShowMessage = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    scrollToTag("team_reset_button")
    composeTestRule.onNodeWithTag("team_reset_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dialog_confirm_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(resetInvoked)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun profilePhotoStorage_savesValidatedFilesAndRejectsCorruptFakeImages() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = ProfilePhotoStorage(context = context, ioDispatcher = testDispatcher)

    val tempImage = File(context.cacheDir, "sample_avatar.png")
    val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    tempImage.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bmp.recycle()
    val uri = Uri.fromFile(tempImage)

    // Corrupt non-image file pretending to be .png is rejected by magic bytes check
    val spoofedImage = File(context.cacheDir, "spoofed_avatar.png")
    spoofedImage.writeText("NOT_A_REAL_PNG_PAYLOAD")
    val invalidRes = storage.saveUserAvatarFromUri("PNP-USERA1", Uri.fromFile(spoofedImage), nowMs = 1000L)
    assertTrue(invalidRes is ProfilePhotoStorage.SavePhotoResult.Error)
    spoofedImage.delete()

    val resA = storage.saveUserAvatarFromUri("PNP-USERA1", uri, nowMs = 1001L)
    val resB = storage.saveUserAvatarFromUri("PNP-USERB2", uri, nowMs = 1002L)

    assertTrue(resA is ProfilePhotoStorage.SavePhotoResult.Success)
    assertTrue(resB is ProfilePhotoStorage.SavePhotoResult.Success)
    val pathA = (resA as ProfilePhotoStorage.SavePhotoResult.Success).filePath
    val pathB = (resB as ProfilePhotoStorage.SavePhotoResult.Success).filePath
    assertNotEquals(pathA, pathB)
    assertTrue(File(pathA).exists())
    assertTrue(File(pathB).exists())

    // Deleting User A's photo must leave User B's photo intact
    assertTrue(storage.deleteUserAvatar("PNP-USERA1"))
    assertTrue(!File(pathA).exists())
    assertTrue(File(pathB).exists())

    storage.deleteUserAvatar("PNP-USERB2")
    tempImage.delete()
  }

  @Test
  fun withdrawalScreen_displaysCompactCardsBonusRulesNetworksStatusesAndValidatesModes() {
    var selectedNet = UsdtNetwork.BSC_BEP20
    var submittedMode: WithdrawalMethodOption? = null
    var submittedAmount = 0.0
    var submittedDest = ""

    composeTestRule.setContent {
      PnpPayTheme {
        WithdrawalScreen(
          state =
            PnpUiState(
              previewBalanceInr = 5000.0,
              actualPayableRewardInr = 1200.0,
              totalDepositsInr = 2500.0,
              selectedUsdtNetwork = selectedNet,
            ),
          onSelectUsdtNetwork = { selectedNet = it },
          onSubmitWithdrawal = { mode, amt, dest, net, onDone ->
            submittedMode = mode
            submittedAmount = amt
            submittedDest = dest
            selectedNet = net
            onDone(true, "OK")
          },
          onOpenWallet = {},
          onOpenNotifications = {},
          onShowMessage = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("withdrawal_balance_card").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("withdrawal_available_balance", useUnmergedTree = true)
      .assertTextContains("₹5,000.00")

    // INR Withdrawal section & bonus disclosure
    scrollToTag("withdrawal_inr_card")
    composeTestRule.onNodeWithText("Min. ₹1,000 • Auto Process").assertExists()
    composeTestRule.onNodeWithText("Min. ₹500 • First Deposit ₹2,500").assertExists()
    composeTestRule.onNodeWithText("Bonus: ₹200").assertExists()
    composeTestRule
      .onNodeWithText("Your own deposited funds never require an additional deposit to release or withdraw.")
      .assertExists()

    // USDT Withdrawal & Network cards
    scrollToTag("withdrawal_usdt_card")
    composeTestRule.onNodeWithText("Min. $10 • Max. $1,000").assertExists()
    composeTestRule.onNodeWithText("Min. $30 • Enter Amount").assertExists()
    composeTestRule.onNodeWithText("Wallet Address Required").assertExists()

    scrollToTag("withdrawal_network_card")
    composeTestRule.onNodeWithTag("withdrawal_net_trc20").performClick()
    assertEquals(UsdtNetwork.TRON_TRC20, selectedNet)

    scrollToTag("withdrawal_status_banner")
    composeTestRule
      .onNodeWithText("Pending • Processing • Completed • Withdrawal Received • Failed")
      .assertExists()

    // Select USDT Manual -> empty wallet address fails -> valid TRC20 address succeeds
    scrollToTag("withdrawal_option_usdt_manual")
    composeTestRule.onNodeWithTag("withdrawal_option_usdt_manual").performClick()
    composeTestRule.waitForIdle()

    scrollToTag("withdrawal_submit_cta")
    composeTestRule.onNodeWithTag("withdrawal_submit_cta").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("withdrawal_dialog_confirm").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("withdrawal_dialog_error").assertExists()

    composeTestRule
      .onNodeWithTag("withdrawal_dialog_destination_input")
      .performTextReplacement("TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25")
    composeTestRule.onNodeWithTag("withdrawal_dialog_confirm").performClick()
    composeTestRule.waitForIdle()

    assertEquals(WithdrawalMethodOption.USDT_MANUAL, submittedMode)
    assertEquals(30.0, submittedAmount, 0.001)
    assertEquals("TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25", submittedDest)
  }

  @Test
  fun requestDepositDialog_showsUsdtNetworkBoxInrUsdtInputsAndPreferredApps() {
    var navigatedRoute: String? = null
    var submittedAmount = 0.0
    var submittedMethod = ""

    composeTestRule.setContent {
      PnpPayTheme {
        HomeScreen(
          state = PnpUiState(previewBalanceInr = 200.0),
          onNavigate = { navigatedRoute = it },
          onOpenUsdtPayments = {},
          onDeposit = { amt, method ->
            submittedAmount = amt
            submittedMethod = method
          },
          onWithdraw = { _, _ -> },
          onUploadProfilePhoto = { _, _ -> },
          onRemoveProfilePhoto = {},
          onShowMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    scrollToTag("home_deposit_button")
    composeTestRule.onNodeWithTag("home_deposit_button").performClick()
    composeTestRule.waitForIdle()

    // Header & Green USDT Deposit Box
    composeTestRule.onNodeWithText("Request Deposit").assertExists()
    composeTestRule.onNodeWithText("Select your preferred deposit payment method.").assertExists()
    composeTestRule
      .onNodeWithTag("dialog_switch_usdt_deposit")
      .assertTextContains("Deposit USDT (BEP20 / ERC20 / TON / TRC20) • $10–$1,000")

    // INR & USDT apps visible
    composeTestRule.onNodeWithTag("deposit_inr_app_phonepe").assertExists()
    composeTestRule.onNodeWithTag("deposit_inr_app_paytm").assertExists()
    composeTestRule.onNodeWithTag("deposit_inr_app_gpay").assertExists()
    composeTestRule.onNodeWithTag("deposit_inr_app_mobikwik").assertExists()
    composeTestRule.onNodeWithTag("deposit_inr_app_induspay").assertExists()
    composeTestRule.onNodeWithTag("deposit_usdt_app_binance").assertExists()
    composeTestRule.onNodeWithTag("deposit_usdt_app_bybit").assertExists()
    composeTestRule.onNodeWithTag("deposit_usdt_app_trust").assertExists()
    composeTestRule.onNodeWithTag("deposit_usdt_app_metamask").assertExists()
    composeTestRule.onNodeWithTag("deposit_usdt_app_okx").assertExists()

    // USDT validation rejects below $10, then INR Paytm submission succeeds
    composeTestRule.onNodeWithTag("deposit_usdt_app_binance").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("deposit_usdt_amount_input").performScrollTo().performTextReplacement("5")
    composeTestRule.onNodeWithTag("dialog_submit_amount").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("deposit_dialog_error").performScrollTo().assertExists()

    composeTestRule.onNodeWithTag("deposit_inr_app_paytm").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("dialog_amount_input").performScrollTo().performTextReplacement("500")
    composeTestRule.onNodeWithTag("dialog_submit_amount").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(500.0, submittedAmount, 0.001)
    assertEquals("Paytm", submittedMethod)

    // Reopen and click Green USDT Deposit box -> navigates to existing Network Selection route
    scrollToTag("home_deposit_button")
    composeTestRule.onNodeWithTag("home_deposit_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dialog_switch_usdt_deposit").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(PnpRoutes.USDT_DEPOSIT, navigatedRoute)
  }

  @Test
  fun orderHistoryScreen_clickingUsdtDepositOrderOpensExactUsdtOrderDetail() {
    var selectedUsdtCode = ""
    var openedUsdtCode = ""
    val usdtOrder =
      UsdtDepositRecord(
        id = "usdt-hist-1",
        orderCode = "R202611281005009999",
        network = UsdtNetwork.TRON_TRC20,
        recipientAddress = UsdtNetwork.TRON_TRC20.walletAddress,
        tokenContract = UsdtNetwork.TRON_TRC20.usdtContractAddress,
        requestedAmountUsdt = 500.0,
        status = TxStatus.PENDING,
        verificationMessage = "Complete USDT transfer within 15 minutes.",
        createdAt = "2026-11-28 00:20",
        isAwaitingPayment = true,
        paymentExpiresAtEpochMs = System.currentTimeMillis() + 900_000L,
        createdAtEpochMs = System.currentTimeMillis(),
      )

    composeTestRule.setContent {
      PnpPayTheme {
        OrderHistoryScreen(
          state = PnpUiState(usdtDeposits = listOf(usdtOrder)),
          onOpenOrderDetail = {},
          onOpenMessages = {},
          onOpenProfile = {},
          onSelectOrderByCode = { false },
          onSelectUsdtOrderByCode = { code ->
            selectedUsdtCode = code
            true
          },
          onOpenUsdtOrderDetail = { code -> openedUsdtCode = code },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("order_history_card_R202611281005009999")
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()

    assertEquals("R202611281005009999", selectedUsdtCode)
    assertEquals("R202611281005009999", openedUsdtCode)
  }
}
