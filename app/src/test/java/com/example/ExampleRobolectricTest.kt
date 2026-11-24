package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.model.OrderStatus
import com.example.viewmodel.PnpPayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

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

  @Test
  fun appName_isPnpPay() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("PNP Pay", appName)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun viewModel_previewBalanceRemains200_andOrderScoreMessageStatesWork() = runTest {
    val vm = PnpPayViewModel()
    assertEquals(200.00, vm.uiState.value.previewBalanceInr, 0.01)
    assertEquals(0.00, vm.uiState.value.actualPayableRewardInr, 0.01)

    var depositMsg = ""
    vm.requestDepositPreview(500.0, "UPI Preview") { depositMsg = it }
    advanceUntilIdle()
    assertTrue(depositMsg.contains("Pending"))
    // Preview balance remains strictly ₹200.00 without backend verification
    assertEquals(200.00, vm.uiState.value.previewBalanceInr, 0.01)

    // Create, attach receipt, and continue a preview order (5.2% reward on ₹200 = ₹10.40)
    vm.createNewPreviewOrder(200.0) {}
    advanceUntilIdle()
    val createdOrder = vm.uiState.value.activeOrder!!
    assertEquals(OrderStatus.AWAITING_PAYMENT, createdOrder.status)
    assertEquals(10.40, createdOrder.rewardAmount, 0.01)

    // Verify all cashback offers use 5.2% rate
    assertTrue(vm.uiState.value.cashbackOffers.all { it.cashbackPercent == 5.2 })

    vm.attachOrderReceipt(createdOrder.orderCode, null, true)
    assertEquals(OrderStatus.PENDING_REVIEW, vm.uiState.value.activeOrder!!.status)

    var continueMsg = ""
    vm.continueOrderPreview(createdOrder.orderCode) { continueMsg = it }
    advanceUntilIdle()
    assertTrue(continueMsg.contains("Pending Backend Review"))
    assertEquals(OrderStatus.PENDING_REVIEW, vm.uiState.value.activeOrder!!.status)

    // Score rollout logs request while preserving ₹200.00 preview balance
    val beforeScore = vm.uiState.value.currentScore
    vm.rollOutScorePreview(100.0) {}
    advanceUntilIdle()
    assertEquals(beforeScore - 100.0, vm.uiState.value.currentScore, 0.01)
    assertEquals(200.00, vm.uiState.value.previewBalanceInr, 0.01)

    // Mark all messages read
    vm.markAllMessagesRead()
    assertEquals(0, vm.uiState.value.unreadMessageCount)
  }

  @Test
  fun navigation_acrossAllMainAndSecondaryScreens_rendersExpectedHeadings() {
    composeTestRule.waitForIdle()

    // Home screen visible with ₹200.00 preview balance and Deposit/Withdrawal buttons
    composeTestRule.onNodeWithText("₹200.00").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_deposit_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_withdrawal_button").assertIsDisplayed()

    // Navigate to Team via Home shortcut
    composeTestRule.onNodeWithTag("shortcut_team").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Team").assertIsDisplayed()
    composeTestRule.onNodeWithTag("back_button").performClick()
    composeTestRule.waitForIdle()

    // Navigate to Cashback via Task shortcut
    composeTestRule.onNodeWithTag("shortcut_task").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Cashback").assertIsDisplayed()
    composeTestRule.onNodeWithTag("back_button").performClick()
    composeTestRule.waitForIdle()

    // Navigate to Messages via Notification bell
    composeTestRule.onNodeWithTag("home_notifications_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Message").assertIsDisplayed()
    composeTestRule.onNodeWithTag("back_button").performClick()
    composeTestRule.waitForIdle()

    // Bottom Navigation: Payment
    composeTestRule.onNodeWithTag("nav_payment").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Payment History").assertIsDisplayed()
    composeTestRule.onNodeWithTag("payment_filter_success").assertIsDisplayed()
    composeTestRule.onNodeWithTag("payment_filter_failed").assertIsDisplayed()
    composeTestRule.onNodeWithTag("payment_filter_pending").assertIsDisplayed()

    // Bottom Navigation: Center Order shortcut
    composeTestRule.onNodeWithTag("nav_center_order").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Order").assertIsDisplayed()
    composeTestRule.onNodeWithTag("order_continue_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("order_cancel_button").assertIsDisplayed()

    // Bottom Navigation: Statistics
    composeTestRule.onNodeWithTag("nav_statistics").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Statistics").assertIsDisplayed()

    // Bottom Navigation: My Account -> Score & Tutorials
    composeTestRule.onNodeWithTag("nav_account").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("My Account").assertIsDisplayed()
    composeTestRule.onNodeWithText("₹200.00 preview").assertIsDisplayed()

    composeTestRule.onNodeWithTag("account_menu_score").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Score").assertIsDisplayed()
    composeTestRule.onNodeWithTag("back_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("account_menu_tutorials").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Tutorials").assertIsDisplayed()
    composeTestRule.onNodeWithText("Sell Tutorial").assertIsDisplayed()
    composeTestRule.onNodeWithText("Buy Payout Order").assertIsDisplayed()
    composeTestRule.onNodeWithText("UPI Link Tutorial").assertIsDisplayed()
  }
}
