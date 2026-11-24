package com.example

import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.TEAM_B_COMMISSION_RATE_PERCENT
import com.example.model.TxStatus
import com.example.model.calculateCashbackReward
import com.example.model.calculateTeamBCommission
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
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {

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
  fun cashbackFormula_usesFivePointTwoPercentAcrossAllExamples() {
    assertEquals(5.2, CASHBACK_RATE_PERCENT, 0.001)
    assertEquals(52.00, calculateCashbackReward(1000.0), 0.001)
    assertEquals(104.00, calculateCashbackReward(2000.0), 0.001)
    assertEquals(260.00, calculateCashbackReward(5000.0), 0.001)
    assertEquals(520.00, calculateCashbackReward(10000.0), 0.001)
  }

  @Test
  fun teamBCommissionFormula_usesTwoPercentAcrossAllExamples() {
    assertEquals(2.0, TEAM_B_COMMISSION_RATE_PERCENT, 0.001)
    assertEquals(20.00, calculateTeamBCommission(1000.0), 0.001)
    assertEquals(40.00, calculateTeamBCommission(2000.0), 0.001)
    assertEquals(100.00, calculateTeamBCommission(5000.0), 0.001)
    assertEquals(200.00, calculateTeamBCommission(10000.0), 0.001)
  }

  @Test
  fun viewModel_cashbackAndTeamBCommissions_matchConfiguredRates() = runTest {
    val vm = PnpPayViewModel()
    val state = vm.uiState.value

    // Banners & Offers use 5.2% cashback
    assertTrue(state.banners.first().title.contains("5.2%"))
    state.cashbackOffers.forEach { offer ->
      assertEquals(5.2, offer.cashbackPercent, 0.001)
      assertEquals(calculateCashbackReward(offer.orderAmountInr), offer.rewardInr, 0.001)
    }

    // Team B uses 2% commission while Team C remains 1.5%
    assertEquals(2.0, state.teamStats.levelBRatePercent, 0.001)
    assertEquals(236.00, state.teamStats.levelBCommission, 0.001)
    assertEquals(1.5, state.teamStats.levelCRatePercent, 0.001)
    assertEquals(220.00, state.teamStats.levelCCommission, 0.001)
    assertEquals(456.00, state.teamStats.myTotalCommissions, 0.001)
    val levelBMembers = state.teamMembers.filter { it.level == "Level B" }
    assertEquals(4, levelBMembers.size)
    levelBMembers.forEach { member ->
      assertEquals(calculateTeamBCommission(member.totalDepositInr), member.commissionEarnedInr, 0.001)
    }
    assertEquals(state.teamStats.levelBCommission, levelBMembers.sumOf { it.commissionEarnedInr }, 0.001)

    // Initial orders & non-failed transactions match 5.2%
    state.orders.forEach { order ->
      assertEquals(calculateCashbackReward(order.inrAmount), order.rewardAmount, 0.001)
    }
    state.transactions.filter { it.status != TxStatus.FAILED }.forEach { tx ->
      assertEquals(calculateCashbackReward(tx.amount), tx.rewardAmount, 0.001)
    }

    // Creating a ₹1,000 order computes ₹52.00 preview reward while keeping ₹200 preview balance and ₹0 payable
    vm.createNewPreviewOrder(1000.0) {}
    advanceUntilIdle()
    val createdOrder = vm.uiState.value.activeOrder!!
    assertEquals(52.00, createdOrder.rewardAmount, 0.001)
    assertEquals(200.00, vm.uiState.value.previewBalanceInr, 0.001)
    assertEquals(0.00, vm.uiState.value.actualPayableRewardInr, 0.001)

    // Selecting quantity 2 on ₹5,000 slot (total ₹10,000) computes ₹520.00 preview reward
    vm.updateCashbackQuantity("cb-4", 1)
    vm.receiveCashbackOffer("cb-4") {}
    advanceUntilIdle()
    val cbOrder = vm.uiState.value.activeOrder!!
    assertEquals(10000.00, cbOrder.inrAmount, 0.001)
    assertEquals(520.00, cbOrder.rewardAmount, 0.001)
  }
}
