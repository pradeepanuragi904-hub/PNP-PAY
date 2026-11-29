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
import androidx.compose.ui.test.performTextReplacement
import com.example.model.PnpUiState
import com.example.model.TxStatus
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.ui.screens.UsdtDepositScreen
import com.example.ui.theme.PnpPayTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UsdtDepositRobolectricTest {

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
  fun usdtDepositScreen_switchesNetworksValidatesInputsAndShowsOrderTabs() {
    val sampleReviewOrder =
      UsdtDepositRecord(
        id = "usdt-review-1",
        orderCode = "R20261126114238765432",
        network = UsdtNetwork.BSC_BEP20,
        recipientAddress = UsdtNetwork.BSC_BEP20.walletAddress,
        tokenContract = UsdtNetwork.BSC_BEP20.usdtContractAddress,
        requestedAmountUsdt = 100.0,
        txHash = "0x" + "a".repeat(64),
        status = TxStatus.PENDING,
        verificationMessage = "Your payment is under review. Review time: up to 2 hours.",
        createdAt = "2026-11-26 11:42",
        isAwaitingPayment = false,
      )
    var uiState by
      mutableStateOf(
        PnpUiState(
          selectedUsdtNetwork = UsdtNetwork.BSC_BEP20,
          usdtDeposits = listOf(sampleReviewOrder),
        )
      )

    composeTestRule.setContent {
      PnpPayTheme {
        UsdtDepositScreen(
          state = uiState,
          onSelectNetwork = { net -> uiState = uiState.copy(selectedUsdtNetwork = net) },
          onCreateOrder = { _, _, cb -> cb(true, "Created", null) },
          onSubmitDepositWithProof = { _, _, _, _, _, cb -> cb(true, "Submitted") },
          onSubmitDeposit = { _, _, _, cb -> cb(true, "Submitted") },
          onRecheckStatus = { _, cb -> cb(true, "Checked") },
          onOpenNotifications = {},
          onOpenUsdtHistory = {},
          onShowMessage = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()

    // Initial BNB Smart Chain (BEP20) address and QR code displayed
    scrollToTag("usdt_qr_code")
    composeTestRule.onNodeWithTag("usdt_qr_code").assertIsDisplayed()
    scrollToText("0x8ca383a3c5df3a85aa57849cb96133989ce741ad")
    composeTestRule.onNodeWithText("0x8ca383a3c5df3a85aa57849cb96133989ce741ad").assertIsDisplayed()
    composeTestRule.onNodeWithTag("usdt_copy_address_button").assertIsDisplayed()

    // Switch to TON Network and verify TON wallet address updates
    scrollToTag("network_option_ton")
    composeTestRule.onNodeWithTag("network_option_ton").performClick()
    composeTestRule.waitForIdle()
    assertEquals(UsdtNetwork.TON, uiState.selectedUsdtNetwork)
    scrollToText("UQBGx-7BXTecBqc9w-7-Th_DQTVdv8KFA2KDIeBO7vfRuEBA")
    composeTestRule
      .onNodeWithText("UQBGx-7BXTecBqc9w-7-Th_DQTVdv8KFA2KDIeBO7vfRuEBA")
      .assertIsDisplayed()

    // Switch to Ethereum (ERC20)
    scrollToTag("network_option_eth")
    composeTestRule.onNodeWithTag("network_option_eth").performClick()
    composeTestRule.waitForIdle()
    assertEquals(UsdtNetwork.ETH_ERC20, uiState.selectedUsdtNetwork)

    // Verify 1 USDT = ₹114 INR rate and screenshot upload box
    scrollToTag("usdt_hero_rate_label")
    composeTestRule.onNodeWithTag("usdt_hero_rate_label").assertIsDisplayed()
    scrollToTag("usdt_upload_screenshot_button")
    composeTestRule.onNodeWithTag("usdt_upload_screenshot_button").assertIsDisplayed()

    // Submitting amount > $1,000 shows validation error
    scrollToTag("usdt_deposit_amount_input")
    composeTestRule.onNodeWithTag("usdt_deposit_amount_input").performTextReplacement("1500")
    scrollToTag("usdt_deposit_submit_button")
    composeTestRule.onNodeWithTag("usdt_deposit_submit_button").performClick()
    composeTestRule.waitForIdle()
    scrollToTag("usdt_deposit_error")
    composeTestRule.onNodeWithTag("usdt_deposit_error").assertIsDisplayed()

    // Active Order Review card & 3 status filter tabs displayed
    scrollToTag("usdt_active_order_card")
    composeTestRule.onNodeWithTag("usdt_active_order_card").assertIsDisplayed()
    scrollToTag("usdt_pending_orders_tab")
    composeTestRule.onNodeWithTag("usdt_pending_orders_tab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("usdt_successful_orders_tab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("usdt_failed_orders_tab").assertIsDisplayed()
  }

  @Test
  fun usdtDepositScreen_showsPlaceOrderButtonLocksBoundOrderAndBlocksExpiredUpload() {
    var createdUsdtAmount = 0.0
    var uploadErrorMsg = ""
    val expiredOrder =
      UsdtDepositRecord(
        id = "usdt-exp-1",
        orderCode = "R20261128000001",
        network = UsdtNetwork.TRON_TRC20,
        recipientAddress = UsdtNetwork.TRON_TRC20.walletAddress,
        tokenContract = UsdtNetwork.TRON_TRC20.usdtContractAddress,
        requestedAmountUsdt = 500.0,
        status = TxStatus.FAILED,
        verificationMessage = "Payment time expired (15m limit). Order marked Failed.",
        createdAt = "2026-11-28 00:00",
        isAwaitingPayment = false,
        paymentExpiresAtEpochMs = System.currentTimeMillis() - 60_000L,
        createdAtEpochMs = System.currentTimeMillis() - 960_000L,
      )
    var uiState by
      mutableStateOf(
        PnpUiState(
          selectedUsdtNetwork = UsdtNetwork.BSC_BEP20,
          usdtDeposits = emptyList(),
        )
      )

    composeTestRule.setContent {
      PnpPayTheme {
        UsdtDepositScreen(
          state = uiState,
          onSelectNetwork = { net -> uiState = uiState.copy(selectedUsdtNetwork = net) },
          onCreateOrder = { net, amt, cb ->
            createdUsdtAmount = amt
            val rec =
              UsdtDepositRecord(
                id = "usdt-live-500",
                orderCode = "R20261128000500",
                network = net,
                recipientAddress = net.walletAddress,
                tokenContract = net.usdtContractAddress,
                requestedAmountUsdt = amt,
                status = TxStatus.PENDING,
                verificationMessage = "Complete USDT transfer within 15 minutes.",
                createdAt = "2026-11-28 00:10",
                isAwaitingPayment = true,
                paymentExpiresAtEpochMs = System.currentTimeMillis() + 900_000L,
                createdAtEpochMs = System.currentTimeMillis(),
              )
            uiState =
              uiState.copy(
                selectedUsdtDepositId = rec.id,
                usdtDeposits = listOf(rec) + uiState.usdtDeposits,
              )
            cb(true, "Order created", rec)
          },
          onSubmitDepositWithProof = { _, _, _, _, _, cb -> cb(true, "Submitted") },
          onSubmitDeposit = { _, _, _, cb -> cb(true, "Submitted") },
          onRecheckStatus = { _, cb -> cb(true, "Checked") },
          onOpenNotifications = {},
          onOpenUsdtHistory = {},
          onShowMessage = { uploadErrorMsg = it },
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Lock 15m Order").assertDoesNotExist()
    scrollToTag("usdt_deposit_amount_input")
    composeTestRule.onNodeWithTag("usdt_deposit_amount_input").performTextReplacement("500")
    scrollToTag("usdt_create_order_button")
    composeTestRule.onNodeWithTag("usdt_create_order_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    assertEquals(500.0, createdUsdtAmount, 0.001)
    scrollToTag("usdt_payment_timer_banner")
    composeTestRule.onNodeWithTag("usdt_payment_timer_banner").assertIsDisplayed()

    // Now open an expired/failed order directly via selectedUsdtDepositId -> upload disabled
    uiState =
      uiState.copy(
        selectedUsdtDepositId = expiredOrder.id,
        selectedUsdtNetwork = expiredOrder.network,
        usdtDeposits = listOf(expiredOrder),
      )
    composeTestRule.waitForIdle()
    scrollToTag("usdt_upload_screenshot_button")
    composeTestRule.onNodeWithTag("usdt_upload_screenshot_button").assertIsNotEnabled()

    // Attempt to submit expired order stays blocked
    scrollToTag("usdt_deposit_submit_button")
    composeTestRule.onNodeWithTag("usdt_deposit_submit_button").performClick()
    composeTestRule.waitForIdle()
    assertFalse(uiState.usdtDeposits.first().creditedToBalance)
    assertTrue(uiState.usdtDeposits.first().status == TxStatus.FAILED)
  }
}
