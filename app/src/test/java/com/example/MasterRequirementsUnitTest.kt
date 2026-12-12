package com.example

import com.example.model.AppLanguage
import com.example.model.CurrencyType
import com.example.model.ORDER_LIST_COUNT
import com.example.model.ORDER_LIST_MAX_AMOUNT_INR
import com.example.model.ORDER_LIST_MIN_AMOUNT_INR
import com.example.model.PAYMENT_SECTION_GROUPS
import com.example.model.REAL_BANK_ACCOUNTS
import com.example.model.calculateCashbackReward
import com.example.model.getAssignedBankAccountForOrderIndex
import com.example.model.getPaymentSectionOrders
import com.example.model.searchIndianBanks
import com.example.ui.i18n.localizeRuntimeMessage
import com.example.viewmodel.PnpPayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MasterRequirementsUnitTest {
  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun paymentSection_showsExactlyThreeOrdersWithExistingCashbackAndRealAccounts() {
    assertEquals(3, ORDER_LIST_COUNT)
    assertEquals(1000.0, ORDER_LIST_MIN_AMOUNT_INR, 0.001)
    assertEquals(3500.0, ORDER_LIST_MAX_AMOUNT_INR, 0.001)
    assertEquals(listOf("1000-3500"), PAYMENT_SECTION_GROUPS.map { it.name })

    val orders = getPaymentSectionOrders(0)
    assertEquals(3, orders.size)
    assertEquals(listOf(1000.0, 2000.0, 3500.0), orders.map { it.amount })

    // Verify 5.2% cashback calculation and assigned real bank account mapping remain intact
    val expectedRewards = listOf(52.0, 104.0, 182.0)
    orders.forEachIndexed { idx, order ->
      assertEquals(expectedRewards[idx], order.cashback, 0.001)
      assertEquals(calculateCashbackReward(order.amount), order.cashback, 0.001)
      assertEquals(getAssignedBankAccountForOrderIndex(idx), order.assignedBankAccount)
    }
  }

  @Test
  fun indianBankSearch_supportsFullPartialAbbreviationsEmptyAndPreservesOrderBankDetails() =
    runTest {
      val queriesAndExpectedNames =
        listOf(
          "SBI" to "State Bank of India",
          "PNB" to "Punjab National Bank",
          "BOB" to "Bank of Baroda",
          "BOI" to "Bank of India",
          "CBI" to "Central Bank of India",
          "UBI" to "Union Bank of India",
          "HDFC" to "HDFC Bank",
          "ICICI" to "ICICI Bank",
          "IDFC" to "IDFC FIRST Bank",
          "Kotak" to "Kotak Mahindra Bank",
          "KMB" to "Kotak Mahindra Bank",
          "YES" to "YES Bank",
          "IndusInd" to "IndusInd Bank",
          "AU" to "AU Small Finance Bank",
          "State Bank" to "State Bank of India",
          "Punjab National" to "Punjab National Bank",
        )

      queriesAndExpectedNames.forEach { (query, expectedBankName) ->
        val matches = searchIndianBanks(query)
        assertTrue("Expected query '$query' to match '$expectedBankName'", matches.any { it.name == expectedBankName })
      }

      // Empty state query returns zero matches
      assertTrue(searchIndianBanks("ZZZZ_NO_SUCH_INDIAN_BANK_123").isEmpty())

      // Selecting or searching Indian banks on Order screen does NOT alter payeeAccount, payeeName, or ifscCode
      val vm = PnpPayViewModel(enableCountdownTicker = false)
      val preset = getPaymentSectionOrders(0).first()
      val assigned = REAL_BANK_ACCOUNTS[0]
      vm.receivePaymentSectionOrder(preset) {}
      val order = vm.uiState.value.activeOrder!!
      assertEquals(assigned.accountNumber, order.payeeAccount)
      assertEquals(assigned.holderName, order.payeeName)
      assertEquals(assigned.ifscCode, order.ifscCode)
    }

  @Test
  fun preferredLanguage_defaultsToEnglishSwitchesToHindiAndBackWithoutChangingCurrency() {
    val vm = PnpPayViewModel(enableCountdownTicker = false)
    assertEquals(AppLanguage.ENGLISH, vm.uiState.value.preferredLanguage)
    val initialCurrency = vm.uiState.value.preferredCurrency
    assertEquals(CurrencyType.INR, initialCurrency)

    vm.setPreferredLanguage(AppLanguage.HINDI)
    assertEquals(AppLanguage.HINDI, vm.uiState.value.preferredLanguage)
    assertEquals(initialCurrency, vm.uiState.value.preferredCurrency)

    vm.setPreferredLanguage(AppLanguage.ENGLISH)
    assertEquals(AppLanguage.ENGLISH, vm.uiState.value.preferredLanguage)
    assertEquals(initialCurrency, vm.uiState.value.preferredCurrency)

    assertEquals(
      "ऑर्डर संदर्भ ORD-101 कॉपी हो गया",
      localizeRuntimeMessage("Order reference ORD-101 copied", AppLanguage.HINDI),
    )
    assertEquals(
      "Order reference ORD-101 copied",
      localizeRuntimeMessage("Order reference ORD-101 copied", AppLanguage.ENGLISH),
    )
    assertEquals(
      "आपके खाते से साइन आउट हो गया है",
      localizeRuntimeMessage("Signed out of your account", AppLanguage.HINDI),
    )
  }
}
