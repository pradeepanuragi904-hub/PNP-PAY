package com.example

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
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
import com.example.data.ProofImageStorage
import com.example.model.DemoOrder
import com.example.model.OrderStatus
import com.example.model.PAYMENT_SECTION_GROUPS
import com.example.model.PaymentSectionOrder
import com.example.model.PnpUiState
import com.example.model.UpiAccount
import com.example.model.UpiProvider
import com.example.model.UsdtNetwork
import com.example.model.UserProfile
import com.example.model.UserUsdtWallet
import com.example.model.getPaymentSectionOrders
import com.example.model.isValidUsdtWithdrawalAddress
import com.example.ui.components.CashbackPopupDialog
import com.example.ui.components.SecurityPopupDialog
import com.example.ui.components.SpecialOfferPopupDialog
import com.example.ui.components.StartupPopupStage
import com.example.ui.components.advanceStartupPopup
import com.example.ui.screens.MyAccountScreen
import com.example.ui.screens.OrderScreen
import com.example.ui.screens.PaymentSectionScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.PnpPayTheme
import com.example.viewmodel.PnpPayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
    composeTestRule.onNodeWithText("1000 - 3500 Orders").assertIsDisplayed()

    // Select the 1000-3500 range tab
    composeTestRule.onNodeWithTag("payment_section_tab_0").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("1000 - 3500 Orders").assertIsDisplayed()

    // Tap Receive on the first order card in 1000-3500 (₹1,000.00)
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
  fun orderScreen_disablesActionsWhenExpiredAndHidesNewOrderCreation() {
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
        payoutWallet = "PhonePe",
        payoutAccount = "",
        payoutUpi = "",
        status = OrderStatus.AWAITING_PAYMENT,
        createdAt = "2026-11-28 00:00",
      )

    composeTestRule.setContent {
      PnpPayTheme {
        OrderScreen(
          state = PnpUiState(orders = listOf(expiredOrder), activeOrderIndex = 0),
          onSelectOrder = {},
          onAttachReceipt = { _, _, _ -> },
          onCancelOrder = {},
          onContinueOrder = {},
          onShowMessage = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("order_create_new_button").assertDoesNotExist()
    composeTestRule.onNodeWithText("New Order").assertDoesNotExist()
    composeTestRule.onNodeWithText("Create Order").assertDoesNotExist()

    scrollToText("Expired")
    composeTestRule.onNodeWithText("Expired").assertIsDisplayed()
    scrollToTag("order_cancel_button")
    composeTestRule.onNodeWithTag("order_cancel_button").assertIsNotEnabled()
    scrollToTag("order_upload_voucher_button")
    composeTestRule.onNodeWithTag("order_upload_voucher_button").assertIsNotEnabled()
  }

  @Test
  fun orderScreen_payoutAccountAndUpiTrackEnabledWithdrawalWalletOrNotConfigured() {
    val sampleOrder =
      DemoOrder(
        orderCode = "ORD-PAYOUT-001",
        inrAmount = 1000.0,
        rewardAmount = 52.0,
        expirySecondsRemaining = 900,
        instructions = "Notice",
        payeeAccount = "4797000100100506",
        payeeName = "Pragesh Anuragi",
        ifscCode = "PUNB0479700",
        paymentType = "IMPS",
        payoutWallet = "",
        payoutAccount = "ignored@pnp",
        payoutUpi = "fake@pnpupi",
        status = OrderStatus.AWAITING_PAYMENT,
        createdAt = "2026-12-01 10:00",
      )
    val enabledPhonePe =
      UpiAccount(
        id = "upi-1",
        provider = UpiProvider.PHONEPE,
        upiId = "realuser@ybl",
        isVerified = true,
        isEnabled = true,
      )
    val disabledGpay =
      UpiAccount(
        id = "upi-2",
        provider = UpiProvider.GOOGLE_PAY_BUSINESS,
        upiId = "disabled@okhdfcbank",
        isVerified = true,
        isEnabled = false,
      )
    var uiState by mutableStateOf(
      PnpUiState(
        orders = listOf(sampleOrder),
        upiAccounts = listOf(disabledGpay, enabledPhonePe),
      )
    )

    composeTestRule.setContent {
      PnpPayTheme {
        OrderScreen(
          state = uiState,
          onSelectOrder = {},
          onAttachReceipt = { _, _, _ -> },
          onCancelOrder = {},
          onContinueOrder = {},
          onShowMessage = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("fake@pnpupi").assertDoesNotExist()
    composeTestRule.onNodeWithText("disabled@okhdfcbank").assertDoesNotExist()
    scrollToText("Payout UPI:")
    composeTestRule.onNodeWithText("realuser@ybl").assertIsDisplayed()

    // Disable all wallets -> automatically switches Payout UPI to "Not Configured" and shows Order ID copy row
    uiState = uiState.copy(upiAccounts = listOf(disabledGpay, enabledPhonePe.copy(isEnabled = false)))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("realuser@ybl").assertDoesNotExist()
    composeTestRule.onNodeWithText("Payout Account:").assertDoesNotExist()
    composeTestRule.onNodeWithTag("copy_payout_account").assertDoesNotExist()
    scrollToText("Order ID:")
    composeTestRule.onNodeWithText("Order ID:").assertIsDisplayed()
    composeTestRule.onNodeWithTag("copy_order_id").assertIsDisplayed()
    scrollToText("Payout UPI:")
    composeTestRule.onNodeWithTag("order_edit_payout_upi_button").assertDoesNotExist()
  }

  @Test
  fun orderScreen_allowsEditingOnlyPayoutWalletBeforeScreenshotAndLocksBothAfterUpload() {
    var updatedWalletArg = ""
    var order by mutableStateOf(
      DemoOrder(
        orderCode = "ORD-LOCK-001",
        inrAmount = 2000.0,
        rewardAmount = 104.0,
        expirySecondsRemaining = 900,
        instructions = "Notice",
        payeeAccount = "95400100000649",
        payeeName = "Mr Pradeep",
        ifscCode = "BARB0BUPG8X",
        paymentType = "IMPS",
        payoutWallet = "PhonePe",
        payoutAccount = "PhonePe",
        payoutUpi = "user@ybl",
        status = OrderStatus.AWAITING_PAYMENT,
        createdAt = "2026-12-01 10:00",
        screenshotUploaded = false,
      )
    )

    composeTestRule.setContent {
      PnpPayTheme {
        OrderScreen(
          state = PnpUiState(
            orders = listOf(order),
            upiAccounts = listOf(
              UpiAccount(
                id = "u1",
                provider = UpiProvider.PHONEPE,
                upiId = "user@ybl",
                isVerified = true,
                isEnabled = true,
              )
            ),
          ),
          onSelectOrder = {},
          onAttachReceipt = { _, _, _ -> },
          onCancelOrder = {},
          onContinueOrder = {},
          onShowMessage = {},
          onBack = {},
          onUpdatePayoutWallet = { _, walletName, onDone ->
            updatedWalletArg = walletName
            order = order.copy(payoutWallet = walletName)
            onDone(true, "Updated")
          },
        )
      }
    }

    composeTestRule.waitForIdle()
    scrollToTag("order_edit_payout_wallet_button")
    composeTestRule.onNodeWithTag("order_edit_payout_wallet_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("order_edit_payout_wallet_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("order_payout_wallet_input").performTextReplacement("Paytm Business")
    composeTestRule.onNodeWithTag("order_save_payout_wallet_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals("Paytm Business", updatedWalletArg)
    scrollToText("Paytm Business")
    composeTestRule.onNodeWithText("Paytm Business").assertIsDisplayed()
    scrollToTag("order_upload_voucher_button")
    composeTestRule.onNodeWithTag("order_upload_voucher_button").assertIsEnabled()

    // Simulate successful screenshot upload -> locks both upload button and Payout Wallet editing
    order =
      order.copy(
        voucherUri = "/data/user/0/com.example/files/proof_images/order_ORD-LOCK-001.jpg",
        hasSampleVoucher = true,
        screenshotUploaded = true,
        status = OrderStatus.PENDING_REVIEW,
      )
    composeTestRule.waitForIdle()

    scrollToTag("order_payout_wallet_locked_badge")
    composeTestRule.onNodeWithTag("order_payout_wallet_locked_badge").assertIsDisplayed()
    composeTestRule.onNodeWithTag("order_edit_payout_wallet_button").assertDoesNotExist()
    scrollToTag("order_upload_voucher_button")
    composeTestRule.onNodeWithTag("order_upload_voucher_button").assertIsNotEnabled()
    composeTestRule.onNodeWithText("Screenshot Uploaded (Locked)").assertIsDisplayed()
  }

  @Test
  fun orderScreen_moneySafeAlertShowsExactContentAndDismisses() {
    val sampleOrder =
      DemoOrder(
        orderCode = "ORD-SAFE-001",
        inrAmount = 1000.0,
        rewardAmount = 52.0,
        expirySecondsRemaining = 900,
        instructions = "Notice",
        payeeAccount = "4797000100100506",
        payeeName = "Pragesh Anuragi",
        ifscCode = "PUNB0479700",
        paymentType = "IMPS",
        payoutWallet = "PhonePe",
        payoutAccount = "PhonePe",
        payoutUpi = "user@ybl",
        status = OrderStatus.AWAITING_PAYMENT,
        createdAt = "2026-12-01 10:00",
      )

    composeTestRule.setContent {
      PnpPayTheme {
        OrderScreen(
          state = PnpUiState(orders = listOf(sampleOrder)),
          onSelectOrder = {},
          onAttachReceipt = { _, _, _ -> },
          onCancelOrder = {},
          onContinueOrder = {},
          onShowMessage = {},
          onBack = {},
          initialShowMoneySafeDialog = false,
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("order_money_safe_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("popup_money_safe").assertIsDisplayed()
    composeTestRule.onNodeWithText("Your Money Is Safe").assertIsDisplayed()
    composeTestRule
      .onNodeWithText(
        "Your funds and transaction records are protected. Please verify your payment details and keep your transaction receipt safe."
      )
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_money_safe_ok_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("popup_money_safe").assertDoesNotExist()
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun viewModel_uploadOrderScreenshot_allowsRetryOnFailureAndLocksAfterSuccess() = runTest {
    val dispatcher = StandardTestDispatcher(testScheduler)
    Dispatchers.setMain(dispatcher)
    try {
      var shouldFail = true
      val vm =
        PnpPayViewModel(
          enableCountdownTicker = false,
          orderScreenshotSaver = { prefix, _, nowMs ->
            if (shouldFail) {
              ProofImageStorage.SaveProofResult.Error("Temporary image read error")
            } else {
              ProofImageStorage.SaveProofResult.Success("/tmp/${prefix}_$nowMs.jpg")
            }
          },
        )
      vm.receivePaymentSectionOrder(getPaymentSectionOrders(0).first()) {}
      advanceUntilIdle()
      val code = vm.uiState.value.activeOrder!!.orderCode

      // Pre-upload: changing payoutWallet succeeds
      var editOk1 = false
      vm.updateOrderPayoutWalletName(code, "Google Pay Business") { ok, _ -> editOk1 = ok }
      advanceUntilIdle()
      assertTrue(editOk1)
      assertEquals("Google Pay Business", vm.uiState.value.activeOrder!!.payoutWallet)

      // 1st upload attempt fails -> MUST NOT lock screenshot or payoutWallet
      var firstUploadOk = true
      var firstMsg = ""
      vm.uploadOrderScreenshot(code, Uri.parse("content://media/fail")) { ok, msg ->
        firstUploadOk = ok
        firstMsg = msg
      }
      advanceUntilIdle()
      assertFalse(firstUploadOk)
      assertTrue(firstMsg.contains("Temporary image read error"))
      assertFalse(vm.uiState.value.activeOrder!!.isScreenshotLocked())
      assertTrue(vm.uiState.value.activeOrder!!.canEditPayoutWallet())

      // Retry upload succeeds -> locks screenshot & blocks second upload & blocks payoutWallet edits
      shouldFail = false
      var secondUploadOk = false
      vm.uploadOrderScreenshot(code, Uri.parse("content://media/ok")) { ok, _ -> secondUploadOk = ok }
      advanceUntilIdle()
      assertTrue(secondUploadOk)
      assertTrue(vm.uiState.value.activeOrder!!.screenshotUploaded)
      assertTrue(vm.uiState.value.activeOrder!!.isScreenshotLocked())
      assertFalse(vm.uiState.value.activeOrder!!.canEditPayoutWallet())

      // 2nd upload attempt rejected
      var thirdUploadOk = true
      vm.uploadOrderScreenshot(code, Uri.parse("content://media/second")) { ok, _ -> thirdUploadOk = ok }
      advanceUntilIdle()
      assertFalse(thirdUploadOk)

      // Post-upload payoutWallet edit rejected
      var postUploadWalletOk = true
      vm.updateOrderPayoutWalletName(code, "Paytm Business") { ok, _ -> postUploadWalletOk = ok }
      advanceUntilIdle()
      assertFalse(postUploadWalletOk)
      assertEquals("Google Pay Business", vm.uiState.value.activeOrder!!.payoutWallet)
    } finally {
      Dispatchers.resetMain()
    }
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
    var specialOfferDismissedCount = 0
    var securityDismissedCount = 0
    var cashbackClaimedCount = 0
    var stage by mutableStateOf(StartupPopupStage.SPECIAL_OFFER)

    composeTestRule.setContent {
      PnpPayTheme {
        when (stage) {
          StartupPopupStage.SPECIAL_OFFER -> {
            SpecialOfferPopupDialog(
              state = PnpUiState(),
              onDismiss = {
                specialOfferDismissedCount += 1
                stage = advanceStartupPopup(stage)
              },
            )
          }
          StartupPopupStage.SECURITY -> {
            SecurityPopupDialog(
              onDismiss = {
                securityDismissedCount += 1
                stage = advanceStartupPopup(stage)
              },
            )
          }
          StartupPopupStage.CASHBACK -> {
            CashbackPopupDialog(
              state = PnpUiState(),
              onDismiss = { stage = advanceStartupPopup(stage) },
              onClaimCashback = {
                cashbackClaimedCount += 1
                stage = StartupPopupStage.DISMISSED
              },
            )
          }
          StartupPopupStage.DISMISSED -> Unit
        }
      }
    }

    // Popup 1 – Special Offer
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("popup_special_offer").assertIsDisplayed()
    composeTestRule.onNodeWithText("Highest Commission App").assertIsDisplayed()
    composeTestRule.onNodeWithText("₹114").assertIsDisplayed()
    composeTestRule.onNodeWithText("5.2%").assertIsDisplayed()
    composeTestRule.onNodeWithText("USDT Deposit and Withdraw").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_special_offer_close_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_special_offer_ok_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, specialOfferDismissedCount)

    // Popup 2 – Security
    composeTestRule.onNodeWithTag("popup_security").assertIsDisplayed()
    composeTestRule.onNodeWithText("No Bank Account Freeze").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_security_close_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_security_ok_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, securityDismissedCount)

    // Popup 3 – Cashback
    composeTestRule.onNodeWithTag("popup_cashback").assertIsDisplayed()
    composeTestRule.onNodeWithText("5.2% Cashback on Every Deposit").assertIsDisplayed()
    composeTestRule.onNodeWithText("Fast Withdraw").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_cashback_logo_paytm").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_cashback_logo_phonepe").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_cashback_logo_gpay").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_cashback_logo_navi").assertIsDisplayed()
    composeTestRule.onNodeWithText("Cashback Terms & Conditions").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_cashback_close_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("popup_cashback_claim_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, cashbackClaimedCount)
    assertEquals(StartupPopupStage.DISMISSED, stage)
  }

  @Test
  fun walletScreen_usdtWalletAddValidateEditAndDelete() {
    var uiState by mutableStateOf(PnpUiState(activeUserId = "PNP-USER-1"))

    composeTestRule.setContent {
      PnpPayTheme {
        WalletScreen(
          state = uiState,
          onRefreshWallet = { it(true, "Refreshed") },
          onSaveUpi = { _, _, cb -> cb(true, "Saved") },
          onDeleteUpi = { _, cb -> cb(true, "Deleted") },
          onSubmitDeposit = { _, _ -> },
          onSubmitPayout = { _, _, _ -> },
          onOpenNotifications = {},
          onOpenFullHistory = {},
          onOpenUsdtDeposit = {},
          onSaveUsdtWallet = { network, address, label, editingId, onDone ->
            if (!isValidUsdtWithdrawalAddress(address, network)) {
              onDone(false, "Invalid address")
            } else {
              val id = editingId ?: "uw_test_1"
              val wallet =
                UserUsdtWallet(
                  id = id,
                  userId = "PNP-USER-1",
                  network = network,
                  walletAddress = address.trim(),
                  label = label.trim(),
                )
              val next =
                if (editingId != null) {
                  uiState.usdtWallets.map { if (it.id == editingId) wallet else it }
                } else {
                  listOf(wallet) + uiState.usdtWallets
                }
              uiState = uiState.copy(usdtWallets = next)
              onDone(true, "Saved USDT wallet")
            }
          },
          onDeleteUsdtWallet = { walletId, onDone ->
            uiState = uiState.copy(usdtWallets = uiState.usdtWallets.filterNot { it.id == walletId })
            onDone(true, "Deleted USDT wallet")
          },
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    scrollToTag("wallet_add_usdt_button")
    composeTestRule.onNodeWithTag("wallet_add_usdt_button").performClick()
    composeTestRule.waitForIdle()

    // Invalid address shows error and keeps modal open
    composeTestRule.onNodeWithTag("wallet_usdt_address_input").performTextReplacement("bad-address")
    composeTestRule.onNodeWithTag("wallet_save_usdt_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_modal_error").assertIsDisplayed()
    assertTrue(uiState.usdtWallets.isEmpty())

    // Switch to TRC20, enter valid address + label -> saves wallet
    composeTestRule.onNodeWithTag("wallet_usdt_network_TRC20").performClick()
    composeTestRule.onNodeWithTag("wallet_usdt_label_input").performTextReplacement("Binance TRC20")
    composeTestRule
      .onNodeWithTag("wallet_usdt_address_input")
      .performTextReplacement("TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25")
    composeTestRule.onNodeWithTag("wallet_save_usdt_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals(1, uiState.usdtWallets.size)
    scrollToTag("wallet_usdt_item_uw_test_1")
    composeTestRule.onNodeWithText("Binance TRC20").assertIsDisplayed()

    // Edit label
    composeTestRule.onNodeWithTag("wallet_edit_usdt_uw_test_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_usdt_label_input").performTextReplacement("Updated TRC20")
    composeTestRule.onNodeWithTag("wallet_save_usdt_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Updated TRC20").assertIsDisplayed()

    // Delete wallet
    composeTestRule.onNodeWithTag("wallet_delete_usdt_uw_test_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dialog_confirm_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(uiState.usdtWallets.isEmpty())
  }
}
