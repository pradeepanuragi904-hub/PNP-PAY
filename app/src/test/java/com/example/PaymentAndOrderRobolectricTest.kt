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
import com.example.model.UpiProvider
import com.example.ui.components.AccountSecurityPopupDialog
import com.example.ui.components.HighestCommissionPopupDialog
import com.example.ui.screens.MyAccountScreen
import com.example.ui.screens.OrderScreen
import com.example.ui.screens.PaymentSectionScreen
import com.example.ui.screens.WalletScreen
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
      .onNodeWithText("Please use PhonePe, Navi, Google Pay, MobiKwik, Paytm, Freecharge or Money View wallet!")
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
        payoutWallet = "SBI Verified",
        payoutAccount = "••••5506 (SBIN0001234)",
        payoutUpi = "priya@okicici",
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
          onShowMessage = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Order").assertIsDisplayed()
    composeTestRule.onNodeWithTag("order_edit_details_button").assertDoesNotExist()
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
    composeTestRule.onNodeWithText("SBI Verified").assertIsDisplayed()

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
        payoutWallet = "SBI Verified",
        payoutAccount = "••••5506 (SBIN0001234)",
        payoutUpi = "priya@okicici",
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

  @Test
  fun myAccountAndWalletScreens_removeResetAndPayInWhilePreservingOtherOptions() {
    composeTestRule.setContent {
      PnpPayTheme {
        MyAccountScreen(
          state = PnpUiState(),
          onNavigate = {},
          onCurrencyPreferenceChange = {},
          onShowMessage = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("account_reset_demo_button").assertDoesNotExist()
    composeTestRule.onNodeWithText("Reset Account Data").assertDoesNotExist()
    scrollToTag("account_menu_wallet")
    composeTestRule.onNodeWithTag("account_menu_wallet").assertIsDisplayed()
    scrollToTag("account_menu_order")
    composeTestRule.onNodeWithTag("account_menu_order").assertIsDisplayed()
    scrollToTag("account_menu_payment")
    composeTestRule.onNodeWithTag("account_menu_payment").assertIsDisplayed()
    scrollToTag("account_sign_out_button")
    composeTestRule.onNodeWithTag("account_sign_out_button").assertIsDisplayed()
  }

  @Test
  fun walletScreen_removesPayInCardWhilePreservingPayoutUsdtAndUpiList() {
    composeTestRule.setContent {
      PnpPayTheme {
        WalletScreen(
          state = PnpUiState(),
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
    composeTestRule.onNodeWithTag("wallet_payin_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("wallet_payin_button").assertDoesNotExist()
    composeTestRule.onNodeWithText("Pay In / Add Money").assertDoesNotExist()
    composeTestRule.onNodeWithText("Add Money").assertDoesNotExist()

    UpiProvider.entries.forEach { provider ->
      scrollToTag("wallet_provider_row_${provider.id}")
      composeTestRule.onNodeWithTag("wallet_provider_row_${provider.id}").assertIsDisplayed()
    }
    scrollToTag("wallet_payout_button")
    composeTestRule.onNodeWithTag("wallet_payout_button").assertIsDisplayed()
    scrollToTag("wallet_usdt_shortcut")
    composeTestRule.onNodeWithTag("wallet_usdt_shortcut").assertIsDisplayed()
  }

  @Test
  fun startupPopups_displayRequiredDetailsAndDismissWithOkOrClose() {
    var securityDismissedCount = 0
    var commissionDismissedCount = 0
    var showSecurity by mutableStateOf(true)

    composeTestRule.setContent {
      PnpPayTheme {
        if (showSecurity) {
          AccountSecurityPopupDialog(
            onDismiss = {
              securityDismissedCount += 1
              showSecurity = false
            },
          )
        } else {
          HighestCommissionPopupDialog(
            state = PnpUiState(),
            onDismiss = { commissionDismissedCount += 1 },
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("popup_account_security").assertIsDisplayed()
    composeTestRule.onNodeWithText("NO BANK ACCOUNT").assertIsDisplayed()
    composeTestRule.onNodeWithText("FREEZE!").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_security_close_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_security_ok_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, securityDismissedCount)

    composeTestRule.onNodeWithTag("popup_highest_commission").assertIsDisplayed()
    composeTestRule.onNodeWithText("HIGHEST").assertIsDisplayed()
    composeTestRule.onNodeWithText("COMMISSION APP").assertIsDisplayed()
    composeTestRule.onNodeWithText("₹114").assertIsDisplayed()
    composeTestRule.onNodeWithText("5.2%").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_commission_close_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, commissionDismissedCount)
  }
}
