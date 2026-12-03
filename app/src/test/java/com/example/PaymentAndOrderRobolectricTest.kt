package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.model.DemoOrder
import com.example.model.OrderStatus
import com.example.model.PAYMENT_SECTION_GROUPS
import com.example.model.PaymentSectionOrder
import com.example.model.PnpUiState
import com.example.ui.screens.OrderScreen
import com.example.ui.screens.PaymentSectionScreen
import com.example.ui.theme.PnpPayTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PaymentAndOrderRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun scrollToTag(tag: String) {
    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
    composeTestRule.onNodeWithTag(tag).performScrollTo()
  }

  private fun scrollToText(text: String) {
    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
    composeTestRule.onNodeWithText(text).performScrollTo()
  }

  @Test
  fun paymentSectionScreen_displaysTabsSwitchesRangesAndReceivesOrder() {
    var receivedOrder: PaymentSectionOrder? = null
    val state = PnpUiState()

    composeTestRule.setContent {
      PnpPayTheme {
        PaymentSectionScreen(
          state = state,
          onReceiveOrder = { receivedOrder = it },
          onOpenHistory = {},
          onShowMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Payment Section").assertIsDisplayed()
    composeTestRule
      .onNodeWithText("Please use Freecharge or PhonePe or Mobikwik or Paytm or MoneyView wallet!")
      .assertIsDisplayed()
    composeTestRule.onNodeWithText("1000 - 50000 Orders").assertIsDisplayed()

    // Select the 1000-50000 range tab
    composeTestRule.onNodeWithTag("payment_section_tab_0").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("1000 - 50000 Orders").assertIsDisplayed()

    // Tap Receive on the first order card in 1000-50000 (₹1,000.00)
    scrollToTag("payment_receive_0-0")
    composeTestRule.onNodeWithTag("payment_receive_0-0").performClick()
    composeTestRule.waitForIdle()

    assertNotNull(receivedOrder)
    assertEquals("0-0", receivedOrder?.id)
    assertEquals(1000.0, receivedOrder?.amount ?: 0.0, 0.001)
    assertEquals("4797000100100506", receivedOrder?.assignedBankAccount?.accountNumber)
  }

  @Test
  fun orderScreen_displaysAmountTimerPayeeFieldsUploadAndGoPay() {
    val sampleOrder =
      DemoOrder(
        orderCode = "ORD202611260001",
        inrAmount = 200.0,
        rewardAmount = 10.40,
        expirySecondsRemaining = 900,
        instructions =
          "Notice: If you have already paid, please wait patiently for the transaction review, please do not cancel the order.",
        payeeAccount = "4797000100100506",
        payeeName = "Pragesh Anuragi",
        ifscCode = "PUNB0479700",
        paymentType = "IMPS",
        payoutWallet = "Mobikwik",
        payoutAccount = "ACCT-0087",
        payoutUpi = "arjun@pnpupi",
        status = OrderStatus.AWAITING_PAYMENT,
        createdAt = "2026-11-26 07:25",
      )
    var uiState by mutableStateOf(PnpUiState(orders = listOf(sampleOrder), activeOrderIndex = 0))

    composeTestRule.setContent {
      PnpPayTheme {
        OrderScreen(
          state = uiState,
          onSelectOrder = {},
          onCreateOrder = {},
          onAttachReceipt = { _, _, _ -> },
          onCancelOrder = {},
          onContinueOrder = {},
          onUpdateOrderPaymentDetails = { _, _, _, wallet, _, _ ->
            uiState =
              uiState.copy(
                orders = listOf(uiState.orders.first().copy(payoutWallet = wallet))
              )
          },
          onShowMessage = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Order").assertIsDisplayed()
    scrollToText("INR 200.00")
    composeTestRule.onNodeWithText("INR 200.00").assertIsDisplayed()
    composeTestRule.onNodeWithText("Expire: 15:00").assertIsDisplayed()

    scrollToText("PayeeAccount:")
    composeTestRule.onNodeWithText("PayeeAccount:").assertIsDisplayed()
    composeTestRule.onNodeWithText("4797000100100506").assertIsDisplayed()
    composeTestRule.onNodeWithText("Pragesh Anuragi").assertIsDisplayed()
    composeTestRule.onNodeWithText("PUNB0479700").assertIsDisplayed()
    scrollToText("Payout Wallet:")
    composeTestRule.onNodeWithText("Payout Wallet:").assertIsDisplayed()
    composeTestRule.onNodeWithText("Mobikwik").assertIsDisplayed()

    scrollToTag("order_upload_voucher_button")
    composeTestRule.onNodeWithTag("order_upload_voucher_button").assertIsDisplayed()
    scrollToTag("order_go_pay_button")
    composeTestRule.onNodeWithTag("order_go_pay_button").assertIsDisplayed()
  }

  @Test
  fun orderScreen_disablesActionsWhenExpiredAndSelectsPresetInrOnlyInNewOrderDialog() {
    var createdPresetAmount = 0.0
    val expiredOrder =
      DemoOrder(
        orderCode = "ORD-EXP-001",
        inrAmount = 200.0,
        rewardAmount = 10.40,
        expirySecondsRemaining = 0,
        instructions = "Payment time expired.",
        payeeAccount = "4797000100100506",
        payeeName = "Pragesh Anuragi",
        ifscCode = "PUNB0479700",
        paymentType = "IMPS",
        payoutWallet = "Mobikwik",
        payoutAccount = "ACCT-0087",
        payoutUpi = "arjun@pnpupi",
        status = OrderStatus.AWAITING_PAYMENT,
        createdAt = "2026-11-28 00:00",
      )

    composeTestRule.setContent {
      PnpPayTheme {
        OrderScreen(
          state = PnpUiState(orders = listOf(expiredOrder), activeOrderIndex = 0),
          onSelectOrder = {},
          onCreateOrder = { createdPresetAmount = it },
          onAttachReceipt = { _, _, _ -> },
          onCancelOrder = {},
          onContinueOrder = {},
          onShowMessage = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    scrollToText("Expired")
    composeTestRule.onNodeWithText("Expired").assertIsDisplayed()
    scrollToTag("order_cancel_button")
    composeTestRule.onNodeWithTag("order_cancel_button").assertIsNotEnabled()
    scrollToTag("order_upload_voucher_button")
    composeTestRule.onNodeWithTag("order_upload_voucher_button").assertIsNotEnabled()

    // Open New Order dialog -> uses preset PAYMENT_SECTION_GROUPS options instead of free-text input
    val firstGroup = PAYMENT_SECTION_GROUPS.first()
    val pickedAmount = firstGroup.amounts[1]
    composeTestRule.onNodeWithTag("order_create_new_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Create New Order").assertIsDisplayed()
    composeTestRule.onNodeWithText("₹${firstGroup.name}").assertIsDisplayed()
    composeTestRule.onNodeWithText("₹${pickedAmount.toInt()}").performClick()
    composeTestRule.onNodeWithText("Create").performClick()
    composeTestRule.waitForIdle()
    assertEquals(pickedAmount, createdPresetAmount, 0.001)
  }
}
