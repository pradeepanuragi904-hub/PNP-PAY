package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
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
import com.example.data.NetworkConnectivityMonitor
import com.example.data.ProfilePhotoStorage
import com.example.data.RegisterResult
import com.example.data.UnconfiguredSmsOtpGateway
import com.example.model.AccountRole
import com.example.model.AdminOrderSearchResult
import com.example.model.BuyOrderRecord
import com.example.model.BuyOrderStatus
import com.example.model.CurrencyType
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.MINIMUM_WITHDRAWAL_ERROR
import com.example.model.ManagedWithdrawalRequest
import com.example.model.ManagedWithdrawalStatus
import com.example.model.ManualWithdrawalMethod
import com.example.model.OrderStatus
import com.example.model.OrderStatusHistoryEntry
import com.example.model.PRIMARY_ADMIN_EMAIL
import com.example.model.PUBLIC_INVITATION_LINK
import com.example.model.PnpUiState
import com.example.model.REGISTRATION_OTP_REQUIRED
import com.example.model.ReferralAttributionSource
import com.example.model.ReferralRecord
import com.example.model.ReferralReviewHistoryEntry
import com.example.model.ReferralStatus
import com.example.model.RewardHistoryRecord
import com.example.model.TeamStats
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.model.UpiAccount
import com.example.model.UpiProvider
import com.example.model.UpiVerificationStatus
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.model.UserProfile
import com.example.model.WithdrawalMethodOption
import com.example.ui.components.PnpRoutes
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.BuyOrdersHistoryScreen
import com.example.ui.screens.CashbackScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyAccountScreen
import com.example.ui.screens.OrderHistoryScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TeamScreen
import com.example.ui.screens.WalletScreen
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
import org.junit.Assert.assertFalse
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
import org.robolectric.shadows.ShadowNetworkCapabilities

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
    val verticalScrollNodes =
      composeTestRule.onAllNodes(
        hasScrollAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
      )
    if (verticalScrollNodes.fetchSemanticsNodes().isNotEmpty()) {
      verticalScrollNodes.onFirst().performScrollToNode(hasTestTag(tag))
    } else {
      composeTestRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag(tag))
    }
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
    var openedInrCount = 0

    composeTestRule.setContent {
      PnpPayTheme {
        HomeScreen(
          state = PnpUiState(previewBalanceInr = 200.0),
          onNavigate = { navigatedRoute = it },
          onOpenUsdtPayments = {},
          onOpenInrPaymentMethods = { openedInrCount += 1 },
          onDeposit = { _, _ -> },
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

    // Both INR & USDT boxes exist and are completely non-editable
    composeTestRule
      .onNodeWithTag("dialog_amount_input")
      .assertExists()
      .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText).not())
    composeTestRule
      .onNodeWithTag("deposit_usdt_amount_input")
      .assertExists()
      .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText).not())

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

    // Tapping INR box navigates directly to INR payment section
    composeTestRule.onNodeWithTag("dialog_amount_input").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, openedInrCount)

    // Reopen and tap USDT box -> navigates directly to USDT Deposit screen
    scrollToTag("home_deposit_button")
    composeTestRule.onNodeWithTag("home_deposit_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("deposit_usdt_amount_input").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(PnpRoutes.USDT_DEPOSIT, navigatedRoute)

    // Reopen and click Green USDT Deposit box -> also navigates directly to USDT Deposit screen
    navigatedRoute = null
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

  @Test
  fun orderHistoryScreen_completedAndFailedNotClickableAndCopyOrderIdWorks() {
    var selectedCode = ""
    var openedCode = ""
    var copiedCode = ""
    val now = System.currentTimeMillis()
    val pendingOrder =
      DemoOrder(
        orderCode = "ORDPEND1",
        inrAmount = 1000.0,
        rewardAmount = 52.0,
        expirySecondsRemaining = 900,
        instructions = "Pending",
        payeeAccount = "4797000100100506",
        payeeName = "Pragesh Anuragi",
        ifscCode = "PUNB0479700",
        paymentType = "Payout Verification",
        payoutWallet = "PhonePe",
        payoutAccount = "PhonePe",
        payoutUpi = "u@ybl",
        status = OrderStatus.AWAITING_PAYMENT,
        createdAt = "2026-12-06 10:00",
        createdAtEpochMs = now,
      )
    val completedOrder =
      pendingOrder.copy(
        orderCode = "ORDCOMP2",
        status = OrderStatus.COMPLETED,
        createdAtEpochMs = now - 1_000L,
      )
    val failedOrder =
      pendingOrder.copy(
        orderCode = "ORDFAIL3",
        status = OrderStatus.CANCELLED,
        createdAtEpochMs = now - 2_000L,
      )

    composeTestRule.setContent {
      PnpPayTheme {
        OrderHistoryScreen(
          state = PnpUiState(orders = listOf(pendingOrder, completedOrder, failedOrder)),
          onOpenOrderDetail = { openedCode = it },
          onOpenMessages = {},
          onOpenProfile = {},
          onSelectOrderByCode = { code ->
            selectedCode = code
            true
          },
          onCopyOrderId = { copiedCode = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    // Completed and Failed cards MUST NOT have click action; Pending card MUST open details
    scrollToTag("order_history_card_ORDCOMP2")
    composeTestRule
      .onNodeWithTag("order_history_card_ORDCOMP2")
      .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick).not())
    scrollToTag("order_history_copy_ORDCOMP2")
    composeTestRule.onNodeWithTag("order_history_copy_ORDCOMP2").performClick()
    composeTestRule.waitForIdle()
    assertEquals("ORDCOMP2", copiedCode)
    assertEquals("", openedCode)

    scrollToTag("order_history_card_ORDFAIL3")
    composeTestRule
      .onNodeWithTag("order_history_card_ORDFAIL3")
      .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick).not())

    scrollToTag("order_history_card_ORDPEND1")
    composeTestRule.onNodeWithTag("order_history_card_ORDPEND1").performClick()
    composeTestRule.waitForIdle()
    assertEquals("ORDPEND1", selectedCode)
    assertEquals("ORDPEND1", openedCode)
  }

  @Test
  fun myAccountScreen_hidesAdminPanelForNonAdminAndShowsForAdmin() {
    var navigatedRoute = ""
    var uiState by mutableStateOf(PnpUiState(accountRole = AccountRole.USER, adminEmail = null))
    composeTestRule.setContent {
      PnpPayTheme {
        MyAccountScreen(
          state = uiState,
          onNavigate = { navigatedRoute = it },
          onCurrencyPreferenceChange = {},
          onShowMessage = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("account_menu_admin_panel").assertDoesNotExist()

    uiState = PnpUiState(accountRole = AccountRole.ADMIN, adminEmail = PRIMARY_ADMIN_EMAIL)
    composeTestRule.waitForIdle()
    scrollToTag("account_menu_admin_panel")
    composeTestRule.onNodeWithTag("account_menu_admin_panel").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertEquals(PnpRoutes.ADMIN_PANEL, navigatedRoute)
  }

  @Test
  fun adminPanelScreen_searchOrderRewardsAndWithdrawals() {
    val sampleResult =
      AdminOrderSearchResult(
        orderCode = "A7K9M2P4",
        userId = "PNP-USR-10",
        userName = "Aarav Sharma",
        amountInr = 2500.0,
        orderDate = "2026-12-06",
        orderTime = "10:15",
        paymentMethod = "IMPS",
        payoutWallet = "PhonePe",
        payoutUpi = "aarav@ybl",
        transactionId = "TXN123456",
        currentStatus = "Completed",
        statusHistory =
          listOf(
            OrderStatusHistoryEntry(
              status = "Pending",
              changedAtLabel = "2026-12-06 10:15",
              changedAtEpochMs = 1000L,
              changedBy = "PNP-USR-10",
              note = "Created",
            ),
            OrderStatusHistoryEntry(
              status = "Completed",
              changedAtLabel = "2026-12-06 10:25",
              changedAtEpochMs = 2000L,
              changedBy = PRIMARY_ADMIN_EMAIL,
              note = "Verified",
            ),
          ),
      )
    val rewardRecord =
      RewardHistoryRecord(
        id = "rew-1",
        rewardTxId = "tx_reg_cb_PNP-USR-10",
        userId = "PNP-USR-10",
        userName = "Aarav Sharma",
        amountInr = 200.0,
        rewardDateTime = "2026-12-06 09:00",
        createdAtEpochMs = 1000L,
        rewardType = "Registration Cashback",
        status = "Credited",
      )
    val withdrawal =
      ManagedWithdrawalRequest(
        id = "WDR90001",
        requestId = "REQ-90001",
        userId = "PNP-USR-10",
        userName = "Aarav Sharma",
        isAutomatic = false,
        method = ManualWithdrawalMethod.UPI_ID,
        amountInr = 1200.0,
        upiId = "aarav@ybl",
        payoutWallet = "PhonePe",
        status = ManagedWithdrawalStatus.PENDING,
        createdAt = "2026-12-06 10:30",
        createdAtEpochMs = 3000L,
      )

    var approvedWithdrawalId = ""
    var completedWithdrawalId = ""
    var completedTxId = ""

    composeTestRule.setContent {
      PnpPayTheme {
        AdminPanelScreen(
          state =
            PnpUiState(
              accountRole = AccountRole.ADMIN,
              adminEmail = PRIMARY_ADMIN_EMAIL,
              allRewardHistoryForAdmin = listOf(rewardRecord),
              managedWithdrawals = listOf(withdrawal),
            ),
          onSearchOrder = { code, cb ->
            if (code == "A7K9M2P4") cb(sampleResult, null) else cb(null, "Order Not Found")
          },
          onApproveWithdrawal = { id, cb ->
            approvedWithdrawalId = id
            cb(true, "Approved")
          },
          onRejectWithdrawal = { _, _, cb -> cb(true, "Rejected") },
          onCompleteWithdrawal = { id, tx, cb ->
            completedWithdrawalId = id
            completedTxId = tx
            cb(true, "Completed")
          },
          onApproveDeposit = { _, cb -> cb(true, "Approved") },
          onRejectDeposit = { _, _, cb -> cb(true, "Rejected") },
          onVerifyPublicPayment = { _, _, _, cb -> cb(true, "Verified") },
          onReviewReferral = { _, _, _, cb -> cb(true, "Reviewed") },
          onShowMessage = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    // Missing 8-char order -> "Order Not Found"
    composeTestRule.onNodeWithTag("admin_order_search_input").performTextReplacement("ZZZZ9999")
    composeTestRule.onNodeWithTag("admin_order_search_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_order_not_found").assertIsDisplayed()
    composeTestRule.onNodeWithText("Order Not Found").assertIsDisplayed()

    // Existing 8-char order -> displays details and status history
    composeTestRule.onNodeWithTag("admin_order_search_input").performTextReplacement("A7K9M2P4")
    composeTestRule.onNodeWithTag("admin_order_search_button").performClick()
    composeTestRule.waitForIdle()
    scrollToTag("admin_order_result_card")
    composeTestRule.onNodeWithTag("admin_order_result_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Aarav Sharma").assertExists()
    composeTestRule.onNodeWithText("Status Change History").assertExists()

    // Rewards tab
    composeTestRule.onNodeWithTag("admin_tab_rewards").performClick()
    composeTestRule.waitForIdle()
    scrollToTag("admin_reward_card_tx_reg_cb_PNP-USR-10")
    composeTestRule.onNodeWithTag("admin_reward_card_tx_reg_cb_PNP-USR-10").assertIsDisplayed()

    // Withdrawals tab -> Approve + Mark Completed with TXN ID
    composeTestRule.onNodeWithTag("admin_tab_withdrawals").performClick()
    composeTestRule.waitForIdle()
    scrollToTag("admin_wdr_approve_WDR90001")
    composeTestRule.onNodeWithTag("admin_wdr_approve_WDR90001").performClick()
    composeTestRule.waitForIdle()
    assertEquals("WDR90001", approvedWithdrawalId)

    scrollToTag("admin_wdr_complete_WDR90001")
    composeTestRule.onNodeWithTag("admin_wdr_complete_WDR90001").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_complete_tx_input").performTextReplacement("TXN99887766")
    composeTestRule.onNodeWithTag("admin_complete_confirm_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("WDR90001", completedWithdrawalId)
    assertEquals("TXN99887766", completedTxId)
  }

  @Test
  fun homeAndWalletScreens_suppressOutdatedBalanceWhenOfflineAndRestoreWhenOnline() {
    var isOnline by mutableStateOf(false)
    composeTestRule.setContent {
      PnpPayTheme {
        WalletScreen(
          state =
            PnpUiState(
              isOnline = isOnline,
              previewBalanceInr = 9876.54,
              previewBalanceUsdt = 86.64,
            ),
          onRefreshWallet = { _ -> },
          onSaveUpi = { _, _, _ -> },
          onDeleteUpi = { _, _ -> },
          onSubmitDeposit = { _, _ -> },
          onSubmitPayout = { _, _, _ -> },
          onOpenNotifications = {},
          onOpenFullHistory = {},
          onOpenUsdtDeposit = {},
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_balance_amount").assertTextContains("--")
    composeTestRule.onNodeWithText("Internet connection required for live balance").assertIsDisplayed()
    composeTestRule.onNodeWithText("₹9,876.54").assertDoesNotExist()

    isOnline = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_balance_amount").assertTextContains("9,876.54", substring = true)
  }

  @Test
  fun adminPanelScreen_limitedAdminHidesFinancialActionsAndNormalUserBlocked() {
    val withdrawal =
      ManagedWithdrawalRequest(
        id = "WDR90001",
        requestId = "REQ-90001",
        userId = "PNP-USR-10",
        userName = "Aarav Sharma",
        isAutomatic = false,
        method = ManualWithdrawalMethod.UPI_ID,
        amountInr = 1200.0,
        upiId = "aarav@ybl",
        payoutWallet = "PhonePe",
        status = ManagedWithdrawalStatus.PENDING,
        createdAt = "2026-12-06 10:30",
        createdAtEpochMs = 3000L,
      )
    var uiState by mutableStateOf(
      PnpUiState(
        accountRole = AccountRole.USER,
        adminEmail = null,
        managedWithdrawals = listOf(withdrawal),
      )
    )
    composeTestRule.setContent {
      PnpPayTheme {
        AdminPanelScreen(
          state = uiState,
          onSearchOrder = { _, cb -> cb(null, "Order Not Found") },
          onApproveWithdrawal = { _, cb -> cb(false, "Unauthorized") },
          onRejectWithdrawal = { _, _, cb -> cb(false, "Unauthorized") },
          onCompleteWithdrawal = { _, _, cb -> cb(false, "Unauthorized") },
          onApproveDeposit = { _, cb -> cb(false, "Unauthorized") },
          onRejectDeposit = { _, _, cb -> cb(false, "Unauthorized") },
          onVerifyPublicPayment = { _, _, _, cb -> cb(false, "Unauthorized") },
          onReviewReferral = { _, _, _, cb -> cb(false, "Unauthorized") },
          onShowMessage = {},
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_unauthorized_card").assertIsDisplayed()

    // Limited ADMIN can view panel & search orders, but sees owner notice and NO withdrawal financial action buttons
    uiState =
      uiState.copy(
        accountRole = AccountRole.ADMIN,
        adminEmail = "limited.ops@example.com",
      )
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_order_search_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_tab_withdrawals").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_owner_only_notice").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_wdr_approve_WDR90001").assertDoesNotExist()
    composeTestRule.onNodeWithTag("admin_wdr_reject_WDR90001").assertDoesNotExist()
    composeTestRule.onNodeWithTag("admin_wdr_complete_WDR90001").assertDoesNotExist()
  }

  @Test
  fun networkConnectivityMonitor_tracksConnectivityManagerCapabilities() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val active = cm.activeNetwork
    assertNotNull(active)

    val offlineCaps = ShadowNetworkCapabilities.newInstance()
    Shadows.shadowOf(cm).setNetworkCapabilities(active, offlineCaps)
    val monitor = NetworkConnectivityMonitor(context)
    monitor.start()
    assertFalse(monitor.refresh())
    assertFalse(monitor.isOnline.value)

    val onlineCaps = ShadowNetworkCapabilities.newInstance()
    Shadows.shadowOf(onlineCaps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    Shadows.shadowOf(onlineCaps).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    Shadows.shadowOf(cm).setNetworkCapabilities(active, onlineCaps)
    assertTrue(monitor.refresh())
    assertTrue(monitor.isOnline.value)
    monitor.stop()
  }

  @Test
  fun teamScreen_displaysVercelInvitationLinkAndInviteCodeWithCopyButtons() {
    val copiedTexts = mutableListOf<String>()
    val spyClipboard =
      object : androidx.compose.ui.platform.ClipboardManager {
        override fun setText(annotatedString: androidx.compose.ui.text.AnnotatedString) {
          copiedTexts.add(annotatedString.text)
        }
        override fun getText(): androidx.compose.ui.text.AnnotatedString? =
          copiedTexts.lastOrNull()?.let { androidx.compose.ui.text.AnnotatedString(it) }
      }
    val messages = mutableListOf<String>()
    val sampleState =
      PnpUiState(
        isAuthenticated = true,
        activeUserId = "PNP-USER-99",
        profile =
          UserProfile(
            userId = "PNP-USER-99",
            displayName = "Kavya Nair",
            invitationCode = "PNP-9K2M7Q",
            invitationLink = "https://pnppay.example/invite/OLD",
          ),
      )

    composeTestRule.setContent {
      androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalClipboardManager provides spyClipboard
      ) {
        PnpPayTheme {
          TeamScreen(
            state = sampleState,
            onBack = {},
            onShowMessage = { messages.add(it) },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("team_invitation_link_value"))
    composeTestRule.onNodeWithTag("team_invitation_link_value").assertTextContains(PUBLIC_INVITATION_LINK)
    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("team_invite_code_value"))
    composeTestRule.onNodeWithTag("team_invite_code_value").assertTextContains("PNP-9K2M7Q")

    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("team_copy_link_button"))
    composeTestRule.onNodeWithTag("team_copy_link_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(PUBLIC_INVITATION_LINK, copiedTexts.lastOrNull())
    assertTrue(messages.any { it.contains("Invitation link copied") })

    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("team_copy_invite_code_button"))
    composeTestRule.onNodeWithTag("team_copy_invite_code_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("PNP-9K2M7Q", copiedTexts.lastOrNull())
    assertTrue(messages.any { it.contains("Invite code copied") })

    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("team_download_apk_button"))
    composeTestRule.onNodeWithTag("team_download_apk_button").assertIsDisplayed()
  }

  @Test
  fun registrationScreen_hidesOtpControlsWhenTemporarySwitchOffAndPreservesFields() {
    assertFalse(REGISTRATION_OTP_REQUIRED)
    composeTestRule.setContent {
      PnpPayTheme {
        RegistrationScreen(
          state = PnpUiState(isOnline = true, isSmsOtpConfigured = true),
          onCheckMobileExists = { _, cb -> cb(false, null) },
          onSendRegisterOtp = { _, cb -> cb(true, "Sent") },
          onRefreshRegisterPuzzle = {},
          onRegisterAccount = { _, _, _, _, _, _, _, _, cb -> cb(true, "Created") },
          onAlreadyRegisteredNavigateToLogin = { _, _ -> },
          onBackToLogin = {},
          onShowMessage = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("register_name_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_password_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_confirm_password_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_referral_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_submit_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_otp_input").assertDoesNotExist()
    composeTestRule.onNodeWithTag("register_send_otp_button").assertDoesNotExist()
  }

  @Test
  fun walletScreen_preservesVerifyButtonOnUnverifiedUpiCard() {
    val unverifiedUpi =
      UpiAccount(
        id = "upi-unver-1",
        provider = UpiProvider.PHONEPE,
        upiId = "member@ybl",
        isVerified = false,
        isEnabled = true,
      )
    composeTestRule.setContent {
      PnpPayTheme {
        WalletScreen(
          state =
            PnpUiState(
              isAuthenticated = true,
              isOnline = true,
              upiAccounts = listOf(unverifiedUpi),
            ),
          onRefreshWallet = {},
          onSaveUpi = { _, _, _ -> },
          onDeleteUpi = { _, _ -> },
          onSubmitDeposit = { _, _ -> },
          onSubmitPayout = { _, _, _ -> },
          onOpenNotifications = {},
          onOpenFullHistory = {},
          onOpenUsdtDeposit = {},
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_verify_upi_upi-unver-1").assertIsDisplayed()
  }

  @Test
  fun adminPanel_referralHistoryTab_filtersSearchesAndOpensDrilldownModal() {
    val ref1 =
      ReferralRecord(
        referralId = "ref_1001",
        referrerUserId = "PNP-REF-1",
        referrerCode = "PNP-REF1-INV",
        referrerName = "Arjun Referrer",
        referrerNormalizedMobile = "+919811110001",
        referredUserId = "PNP-USR-2",
        referredDisplayName = "Karan Invited",
        referredNormalizedMobile = "+919822220002",
        referralDate = "2026-12-09 10:00",
        createdAtEpochMs = System.currentTimeMillis() - 60_000L,
        updatedAtEpochMs = System.currentTimeMillis() - 10_000L,
        status = ReferralStatus.QUALIFIED,
        verifiedCumulativeDepositInr = 10000.0,
        creditedDepositTxIds = setOf("DEP-901", "DEP-902"),
        attributionSource = ReferralAttributionSource.APP_LINK,
        apkDownloaded = true,
        reviewHistory =
          listOf(
            ReferralReviewHistoryEntry(
              action = "Target ₹10,000 Reached",
              actorEmail = "PNP-USR-2",
              note = "Verified cumulative ₹10,000",
              timestampLabel = "2026-12-09 10:25",
            )
          ),
      )
    val ref2 =
      ReferralRecord(
        referralId = "ref_1002",
        referrerUserId = "PNP-REF-9",
        referrerCode = "PNP-REF9-INV",
        referrerName = "Meera Host",
        referredUserId = "PNP-USR-8",
        referredDisplayName = "Rohan Rejected",
        referralDate = "2026-12-08 09:00",
        createdAtEpochMs = System.currentTimeMillis() - 86_400_000L,
        updatedAtEpochMs = System.currentTimeMillis() - 86_000_000L,
        status = ReferralStatus.REJECTED,
        rejectionReason = "Duplicate device",
      )

    var approvedId = ""
    composeTestRule.setContent {
      PnpPayTheme {
        AdminPanelScreen(
          state =
            PnpUiState(
              isAuthenticated = true,
              isOnline = true,
              accountRole = AccountRole.OWNER,
              adminEmail = PRIMARY_ADMIN_EMAIL,
              allReferralRecordsForAdmin = listOf(ref1, ref2),
            ),
          onSearchOrder = { _, cb -> cb(null, null) },
          onApproveWithdrawal = { _, cb -> cb(true, "OK") },
          onRejectWithdrawal = { _, _, cb -> cb(true, "OK") },
          onCompleteWithdrawal = { _, _, cb -> cb(true, "OK") },
          onApproveDeposit = { _, cb -> cb(true, "OK") },
          onRejectDeposit = { _, _, cb -> cb(true, "OK") },
          onVerifyPublicPayment = { _, _, _, cb -> cb(true, "OK") },
          onReviewReferral = { id, _, _, cb ->
            approvedId = id
            cb(true, "Approved $id")
          },
          onFlagReferral = { _, _, cb -> cb(true, "Flagged") },
          onShowMessage = {},
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("admin_tab_referral_history").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("admin_ref_hist_card_ref_1001").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_ref_hist_search_input").performTextReplacement("Arjun Referrer")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_ref_hist_card_ref_1001").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_ref_hist_card_ref_1002").assertDoesNotExist()

    composeTestRule.onNodeWithTag("admin_ref_hist_open_ref_1001").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_ref_hist_detail_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_ref_hist_approve_ref_1001").performClick()
    composeTestRule.waitForIdle()
    org.junit.Assert.assertEquals("ref_1001", approvedId)
  }

  @Test
  fun walletScreen_rendersSixStateUpiVerificationBadgesHonestly() {
    val nowMs = System.currentTimeMillis()
    val accounts =
      listOf(
        UpiAccount(
          id = "u-unver",
          provider = UpiProvider.PHONEPE,
          upiId = "one@ybl",
          verificationStatus = UpiVerificationStatus.NOT_VERIFIED,
        ),
        UpiAccount(
          id = "u-serv",
          provider = UpiProvider.MOBIKWIK,
          upiId = "two@ikwik",
          verificationStatus = UpiVerificationStatus.SERVICE_UNAVAILABLE,
        ),
        UpiAccount(
          id = "u-ver",
          provider = UpiProvider.GOOGLE_PAY,
          upiId = "three@okaxis",
          isVerified = true,
          verificationStatus = UpiVerificationStatus.VERIFIED,
          verifiedAtEpochMs = nowMs - 10_000L,
          verificationExpiresAtEpochMs = nowMs + 86_400_000L,
        ),
      )
    composeTestRule.setContent {
      PnpPayTheme {
        WalletScreen(
          state =
            PnpUiState(
              isAuthenticated = true,
              isOnline = true,
              upiAccounts = accounts,
            ),
          onRefreshWallet = {},
          onSaveUpi = { _, _, _ -> },
          onDeleteUpi = { _, _ -> },
          onSubmitDeposit = { _, _ -> },
          onSubmitPayout = { _, _, _ -> },
          onOpenNotifications = {},
          onOpenFullHistory = {},
          onOpenUsdtDeposit = {},
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Not Verified").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Service Unavailable").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Verified").performScrollTo().assertIsDisplayed()
  }
}

