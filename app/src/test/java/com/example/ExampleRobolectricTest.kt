package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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
  fun viewModel_unauthenticatedBalanceRemains0_andOrderScoreMessageStatesWork() = runTest {
    val vm = PnpPayViewModel(enableCountdownTicker = false)
    assertEquals(0.00, vm.uiState.value.previewBalanceInr, 0.01)
    assertEquals(0.00, vm.uiState.value.actualPayableRewardInr, 0.01)

    var depositMsg = ""
    vm.requestDepositPreview(500.0, "UPI Preview") { depositMsg = it }
    advanceUntilIdle()
    assertTrue(depositMsg.contains("Pending"))
    // Unauthenticated balance remains strictly ₹0.00 without backend verification
    assertEquals(0.00, vm.uiState.value.previewBalanceInr, 0.01)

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

    // Initial statistics baseline starts at ₹0 reward and 0 points
    val initialVmState = PnpPayViewModel(enableCountdownTicker = false).uiState.value
    assertEquals(0.00, initialVmState.previewRewardInr, 0.01)
    assertEquals(0.00, initialVmState.currentScore, 0.01)

    // After continueOrderPreview, previewRewardInr reflects ₹10.40 est. while payable reward stays ₹0.00
    assertEquals(10.40, vm.uiState.value.previewRewardInr, 0.01)
    assertEquals(0.00, vm.uiState.value.actualPayableRewardInr, 0.01)
    assertEquals(0.00, vm.uiState.value.currentScore, 0.01)
    vm.rollOutScorePreview(100.0) {}
    advanceUntilIdle()
    assertEquals(0.00, vm.uiState.value.currentScore, 0.01)
    assertEquals(0.00, vm.uiState.value.previewBalanceInr, 0.01)

    // Mark all messages read
    vm.markAllMessagesRead()
    assertEquals(0, vm.uiState.value.unreadMessageCount)
  }

  @Test
  fun loginScreenAndRegistrationNavigation_renderExpectedElements() {
    composeTestRule.waitForIdle()

    // Login screen shown at launch with Welcome Back & Login to your account
    composeTestRule.onNodeWithTag("login_heading").assertIsDisplayed()
    composeTestRule.onNodeWithText("Welcome Back").assertIsDisplayed()
    composeTestRule.onNodeWithText("Login to your account").assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_mobile_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_password_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_puzzle_question").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_refresh_puzzle").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().assertIsDisplayed()

    // Navigate to Registration Screen
    composeTestRule.onNodeWithTag("login_create_account_link").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("register_heading").assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_name_input").assertIsDisplayed()
    if (com.example.model.REGISTRATION_OTP_REQUIRED) {
      composeTestRule.onNodeWithTag("register_send_otp_button").performScrollTo().assertIsDisplayed()
    } else {
      composeTestRule.onNodeWithTag("register_send_otp_button").assertDoesNotExist()
    }
    composeTestRule.onNodeWithTag("register_password_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_submit_button").performScrollTo().assertIsDisplayed()
  }
}
