package com.example

import com.example.data.AccountSnapshot
import com.example.data.AccountSnapshotSerializer
import com.example.data.AuthCrypto
import com.example.data.CoinRedeemResult
import com.example.data.CoinReversalResult
import com.example.data.DefaultAuthAccountService
import com.example.data.DefaultRewardClaimService
import com.example.data.DefaultUsdtVerificationService
import com.example.data.DefaultWalletService
import com.example.data.DepositPointsResult
import com.example.data.InMemoryAuthDatabaseBackend
import com.example.data.LoginResult
import com.example.data.OtpChallengeManager
import com.example.data.OtpPurpose
import com.example.data.OtpSendResult
import com.example.data.OtpVerifyResult
import com.example.data.PointsRedeemResult
import com.example.data.PurchaseCoinsResult
import com.example.data.ReferralAttributionHelper
import com.example.data.RegisterResult
import com.example.data.ResetPasswordResult
import com.example.data.RewardClaimResult
import com.example.data.SmsOtpGateway
import com.example.data.TeamResetResult
import com.example.data.UnconfiguredSmsOtpGateway
import com.example.data.UsdtVerificationResult
import com.example.data.UsdtVerificationService
import com.example.data.WalletDepositResult
import com.example.data.WalletDepositVerifyResult
import com.example.data.WalletLoadResult
import com.example.data.WalletPayoutResult
import com.example.data.WalletService
import com.example.data.WalletUpiMutationResult
import com.example.data.applyOneTimeRegistrationCashbackToSnapshot
import com.example.data.applyPointsRedemptionToSnapshot
import com.example.data.applyTeamResetToSnapshot
import com.example.data.applyVerifiedPurchaseCoinsToSnapshot
import com.example.data.migrateSnapshotStatsBaselineIfNeeded
import com.example.model.AccountRole
import com.example.model.AppConfiguration
import com.example.model.BankAccountVerificationStatus
import com.example.model.BuyOrderRecord
import com.example.model.BuyOrderStatus
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.CURRENT_STATS_BASELINE_VERSION
import com.example.model.CurrencyType
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.LEGACY_SEEDED_TX_IDS
import com.example.model.MAXIMUM_USDT_DEPOSIT
import com.example.model.MAXIMUM_USDT_DEPOSIT_ERROR
import com.example.model.MINIMUM_USDT_DEPOSIT
import com.example.model.MINIMUM_USDT_DEPOSIT_ERROR
import com.example.model.MINIMUM_WITHDRAWAL_ERROR
import com.example.model.MathOp
import com.example.model.NEW_USER_REGISTRATION_CASHBACK_INR
import com.example.model.NEW_USER_REGISTRATION_POINTS
import com.example.model.OFFLINE_ERROR_MESSAGE
import com.example.model.ORDER_LIST_COUNT
import com.example.model.ORDER_LIST_MAX_AMOUNT_INR
import com.example.model.ORDER_LIST_MIN_AMOUNT_INR
import com.example.model.OrderHistoryBadgeStatus
import com.example.model.OrderHistoryTab
import com.example.model.OrderIdGenerator
import com.example.model.OrderStatus
import com.example.model.PAYMENT_SECTION_GROUPS
import com.example.model.PRIMARY_ADMIN_EMAIL
import com.example.model.PUBLIC_INVITATION_LINK
import com.example.model.ReferralAttributionSource
import com.example.model.ReferralRecord
import com.example.model.ReferralReviewHistoryEntry
import com.example.model.ReferralStatus
import com.example.model.UpiVerificationStatus
import com.example.model.PaymentSectionOrder
import com.example.model.PnpUiState
import com.example.model.REAL_BANK_ACCOUNTS
import com.example.model.REFERRAL_BONUS_INR
import com.example.model.REGISTRATION_CASHBACK_TITLE
import com.example.model.REGISTRATION_OTP_REQUIRED
import com.example.model.RewardType
import com.example.model.TEAM_B_COMMISSION_RATE_PERCENT
import com.example.model.TeamMember
import com.example.model.TeamStats
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.model.USDT_CONFIGURED_RATE_LABEL
import com.example.model.USDT_RATE_DISPLAY_LABEL
import com.example.model.USDT_TO_INR_RATE
import com.example.model.UpiAccount
import com.example.model.UpiProvider
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.model.UserBankAccount
import com.example.model.UserProfile
import com.example.model.WalletTransactionRecord
import com.example.model.WalletTxType
import com.example.model.WithdrawalMethodOption
import com.example.model.WithdrawalStatusStage
import com.example.model.WithdrawalValidationResult
import com.example.model.buildOrderHistoryEntries
import com.example.model.buildReferralLink
import com.example.model.buildStatisticsTrendSeries
import com.example.model.calculateCashbackReward
import com.example.model.calculateCoinRedemptionInr
import com.example.model.calculateDepositPoints
import com.example.model.calculatePurchaseCoins
import com.example.model.getAssignedBankAccountForOrderIndex
import com.example.model.isLegacyDemoBankAccount
import com.example.model.calculateRedemptionInr
import com.example.model.calculateTeamBCommission
import com.example.model.computePurchaseVolumeInr
import com.example.model.computeQualifyingFirstDepositBonus
import com.example.model.computeReceiveVolumeInr
import com.example.model.convertInrToUsdt
import com.example.model.convertUsdtToInr
import com.example.model.deduplicateTransactionsByOrderCode
import com.example.model.generateEasyMathPuzzle
import com.example.model.getPaymentSectionOrders
import com.example.model.getTaskRewards
import com.example.model.isCashbackTransactionRecord
import com.example.model.isFirstDepositBonusEligible
import com.example.model.isOwnerAdminAuthorized
import com.example.model.isValidUpiId
import com.example.model.isValidUsdtWithdrawalAddress
import com.example.model.isValidWithdrawalAmount
import com.example.model.maxRedeemablePoints
import com.example.model.registrationCashbackOrderCode
import com.example.model.registrationCashbackTxId
import com.example.model.registrationCashbackWalletTxId
import com.example.model.resolveOrderPayoutDisplay
import com.example.model.resolveVerifiedUserPayoutDetails
import com.example.model.upsertTransactionInList
import com.example.model.validateWithdrawalRequest
import com.example.ui.components.QrCodeEncoder
import com.example.ui.components.StartupPopupStage
import com.example.ui.components.advanceStartupPopup
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpPending
import com.example.ui.theme.PnpSuccess
import com.example.ui.theme.TurqBackground
import com.example.ui.theme.TurqHeaderEnd
import com.example.ui.theme.TurqHeaderStart
import com.example.ui.theme.TurqPending
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSuccess
import com.example.viewmodel.PnpPayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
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
    val vm = PnpPayViewModel(enableCountdownTicker = false)
    val state = vm.uiState.value

    // Banners & Offers use 5.2% cashback
    assertTrue(state.banners.first().title.contains("5.2%"))
    state.cashbackOffers.forEach { offer ->
      assertEquals(5.2, offer.cashbackPercent, 0.001)
      assertEquals(calculateCashbackReward(offer.orderAmountInr), offer.rewardInr, 0.001)
    }

    // Team B uses 2% commission while Team C remains 1.5%, starting from fresh ₹0 statistics baseline
    assertEquals(2.0, state.teamStats.levelBRatePercent, 0.001)
    assertEquals(0.00, state.teamStats.levelBCommission, 0.001)
    assertEquals(1.5, state.teamStats.levelCRatePercent, 0.001)
    assertEquals(0.00, state.teamStats.levelCCommission, 0.001)
    assertEquals(0.00, state.teamStats.myTotalCommissions, 0.001)
    assertEquals(0, state.teamStats.totalTeamMembers)
    assertTrue(state.teamMembers.isEmpty())
    assertEquals(0.00, state.previewRewardInr, 0.001)
    assertEquals(0.00, state.currentScore, 0.001)
    assertEquals(0.00, state.redeemedPoints, 0.001)

    // Initial orders & non-failed transactions match 5.2%
    state.orders.forEach { order ->
      assertEquals(calculateCashbackReward(order.inrAmount), order.rewardAmount, 0.001)
    }
    state.transactions.filter { it.status != TxStatus.FAILED }.forEach { tx ->
      assertEquals(calculateCashbackReward(tx.amount), tx.rewardAmount, 0.001)
    }

    // Creating a ₹1,000 order computes ₹52.00 preview reward while keeping ₹0.00 unauthenticated balance and ₹0 payable
    vm.createNewPreviewOrder(1000.0) {}
    advanceUntilIdle()
    val createdOrder = vm.uiState.value.activeOrder!!
    assertEquals(52.00, createdOrder.rewardAmount, 0.001)
    assertEquals(0.00, vm.uiState.value.previewBalanceInr, 0.001)
    assertEquals(0.00, vm.uiState.value.actualPayableRewardInr, 0.001)

    // Selecting quantity 2 on ₹5,000 slot (total ₹10,000) computes ₹520.00 preview reward
    vm.updateCashbackQuantity("cb-4", 1)
    vm.receiveCashbackOffer("cb-4") {}
    advanceUntilIdle()
    val cbOrder = vm.uiState.value.activeOrder!!
    assertEquals(10000.00, cbOrder.inrAmount, 0.001)
    assertEquals(520.00, cbOrder.rewardAmount, 0.001)
  }

  @Test
  fun usdtNetworksAndQrCodes_preserveExactAddressesAndGenerateFinderPatterns() {
    assertEquals(10.0, MINIMUM_USDT_DEPOSIT, 0.001)
    assertEquals("Minimum deposit amount is 10 USDT.", MINIMUM_USDT_DEPOSIT_ERROR)
    assertEquals("0x8ca383a3c5df3a85aa57849cb96133989ce741ad", UsdtNetwork.BSC_BEP20.walletAddress)
    assertEquals("TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25", UsdtNetwork.TRON_TRC20.walletAddress)

    val tronHex = DefaultUsdtVerificationService.tronBase58ToHex(UsdtNetwork.TRON_TRC20.walletAddress)
    assertTrue(tronHex != null && tronHex.startsWith("41") && tronHex.length == 42)

    val bscQr = QrCodeEncoder.encode(UsdtNetwork.BSC_BEP20.walletAddress)
    val tronQr = QrCodeEncoder.encode(UsdtNetwork.TRON_TRC20.walletAddress)

    assertTrue(bscQr.size >= 29)
    assertTrue(tronQr.size >= 29)
    assertFalse(bscQr.modules.contentEquals(tronQr.modules))

    // Top-left and top-right 7x7 finder corners must be dark
    assertTrue(bscQr.get(0, 0))
    assertTrue(bscQr.get(6, 6))
    assertTrue(bscQr.get(0, bscQr.size - 1))
    assertTrue(bscQr.get(bscQr.size - 1, 0))
    assertTrue(tronQr.get(0, 0))
    assertTrue(tronQr.get(0, tronQr.size - 1))
  }

  @Test
  fun usdtVerifier_validatesBscAndTronReceiptsContractsRecipientsAndMinimumAmount() {
    val bscHash = "0x" + "a".repeat(64)
    val tronHash = "b".repeat(64)

    // Cross-network hash rejection
    assertEquals(null, DefaultUsdtVerificationService.normalizeAndValidateTxHash(UsdtNetwork.TRON_TRC20, bscHash))
    assertEquals(null, DefaultUsdtVerificationService.normalizeAndValidateTxHash(UsdtNetwork.BSC_BEP20, tronHash))

    // Valid BSC BEP20 receipt for 25 USDT (25 * 10^18 = 0x15af1d78b58c40000)
    val bscRecipientPadded = "0x0000000000000000000000008ca383a3c5df3a85aa57849cb96133989ce741ad"
    val validBscJson =
      """
      {
        "jsonrpc":"2.0",
        "id":1,
        "result":{
          "status":"0x1",
          "logs":[
            {
              "address":"0x55d398326f99059ff775485246999027b3197955",
              "topics":[
                "0xddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef",
                "0x0000000000000000000000001111111111111111111111111111111111111111",
                "$bscRecipientPadded"
              ],
              "data":"0x0000000000000000000000000000000000000000000000015af1d78b58c40000"
            }
          ]
        }
      }
      """.trimIndent()
    val bscRes = DefaultUsdtVerificationService.parseBscReceiptResponse(validBscJson, bscHash, 25.0)
    assertTrue(bscRes is UsdtVerificationResult.Verified)
    assertEquals(25.0, (bscRes as UsdtVerificationResult.Verified).verifiedAmountUsdt, 0.0001)

    // Wrong token contract on BSC -> Rejected
    val wrongContractBsc = validBscJson.replace(
      "0x55d398326f99059ff775485246999027b3197955",
      "0x9999999999999999999999999999999999999999",
    )
    assertTrue(
      DefaultUsdtVerificationService.parseBscReceiptResponse(wrongContractBsc, bscHash, 25.0) is UsdtVerificationResult.Rejected
    )

    // Valid TRON TRC20 transaction for 15 USDT (15_000_000 = 0xe4e1c0)
    val tronContractHex = DefaultUsdtVerificationService.tronBase58ToHex(UsdtNetwork.TRON_TRC20.usdtContractAddress)!!
    val tronRecipientNo41 = DefaultUsdtVerificationService.tronBase58ToHex(UsdtNetwork.TRON_TRC20.walletAddress)!!.removePrefix("41")
    val validTronJson =
      """
      {
        "id":"$tronHash",
        "receipt":{"result":"SUCCESS"},
        "log":[
          {
            "address":"$tronContractHex",
            "topics":[
              "ddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef",
              "0000000000000000000000001111111111111111111111111111111111111111",
              "000000000000000000000000$tronRecipientNo41"
            ],
            "data":"0000000000000000000000000000000000000000000000000000000000e4e1c0"
          }
        ]
      }
      """.trimIndent()
    val tronRes = DefaultUsdtVerificationService.parseTronTransactionInfoResponse(validTronJson, tronHash, 15.0)
    assertTrue(tronRes is UsdtVerificationResult.Verified)
    assertEquals(15.0, (tronRes as UsdtVerificationResult.Verified).verifiedAmountUsdt, 0.0001)

    // Wrong amount (< requested) on TRON -> Rejected
    val insufficientTronRes = DefaultUsdtVerificationService.parseTronTransactionInfoResponse(validTronJson, tronHash, 20.0)
    assertTrue(insufficientTronRes is UsdtVerificationResult.Rejected)

    // Unconfirmed TRON tx without receipt/log -> Pending
    val pendingTronRes = DefaultUsdtVerificationService.parseTronTransactionInfoResponse("""{"id":"$tronHash"}""", tronHash, 10.0)
    assertTrue(pendingTronRes is UsdtVerificationResult.Pending)

    // Unconfirmed BSC receipt without status -> Pending
    val pendingBscRes = DefaultUsdtVerificationService.parseBscReceiptResponse("""{"jsonrpc":"2.0","id":1,"result":{"logs":[]}}""", bscHash, 10.0)
    assertTrue(pendingBscRes is UsdtVerificationResult.Pending)

    // Wrong recipient on BSC -> Rejected
    val wrongRecipientBsc = validBscJson.replace(
      bscRecipientPadded,
      "0x0000000000000000000000002222222222222222222222222222222222222222",
    )
    assertTrue(
      DefaultUsdtVerificationService.parseBscReceiptResponse(wrongRecipientBsc, bscHash, 25.0) is UsdtVerificationResult.Rejected
    )
  }

  @Test
  fun usdtService_rejectsBelowMinimumAndDuplicateHashesOnBackend() = runTest {
    val service = DefaultUsdtVerificationService(ioDispatcher = testDispatcher)
    val belowMin = service.verifyDeposit(
      network = UsdtNetwork.TRON_TRC20,
      expectedAmountUsdt = 9.5,
      txHash = "",
      alreadyCreditedHashes = emptySet(),
    )
    assertTrue(belowMin is UsdtVerificationResult.Rejected)
    assertEquals(MINIMUM_USDT_DEPOSIT_ERROR, (belowMin as UsdtVerificationResult.Rejected).reason)

    val duplicateHash = "0x" + "c".repeat(64)
    val dupResult = service.verifyDeposit(
      network = UsdtNetwork.BSC_BEP20,
      expectedAmountUsdt = 25.0,
      txHash = duplicateHash,
      alreadyCreditedHashes = setOf(duplicateHash),
    )
    assertTrue(dupResult is UsdtVerificationResult.Rejected)
    assertTrue((dupResult as UsdtVerificationResult.Rejected).reason.contains("Duplicate"))
  }

  @Test
  fun viewModel_usdtDepositValidationPendingSuccessFailedAndDuplicatePrevention() = runTest {
    val fakeService =
      object : UsdtVerificationService {
        override suspend fun verifyDeposit(
          network: UsdtNetwork,
          expectedAmountUsdt: Double,
          txHash: String,
          alreadyCreditedHashes: Set<String>,
        ): UsdtVerificationResult {
          val normalized = txHash.trim().lowercase()
          return when {
            expectedAmountUsdt < MINIMUM_USDT_DEPOSIT ->
              UsdtVerificationResult.Rejected(null, MINIMUM_USDT_DEPOSIT_ERROR, recordAsFailed = false)
            normalized.isEmpty() ->
              UsdtVerificationResult.Pending(null, message = "Pending server verification")
            normalized in alreadyCreditedHashes ->
              UsdtVerificationResult.Rejected(normalized, "Duplicate transaction blocked", recordAsFailed = true)
            normalized == "0x" + "f".repeat(64) ->
              UsdtVerificationResult.Rejected(normalized, "Wrong recipient", recordAsFailed = true)
            else ->
              UsdtVerificationResult.Verified(
                normalizedTxHash = normalized,
                verifiedAmountUsdt = expectedAmountUsdt,
                tokenContract = network.usdtContractAddress,
                recipientAddress = network.walletAddress,
                message = "Verified on-chain & server-side",
              )
          }
        }
      }

    val vm = PnpPayViewModel(
      usdtVerificationService = fakeService,
      enableCountdownTicker = false,
    )
    val initialBalance = vm.uiState.value.previewBalanceUsdt
    val initialTxCount = vm.uiState.value.transactions.size

    // 1. Rejects below 10 USDT without crediting or creating tx
    var belowOk = true
    var belowMsg = ""
    vm.requestUsdtDepositPreview(UsdtNetwork.BSC_BEP20, 9.99, "") { ok, msg ->
      belowOk = ok
      belowMsg = msg
    }
    advanceUntilIdle()
    assertFalse(belowOk)
    assertEquals(MINIMUM_USDT_DEPOSIT_ERROR, belowMsg)
    assertEquals(initialBalance, vm.uiState.value.previewBalanceUsdt, 0.001)
    assertEquals(initialTxCount, vm.uiState.value.transactions.size)

    // 2. Blank tx hash -> Pending, does NOT credit balance or points
    var pendingOk = false
    vm.requestUsdtDepositPreview(UsdtNetwork.TRON_TRC20, 10.0, "") { ok, _ -> pendingOk = ok }
    advanceUntilIdle()
    assertTrue(pendingOk)
    assertEquals(initialBalance, vm.uiState.value.previewBalanceUsdt, 0.001)
    assertEquals(0.0, vm.uiState.value.currentScore, 0.001)
    assertEquals(TxStatus.PENDING, vm.uiState.value.usdtDeposits.first().status)
    assertEquals(CurrencyType.USDT, vm.uiState.value.transactions.first().currency)

    // 3. Verified server-side deposit >= 10 USDT -> credits once, marks SUCCESS, and awards 0.20x INR points
    val verifiedHash = "0x" + "1".repeat(64)
    var verifiedOk = false
    vm.requestUsdtDepositPreview(UsdtNetwork.BSC_BEP20, 20.0, verifiedHash) { ok, _ -> verifiedOk = ok }
    advanceUntilIdle()
    assertTrue(verifiedOk)
    assertEquals(initialBalance + 20.0, vm.uiState.value.previewBalanceUsdt, 0.001)
    assertEquals(calculateDepositPoints(convertUsdtToInr(20.0)), vm.uiState.value.currentScore, 0.001)
    assertEquals(convertUsdtToInr(20.0), vm.uiState.value.totalDepositsInr, 0.001)
    assertEquals(TxStatus.SUCCESS, vm.uiState.value.usdtDeposits.first().status)

    // 4. Duplicate tx hash -> blocked & balance/points NOT credited again, recorded as FAILED
    val scoreAfterFirstVerified = vm.uiState.value.currentScore
    var dupOk = true
    vm.requestUsdtDepositPreview(UsdtNetwork.BSC_BEP20, 20.0, verifiedHash) { ok, _ -> dupOk = ok }
    advanceUntilIdle()
    assertFalse(dupOk)
    assertEquals(initialBalance + 20.0, vm.uiState.value.previewBalanceUsdt, 0.001)
    assertEquals(scoreAfterFirstVerified, vm.uiState.value.currentScore, 0.001)
    assertEquals(TxStatus.FAILED, vm.uiState.value.usdtDeposits.first().status)

    // 5. Failed on-chain mismatch -> recorded as FAILED, balance & points unchanged
    var failedOk = true
    vm.requestUsdtDepositPreview(UsdtNetwork.BSC_BEP20, 15.0, "0x" + "f".repeat(64)) { ok, _ -> failedOk = ok }
    advanceUntilIdle()
    assertFalse(failedOk)
    assertEquals(initialBalance + 20.0, vm.uiState.value.previewBalanceUsdt, 0.001)
    assertEquals(scoreAfterFirstVerified, vm.uiState.value.currentScore, 0.001)
    assertEquals(TxStatus.FAILED, vm.uiState.value.usdtDeposits.first().status)
  }

  @Test
  fun usdtExchangeRate_isConfiguredAt114InrConsistently() {
    assertEquals(114.0, USDT_TO_INR_RATE, 0.001)
    assertEquals("1 USDT = ₹114 INR", USDT_RATE_DISPLAY_LABEL)
    assertTrue(USDT_CONFIGURED_RATE_LABEL.contains("1 USDT = ₹114 INR"))
    assertTrue(USDT_CONFIGURED_RATE_LABEL.contains("Configured App Rate"))

    assertEquals(1.75, convertInrToUsdt(200.0), 0.001)
    assertEquals(10.0, convertInrToUsdt(1140.0), 0.001)
    assertEquals(50.0, convertInrToUsdt(5700.0), 0.001)
    assertEquals(100.0, convertInrToUsdt(11400.0), 0.001)

    assertEquals(1140.0, convertUsdtToInr(10.0), 0.001)
    assertEquals(5700.0, convertUsdtToInr(50.0), 0.001)
    assertEquals(11400.0, convertUsdtToInr(100.0), 0.001)

    val vm = PnpPayViewModel(enableCountdownTicker = false)
    assertEquals(0.00, vm.uiState.value.previewBalanceUsdt, 0.001)
  }

  @Test
  fun mathPuzzleGenerator_supportsAllFourOperationsAndRefreshesCleanly() {
    MathOp.entries.forEach { op ->
      val puzzle = generateEasyMathPuzzle(preferredOp = op)
      assertEquals(op, puzzle.operator)
      assertTrue(puzzle.question.contains(op.symbol))
      assertTrue(puzzle.answer >= 0)
    }
  }

  private class SpySmsOtpGateway(override val isConfigured: Boolean = true) : SmsOtpGateway {
    override val providerRequirementMessage: String = "Spy SMS gateway"
    var lastOtpCode: String? = null
    var lastMobile: String? = null
    var lastPurpose: OtpPurpose? = null
    var sendCount: Int = 0

    override suspend fun deliverOtp(
      mobile: String,
      otpCode: String,
      purpose: OtpPurpose,
    ): Result<Unit> {
      lastMobile = mobile
      lastOtpCode = otpCode
      lastPurpose = purpose
      sendCount += 1
      return Result.success(Unit)
    }
  }

  @Test
  fun scenario1_and_2_firstTimeRegistration_createsPermanentUniqueIdHashesPasswordAndBlocksDuplicates() =
    runTest {
      val db = InMemoryAuthDatabaseBackend()
      val smsSpy = SpySmsOtpGateway()
      val authService =
        DefaultAuthAccountService(
          database = db,
          smsGateway = smsSpy,
          ioDispatcher = testDispatcher,
        )
      val vm =
        PnpPayViewModel(
          enableCountdownTicker = false,
          authAccountService = authService,
        )
      assertFalse(vm.uiState.value.isAuthenticated)

      val mobile = "+919876543210"
      var otpMsg = ""
      vm.sendAuthOtp(mobile, OtpPurpose.REGISTRATION) { _, msg -> otpMsg = msg }
      advanceUntilIdle()
      val generatedOtp = smsSpy.lastOtpCode!!
      assertFalse(otpMsg.contains(generatedOtp)) // Never leak OTP in UI banner/messages

      // Wrong math puzzle answer rejected
      var badPuzzleOk = true
      val regPuzzle = vm.uiState.value.registerPuzzle
      vm.registerAccount(
        fullName = "Aarav Mehta",
        fullMobile = mobile,
        password = "Password123",
        confirmPassword = "Password123",
        otpCode = generatedOtp,
        referralCode = "",
        puzzleAnswer = (regPuzzle.answer + 5).toString(),
      ) { ok, _ -> badPuzzleOk = ok }
      advanceUntilIdle()
      assertFalse(badPuzzleOk)
      assertFalse(vm.uiState.value.isAuthenticated)

      // Valid registration creates one permanent userId with salted PBKDF2 hash & identical Task/Reward rules
      var regOk = false
      var alreadyCalled = false
      vm.registerAccount(
        fullName = "Aarav Mehta",
        fullMobile = mobile,
        password = "Password123",
        confirmPassword = "Password123",
        otpCode = generatedOtp,
        referralCode = "",
        puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
        onAlreadyExists = { alreadyCalled = true },
      ) { ok, _ -> regOk = ok }
      advanceUntilIdle()

      assertTrue(regOk)
      assertFalse(alreadyCalled)
      assertTrue(vm.uiState.value.isAuthenticated)
      val originalUserId = vm.uiState.value.activeUserId
      assertTrue(originalUserId.startsWith("PNP-"))
      assertEquals("Aarav Mehta", vm.uiState.value.profile.displayName)
      assertEquals(5, vm.uiState.value.taskRewards.lifetime.size)
      assertEquals(300.0, vm.uiState.value.taskRewards.daily.reward, 0.001)
      assertEquals(1500.0, vm.uiState.value.taskRewards.special.reward, 0.001)

      val storedRecord = db.getAccountByMobile(mobile)!!
      assertEquals(originalUserId, storedRecord.userId)
      assertNotEquals("Password123", storedRecord.passwordHash)
      assertTrue(storedRecord.passwordHash.startsWith("pbkdf2_sha256$"))
      assertTrue(AuthCrypto.verifySecret("Password123", storedRecord.passwordHash))

      // Scenario 2: Duplicate registration for same mobile is rejected & redirects to Login
      vm.logout()
      advanceUntilIdle()
      var dupOk = true
      var dupAlreadyMobile = ""
      vm.registerAccount(
        fullName = "Duplicate User",
        fullMobile = mobile,
        password = "OtherPass99",
        confirmPassword = "OtherPass99",
        otpCode = "",
        referralCode = "",
        puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
        onAlreadyExists = { dupAlreadyMobile = it },
      ) { ok, _ -> dupOk = ok }
      advanceUntilIdle()

      assertFalse(dupOk)
      assertEquals(mobile, dupAlreadyMobile)
      assertEquals(1, db.accountCountForMobile(mobile))
      assertEquals(originalUserId, db.getAccountByMobile(mobile)!!.userId)
    }

  @Test
  fun scenario3_concurrentSimultaneousRegistrations_enforceSingleUniqueAccount() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val service =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val mobile = "+919811112222"

    val results =
      (1..8).map { idx ->
        async {
          service.registerAccount(
            fullName = "Concurrent User $idx",
            rawMobile = mobile,
            password = "StrongPass${idx}0",
            confirmPassword = "StrongPass${idx}0",
            otpCode = null,
            referralCode = "",
          )
        }
      }.awaitAll()

    val successes = results.filterIsInstance<RegisterResult.Success>()
    val duplicates = results.filterIsInstance<RegisterResult.AlreadyRegistered>()
    assertEquals(1, successes.size)
    assertEquals(7, duplicates.size)
    assertEquals(1, db.accountCountForMobile(mobile))
  }

  @Test
  fun scenario4_and_5_existingAccountLogin_restoresOriginalIdAndRejectsWrongPasswordWithExactMessage() =
    runTest {
      val db = InMemoryAuthDatabaseBackend()
      val authService =
        DefaultAuthAccountService(
          database = db,
          smsGateway = UnconfiguredSmsOtpGateway(),
          ioDispatcher = testDispatcher,
        )
      val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
      val mobile = "+919822223333"

      vm.registerAccount(
        fullName = "Riya Sharma",
        fullMobile = mobile,
        password = "RiyaPass2026",
        confirmPassword = "RiyaPass2026",
        otpCode = "",
        referralCode = "",
        puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
      ) { _, _ -> }
      advanceUntilIdle()
      val originalUserId = vm.uiState.value.activeUserId

      // Mutate account state (prefer USDT + order) then log out
      vm.setPreferredCurrency(CurrencyType.USDT)
      vm.createNewPreviewOrder(1000.0) {}
      advanceUntilIdle()
      vm.logout()
      advanceUntilIdle()
      assertFalse(vm.uiState.value.isAuthenticated)

      // Scenario 5: Wrong password returns exact message & does not authenticate or create new ID
      var wrongOk = true
      var wrongMsg = ""
      vm.loginWithPassword(
        fullMobile = mobile,
        password = "WrongPass1",
        puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
      ) { ok, msg ->
        wrongOk = ok
        wrongMsg = msg
      }
      advanceUntilIdle()
      assertFalse(wrongOk)
      assertEquals(
        "Incorrect password. Please try again or use Forgot Password.",
        wrongMsg,
      )
      assertFalse(vm.uiState.value.isAuthenticated)
      assertEquals(1, db.accountCountForMobile(mobile))

      // Scenario 4: Correct password logs back into original account and restores saved state
      var okLogin = false
      vm.loginWithPassword(
        fullMobile = mobile,
        password = "RiyaPass2026",
        puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
      ) { ok, _ -> okLogin = ok }
      advanceUntilIdle()

      assertTrue(okLogin)
      assertTrue(vm.uiState.value.isAuthenticated)
      assertEquals(originalUserId, vm.uiState.value.activeUserId)
      assertEquals(CurrencyType.USDT, vm.uiState.value.preferredCurrency)
      assertEquals(1000.0, vm.uiState.value.orders.first().inrAmount, 0.01)
      assertEquals(1, db.accountCountForMobile(mobile))
    }

  @Test
  fun scenario6_7_8_9_10_forgotPasswordOtpLifecycleSecurityAndPasswordReset() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val smsSpy = SpySmsOtpGateway()
    var fakeNow = 1_700_000_000_000L
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = smsSpy,
        ioDispatcher = testDispatcher,
        nowMillis = { fakeNow },
        otpTtlMs = 5 * 60_000L,
        resendCooldownMs = 60_000L,
        maxResendsPerWindow = 3,
        maxVerifyAttempts = 5,
      )

    // Unconfigured SMS provider honestly reports NotConfigured and never emits fake OTP
    val unconfiguredService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    assertFalse(unconfiguredService.isSmsOtpConfigured)
    assertTrue(
      unconfiguredService.requestOtp("+919833334444", OtpPurpose.PASSWORD_RESET) is OtpSendResult.NotConfigured
    )

    // Register user via ViewModel
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    val mobile = "+919833334444"
    vm.sendAuthOtp(mobile, OtpPurpose.REGISTRATION) { _, _ -> }
    advanceUntilIdle()
    val regOtp = smsSpy.lastOtpCode!!
    vm.registerAccount(
      fullName = "Kabir Rao",
      fullMobile = mobile,
      password = "OldPassword1",
      confirmPassword = "OldPassword1",
      otpCode = regOtp,
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val originalUserId = vm.uiState.value.activeUserId
    vm.logout()
    advanceUntilIdle()

    // Scenario 6a: Unregistered mobile rejected cleanly
    var unknownOk = true
    vm.requestForgotPasswordOtp(
      fullMobile = "+919899999999",
      puzzleAnswer = vm.uiState.value.forgotPasswordPuzzle.answer.toString(),
    ) { ok, _ -> unknownOk = ok }
    advanceUntilIdle()
    assertFalse(unknownOk)

    // Scenario 6b: Registered mobile receives real OTP via configured SMS gateway
    var sendOk = false
    vm.requestForgotPasswordOtp(
      fullMobile = mobile,
      puzzleAnswer = vm.uiState.value.forgotPasswordPuzzle.answer.toString(),
    ) { ok, _ -> sendOk = ok }
    advanceUntilIdle()
    assertTrue(sendOk)
    val firstResetOtp = smsSpy.lastOtpCode!!
    assertEquals(OtpPurpose.PASSWORD_RESET, smsSpy.lastPurpose)

    // Scenario 7: Invalid OTP increments attempt counter & locks out after 5 wrong attempts
    repeat(4) { idx ->
      val badCode = if (firstResetOtp == "00000$idx") "11111$idx" else "00000$idx"
      val res = authService.verifyOtp(mobile, OtpPurpose.PASSWORD_RESET, badCode)
      assertTrue(res is OtpVerifyResult.InvalidCode)
      assertEquals(4 - idx, (res as OtpVerifyResult.InvalidCode).remainingAttempts)
    }
    val fifthRes =
      authService.verifyOtp(
        mobile,
        OtpPurpose.PASSWORD_RESET,
        if (firstResetOtp == "999999") "888888" else "999999",
      )
    assertTrue(fifthRes is OtpVerifyResult.TooManyAttempts)

    // Scenario 9: Cooldown blocks immediate resend; advancing 61s permits resend up to limit (3/15m)
    val rateLimited = authService.requestOtp(mobile, OtpPurpose.PASSWORD_RESET)
    assertTrue(rateLimited is OtpSendResult.RateLimited)

    fakeNow += 61_000L
    val resend2 = authService.requestOtp(mobile, OtpPurpose.PASSWORD_RESET)
    assertTrue(resend2 is OtpSendResult.Sent)
    val secondResetOtp = smsSpy.lastOtpCode!!

    // Scenario 8: OTP expires after 5 minutes
    fakeNow += 5 * 60_000L + 1_000L
    val expiredRes = authService.verifyOtp(mobile, OtpPurpose.PASSWORD_RESET, secondResetOtp)
    assertTrue(expiredRes is OtpVerifyResult.Expired)

    // Request 3rd OTP inside 15m window -> succeeds; 4th inside 15m window is rate-limited
    val resend3 = authService.requestOtp(mobile, OtpPurpose.PASSWORD_RESET)
    assertTrue(resend3 is OtpSendResult.Sent)
    val thirdResetOtp = smsSpy.lastOtpCode!!
    fakeNow += 61_000L
    val resend4Blocked = authService.requestOtp(mobile, OtpPurpose.PASSWORD_RESET)
    assertTrue(resend4Blocked is OtpSendResult.RateLimited)

    // Scenario 10: Verify 3rd OTP, validate password rules, reset password, enforce single-use OTP
    var verifyOk = false
    vm.verifyForgotPasswordOtp(mobile, thirdResetOtp) { ok, _ -> verifyOk = ok }
    advanceUntilIdle()
    assertTrue(verifyOk)
    val savedToken = vm.uiState.value.forgotPasswordResetToken!!
    assertNotNull(savedToken)

    // Single-use OTP check: reusing thirdResetOtp must fail
    assertTrue(
      authService.verifyOtp(mobile, OtpPurpose.PASSWORD_RESET, thirdResetOtp) is OtpVerifyResult.Expired
    )

    // Password mismatch rejected without consuming reset token
    var mismatchOk = true
    vm.completePasswordReset(mobile, "NewStrong9", "Mismatch99") { ok, _ -> mismatchOk = ok }
    advanceUntilIdle()
    assertFalse(mismatchOk)

    // Matching strong password resets password with exact success message & preserves original userId
    var resetOk = false
    var resetMsg = ""
    vm.completePasswordReset(mobile, "NewStrong9", "NewStrong9") { ok, msg ->
      resetOk = ok
      resetMsg = msg
    }
    advanceUntilIdle()
    assertTrue(resetOk)
    assertEquals("Password reset successfully. Please log in with your new password.", resetMsg)

    // Single-use token check: cannot reuse verificationToken again
    val replayReset =
      authService.resetPasswordWithToken(mobile, savedToken, "Another123", "Another123")
    assertTrue(replayReset is ResetPasswordResult.InvalidOrExpiredVerification)

    // Old password fails, new password logs in & preserves originalUserId
    var oldPwdOk = true
    vm.loginWithPassword(
      mobile,
      "OldPassword1",
      vm.uiState.value.loginPuzzle.answer.toString(),
    ) { ok, _ -> oldPwdOk = ok }
    advanceUntilIdle()
    assertFalse(oldPwdOk)

    var newPwdOk = false
    vm.loginWithPassword(
      mobile,
      "NewStrong9",
      vm.uiState.value.loginPuzzle.answer.toString(),
    ) { ok, _ -> newPwdOk = ok }
    advanceUntilIdle()
    assertTrue(newPwdOk)
    assertEquals(originalUserId, vm.uiState.value.activeUserId)
    assertEquals("Kabir Rao", vm.uiState.value.profile.displayName)
  }

  @Test
  fun scenario11_and_12_crossDeviceRestorationAndMultiAccountIsolation() = runTest {
    val sharedDb = InMemoryAuthDatabaseBackend()
    val fakeUsdtService =
      object : UsdtVerificationService {
        override suspend fun verifyDeposit(
          network: UsdtNetwork,
          expectedAmountUsdt: Double,
          txHash: String,
          alreadyCreditedHashes: Set<String>,
        ): UsdtVerificationResult =
          UsdtVerificationResult.Verified(
            normalizedTxHash = txHash.lowercase(),
            verifiedAmountUsdt = expectedAmountUsdt,
            tokenContract = network.usdtContractAddress,
            recipientAddress = network.walletAddress,
            message = "Verified on-chain",
          )
      }
    val claimService = DefaultRewardClaimService(ioDispatcher = testDispatcher)

    // Device A: Register Account 1 (+919844445555), deposit 100 USDT, claim life_10000, set currency
    val authServiceA =
      DefaultAuthAccountService(
        database = sharedDb,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val deviceA =
      PnpPayViewModel(
        usdtVerificationService = fakeUsdtService,
        rewardClaimService = claimService,
        enableCountdownTicker = false,
        authAccountService = authServiceA,
      )
    val mobile1 = "+919844445555"
    deviceA.registerAccount(
      fullName = "User One",
      fullMobile = mobile1,
      password = "UserOne123",
      confirmPassword = "UserOne123",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = deviceA.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val uid1 = deviceA.uiState.value.activeUserId

    val depositHash = "0x" + "7".repeat(64)
    deviceA.requestUsdtDepositPreview(UsdtNetwork.BSC_BEP20, 100.0, depositHash) { _, _ -> }
    advanceUntilIdle()
    deviceA.claimTaskReward("life_10000", RewardType.LIFETIME) { _, _ -> }
    advanceUntilIdle()
    deviceA.setPreferredCurrency(CurrencyType.USDT)
    deviceA.changeScoreTier("Tier S (1 pt = ₹1.20)", 1.2)
    advanceUntilIdle()

    // Verify full snapshot JSON round-trip (used by PersistedAuthDatabaseBackend / remote sync)
    val stored1 = sharedDb.getAccountByMobile(mobile1)!!
    val roundTripJson =
      AccountSnapshotSerializer.encodeDatabase(
        AccountSnapshotSerializer.AccountDatabasePayload(
          mobileToUserId = mapOf(mobile1 to uid1),
          accounts = mapOf(uid1 to stored1),
        )
      )
    val decodedDb = AccountSnapshotSerializer.decodeDatabase(roundTripJson)!!
    val decodedSnap = decodedDb.accounts[uid1]!!.snapshot
    assertEquals(uid1, decodedSnap.userId)
    assertEquals(101.75, decodedSnap.previewBalanceUsdt, 0.01)
    assertTrue("life_10000" in decodedSnap.claimedLifetimeRewards)
    assertTrue(depositHash in decodedSnap.creditedTxHashes)

    // Device B (simulating fresh install / second phone): logs into Account 1 and restores ALL data
    val authServiceB =
      DefaultAuthAccountService(
        database = sharedDb,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val deviceB =
      PnpPayViewModel(
        usdtVerificationService = fakeUsdtService,
        rewardClaimService = claimService,
        enableCountdownTicker = false,
        authAccountService = authServiceB,
      )
    var bLoginOk = false
    deviceB.loginWithPassword(
      fullMobile = mobile1,
      password = "UserOne123",
      puzzleAnswer = deviceB.uiState.value.loginPuzzle.answer.toString(),
    ) { ok, _ -> bLoginOk = ok }
    advanceUntilIdle()

    assertTrue(bLoginOk)
    assertEquals(uid1, deviceB.uiState.value.activeUserId)
    assertEquals("User One", deviceB.uiState.value.profile.displayName)
    assertEquals(101.75, deviceB.uiState.value.previewBalanceUsdt, 0.01)
    assertEquals(11400.0, deviceB.uiState.value.lifetimeAddingInr, 0.01)
    assertTrue("life_10000" in deviceB.uiState.value.claimedLifetimeRewards)
    assertTrue(depositHash in deviceB.uiState.value.creditedTxHashes)
    assertEquals(CurrencyType.USDT, deviceB.uiState.value.preferredCurrency)
    assertEquals("Tier S (1 pt = ₹1.20)", deviceB.uiState.value.scoreTier)

    // Scenario 12: Account 2 (+919855556666) is completely isolated with identical starter Task & Reward rules
    deviceB.logout()
    advanceUntilIdle()
    val mobile2 = "+919855556666"
    deviceB.registerAccount(
      fullName = "User Two",
      fullMobile = mobile2,
      password = "UserTwo123",
      confirmPassword = "UserTwo123",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = deviceB.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    val uid2 = deviceB.uiState.value.activeUserId
    assertNotEquals(uid1, uid2)
    assertEquals("User Two", deviceB.uiState.value.profile.displayName)
    assertEquals(1.75, deviceB.uiState.value.previewBalanceUsdt, 0.01)
    assertEquals(0.0, deviceB.uiState.value.lifetimeAddingInr, 0.01)
    assertTrue(deviceB.uiState.value.claimedLifetimeRewards.isEmpty())
    assertEquals(5, deviceB.uiState.value.taskRewards.lifetime.size)
    assertEquals(300.0, deviceB.uiState.value.taskRewards.daily.reward, 0.001)
  }

  @Test
  fun taskRewardsCalculator_enforcesDailyLifetimeAndSpecialThresholds() {
    val zeroState = getTaskRewards(lifetimeTotal = 0.0, dailyTotal = 0.0)
    assertEquals(5, zeroState.lifetime.size)
    assertEquals(listOf(100.0, 150.0, 200.0, 500.0, 1500.0), zeroState.lifetime.map { it.reward })
    assertEquals(listOf(10000.0, 20000.0, 30000.0, 50000.0, 100000.0), zeroState.lifetime.map { it.amount })
    assertEquals(listOf(10000.0, 20000.0, 30000.0, 50000.0, 200000.0), zeroState.lifetime.map { it.unlockAt })
    assertEquals(0f, zeroState.daily.progress, 0.0001f)
    assertFalse(zeroState.daily.unlocked)
    assertFalse(zeroState.special.visible)
    assertFalse(zeroState.special.unlocked)
    assertTrue(zeroState.lifetime.none { it.unlocked })

    val midState = getTaskRewards(
      lifetimeTotal = 100000.0,
      dailyTotal = 25000.0,
      claimedLifetime = setOf("life_10000"),
      claimedDaily = false,
    )
    assertEquals(0.5f, midState.daily.progress, 0.0001f)
    assertFalse(midState.daily.unlocked)
    assertTrue(midState.lifetime.filter { it.amount <= 50000.0 }.all { it.unlocked })
    assertFalse(midState.lifetime.first { it.id == "life_100000" }.unlocked)
    assertTrue(midState.lifetime.first { it.id == "life_10000" }.claimed)
    assertTrue(midState.special.visible)
    assertFalse(midState.special.unlocked)

    val maxState = getTaskRewards(
      lifetimeTotal = 200000.0,
      dailyTotal = 65000.0,
      claimedLifetime = setOf("life_100000"),
      claimedDaily = true,
    )
    assertEquals(1.0f, maxState.daily.progress, 0.0001f)
    assertTrue(maxState.daily.unlocked)
    assertTrue(maxState.daily.claimed)
    assertTrue(maxState.lifetime.all { it.unlocked })
    assertTrue(maxState.lifetime.first { it.id == "life_100000" }.claimed)
    assertTrue(maxState.special.visible)
    assertTrue(maxState.special.unlocked)
    assertTrue(maxState.special.claimed)
    assertEquals(1500.0, maxState.special.reward, 0.001)
  }

  @Test
  fun rewardClaimServiceAndViewModel_validateUnlockClaimAndPreventDuplicates() = runTest {
    val claimService = DefaultRewardClaimService(ioDispatcher = testDispatcher)
    val lockedRes = claimService.claimReward(
      rewardId = "life_10000",
      rewardType = RewardType.LIFETIME,
      lifetimeTotal = 9999.0,
      dailyTotal = 0.0,
      claimedLifetime = emptySet(),
      claimedDaily = false,
    )
    assertTrue(lockedRes is RewardClaimResult.Rejected)

    // ₹1,00,000 lifetime milestone (₹1,500 reward) remains locked until ₹2,00,000 lifetime adding
    val locked1500At150k = claimService.claimReward(
      rewardId = "life_100000",
      rewardType = RewardType.LIFETIME,
      lifetimeTotal = 150000.0,
      dailyTotal = 0.0,
      claimedLifetime = emptySet(),
      claimedDaily = false,
    )
    assertTrue(locked1500At150k is RewardClaimResult.Rejected)

    val unlocked1500At200k = claimService.claimReward(
      rewardId = "life_100000",
      rewardType = RewardType.LIFETIME,
      lifetimeTotal = 200000.0,
      dailyTotal = 0.0,
      claimedLifetime = emptySet(),
      claimedDaily = false,
    )
    assertTrue(unlocked1500At200k is RewardClaimResult.ClaimedPendingSettlement)
    assertEquals(1500.0, (unlocked1500At200k as RewardClaimResult.ClaimedPendingSettlement).rewardAmountInr, 0.001)

    // Verified 100 USDT deposit = ₹11,400 adding volume -> unlocks life_10000 (₹10,000 -> ₹100)
    val fakeUsdtService =
      object : UsdtVerificationService {
        override suspend fun verifyDeposit(
          network: UsdtNetwork,
          expectedAmountUsdt: Double,
          txHash: String,
          alreadyCreditedHashes: Set<String>,
        ): UsdtVerificationResult =
          UsdtVerificationResult.Verified(
            normalizedTxHash = txHash.lowercase(),
            verifiedAmountUsdt = expectedAmountUsdt,
            tokenContract = network.usdtContractAddress,
            recipientAddress = network.walletAddress,
            message = "Verified",
          )
      }

    val vm = PnpPayViewModel(
      usdtVerificationService = fakeUsdtService,
      rewardClaimService = claimService,
      enableCountdownTicker = false,
    )

    // Locked claim rejected before verified adding
    var initialClaimOk = true
    vm.claimTaskReward("life_10000", RewardType.LIFETIME) { ok, _ -> initialClaimOk = ok }
    advanceUntilIdle()
    assertFalse(initialClaimOk)

    // Verified 100 USDT deposit credits ₹11,400 adding volume
    vm.requestUsdtDepositPreview(UsdtNetwork.BSC_BEP20, 100.0, "0x" + "9".repeat(64)) { _, _ -> }
    advanceUntilIdle()
    assertEquals(11400.0, vm.uiState.value.lifetimeAddingInr, 0.01)
    assertTrue(vm.uiState.value.taskRewards.lifetime.first { it.id == "life_10000" }.unlocked)

    // Claim life_10000 succeeds once without altering unauthenticated ₹0.00 balance
    var claimOk = false
    vm.claimTaskReward("life_10000", RewardType.LIFETIME) { ok, _ -> claimOk = ok }
    advanceUntilIdle()
    assertTrue(claimOk)
    assertTrue("life_10000" in vm.uiState.value.claimedLifetimeRewards)
    assertEquals(0.00, vm.uiState.value.previewBalanceInr, 0.01)
    assertEquals(0.00, vm.uiState.value.actualPayableRewardInr, 0.01)

    // Duplicate claim is blocked
    var dupClaimOk = true
    vm.claimTaskReward("life_10000", RewardType.LIFETIME) { ok, _ -> dupClaimOk = ok }
    advanceUntilIdle()
    assertFalse(dupClaimOk)
  }

  @Test
  fun walletUpiPayInAndPayout_validateInputsPersistAndPreserveBalance() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val walletService = DefaultWalletService(ioDispatcher = testDispatcher)
    val vm =
      PnpPayViewModel(
        enableCountdownTicker = false,
        authAccountService = authService,
        walletService = walletService,
      )
    val mobile = "+919866667777"
    vm.registerAccount(
      fullName = "Priya Patel",
      fullMobile = mobile,
      password = "WalletPass9",
      confirmPassword = "WalletPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val uid = vm.uiState.value.activeUserId

    // 1. UPI validation & all 10 existing providers exist
    assertEquals(10, UpiProvider.entries.size)
    assertTrue(isValidUpiId("priya.patel@okicici"))
    assertFalse(isValidUpiId("invalid-upi-without-at"))
    assertFalse(isValidUpiId("bad upi@ybl"))

    // Invalid UPI rejected
    var invalidUpiOk = true
    vm.saveUpiAccount(UpiProvider.PHONEPE, "notvalid") { ok, _ -> invalidUpiOk = ok }
    advanceUntilIdle()
    assertFalse(invalidUpiOk)
    assertTrue(vm.uiState.value.upiAccounts.isEmpty())

    // Save PhonePe and Google Pay UPIs; block exact duplicate
    var saveOk = false
    vm.saveUpiAccount(UpiProvider.PHONEPE, "priya@ybl") { ok, _ -> saveOk = ok }
    advanceUntilIdle()
    assertTrue(saveOk)
    assertEquals(1, vm.uiState.value.upiAccounts.size)

    var dupUpiOk = true
    vm.saveUpiAccount(UpiProvider.PHONEPE, "priya@ybl") { ok, _ -> dupUpiOk = ok }
    advanceUntilIdle()
    assertFalse(dupUpiOk)
    assertEquals(1, vm.uiState.value.upiAccounts.size)

    vm.saveUpiAccount(UpiProvider.GOOGLE_PAY, "priya@okaxis") { _, _ -> }
    advanceUntilIdle()
    assertEquals(2, vm.uiState.value.upiAccounts.size)

    // 2. Pay In rejects < ₹1 and logs >= ₹1 as Pending without inflating ₹200 balance
    var lowPayInOk = true
    vm.submitWalletDeposit(0.5, onRedirectUrl = {}) { ok, _ -> lowPayInOk = ok }
    advanceUntilIdle()
    assertFalse(lowPayInOk)

    var validPayInOk = false
    vm.submitWalletDeposit(500.0, onRedirectUrl = {}) { ok, _ -> validPayInOk = ok }
    advanceUntilIdle()
    assertTrue(validPayInOk)
    assertEquals(200.00, vm.uiState.value.previewBalanceInr, 0.01)
    assertEquals(2, vm.uiState.value.walletTransactions.size)
    assertEquals(WalletTxType.DEPOSIT, vm.uiState.value.walletTransactions.first().type)
    assertEquals(TxStatus.PENDING, vm.uiState.value.walletTransactions.first().status)

    // 3. Payout validates > ₹500 minimum, balance & saved UPI ID, never deducting when backend unconfigured
    val savedId = vm.uiState.value.upiAccounts.first().id
    var lowPayoutOk = true
    var lowPayoutMsg = ""
    vm.submitWalletPayout(500.0, savedId) { ok, msg ->
      lowPayoutOk = ok
      lowPayoutMsg = msg
    }
    advanceUntilIdle()
    assertFalse(lowPayoutOk)
    assertEquals(MINIMUM_WITHDRAWAL_ERROR, lowPayoutMsg)

    var overBalanceOk = true
    vm.submitWalletPayout(999.0, savedId) { ok, _ -> overBalanceOk = ok }
    advanceUntilIdle()
    assertFalse(overBalanceOk)

    var unconfiguredPayoutOk = true
    vm.submitWalletPayout(600.0, savedId) { ok, _ -> unconfiguredPayoutOk = ok }
    advanceUntilIdle()
    assertFalse(unconfiguredPayoutOk)
    assertEquals(200.00, vm.uiState.value.previewBalanceInr, 0.01)
    assertEquals(2, vm.uiState.value.walletTransactions.size)

    // 4. Delete one UPI and verify persistence round-trip in AccountSnapshotSerializer
    val secondId = vm.uiState.value.upiAccounts.last().id
    var delOk = false
    vm.deleteUpiAccount(secondId) { ok, _ -> delOk = ok }
    advanceUntilIdle()
    assertTrue(delOk)
    assertEquals(1, vm.uiState.value.upiAccounts.size)

    val stored = db.getAccountByMobile(mobile)!!
    val encoded =
      AccountSnapshotSerializer.encodeDatabase(
        AccountSnapshotSerializer.AccountDatabasePayload(
          mobileToUserId = mapOf(mobile to uid),
          accounts = mapOf(uid to stored),
        )
      )
    val decodedSnap = AccountSnapshotSerializer.decodeDatabase(encoded)!!.accounts[uid]!!.snapshot
    assertEquals(1, decodedSnap.upiAccounts.size)
    assertEquals("priya@ybl", decodedSnap.upiAccounts.first().upiId)
    assertEquals(2, decodedSnap.walletTransactions.size)
  }

  @Test
  fun usdtNetworks_ethAndTonAddressesMaxLimitAndVerifierParsersWorkCorrectly() = runTest {
    // Verify exact configured wallet addresses & $10-$1,000 bounds
    assertEquals(10.0, MINIMUM_USDT_DEPOSIT, 0.001)
    assertEquals(1000.0, MAXIMUM_USDT_DEPOSIT, 0.001)
    assertEquals("0x8ca383a3c5df3a85aa57849cb96133989ce741ad", UsdtNetwork.BSC_BEP20.walletAddress)
    assertEquals("0x8ca383a3c5df3a85aa57849cb96133989ce741ad", UsdtNetwork.ETH_ERC20.walletAddress)
    assertEquals(
      "UQBGx-7BXTecBqc9w-7-Th_DQTVdv8KFA2KDIeBO7vfRuEBA",
      UsdtNetwork.TON.walletAddress,
    )
    assertEquals("TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25", UsdtNetwork.TRON_TRC20.walletAddress)

    // Verify QR encoding produces distinct valid matrices for ETH and TON
    val ethQr = QrCodeEncoder.encode(UsdtNetwork.ETH_ERC20.walletAddress)
    val tonQr = QrCodeEncoder.encode(UsdtNetwork.TON.walletAddress)
    assertTrue(ethQr.size >= 29)
    assertTrue(tonQr.size >= 29)
    assertTrue(tonQr.get(0, 0))
    assertTrue(tonQr.get(6, 6))
    assertFalse(ethQr.modules.contentEquals(tonQr.modules))

    // Verify TON hash formats (64-hex & 44-char base64) and ETH ERC20 hash validation
    val ethHash = "0x" + "e".repeat(64)
    val tonHexHash = "a".repeat(64)
    val tonB64Hash = "AbCdEfGhIjKlMnOpQrStUvWxYz0123456789+/_-123="
    assertEquals(ethHash, DefaultUsdtVerificationService.normalizeAndValidateTxHash(UsdtNetwork.ETH_ERC20, ethHash))
    assertEquals(tonHexHash, DefaultUsdtVerificationService.normalizeAndValidateTxHash(UsdtNetwork.TON, tonHexHash))
    assertEquals(tonB64Hash, DefaultUsdtVerificationService.normalizeAndValidateTxHash(UsdtNetwork.TON, tonB64Hash))
    assertEquals(null, DefaultUsdtVerificationService.normalizeAndValidateTxHash(UsdtNetwork.TON, "bad-hash"))

    // Verify ETH ERC20 receipt parsing (USDT 6 decimals: 100 USDT = 100_000_000 = 0x5f5e100)
    val ethRecipientPadded = "0x0000000000000000000000008ca383a3c5df3a85aa57849cb96133989ce741ad"
    val validEthJson =
      """
      {
        "jsonrpc":"2.0",
        "id":1,
        "result":{
          "status":"0x1",
          "logs":[
            {
              "address":"0xdac17f958d2ee523a2206206994597c13d831ec7",
              "topics":[
                "0xddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef",
                "0x0000000000000000000000001111111111111111111111111111111111111111",
                "$ethRecipientPadded"
              ],
              "data":"0x0000000000000000000000000000000000000000000000000000000005f5e100"
            }
          ]
        }
      }
      """.trimIndent()
    val ethRes =
      DefaultUsdtVerificationService.parseEvmReceiptResponse(
        responseJson = validEthJson,
        txHash = ethHash,
        expectedAmountUsdt = 100.0,
        network = UsdtNetwork.ETH_ERC20,
      )
    assertTrue(ethRes is UsdtVerificationResult.Verified)
    assertEquals(100.0, (ethRes as UsdtVerificationResult.Verified).verifiedAmountUsdt, 0.0001)

    // Verify service rejects > $1,000
    val service = DefaultUsdtVerificationService(ioDispatcher = testDispatcher)
    val aboveMax =
      service.verifyDeposit(
        network = UsdtNetwork.ETH_ERC20,
        expectedAmountUsdt = 1001.0,
        txHash = ethHash,
        alreadyCreditedHashes = emptySet(),
      )
    assertTrue(aboveMax is UsdtVerificationResult.Rejected)
    assertEquals(MAXIMUM_USDT_DEPOSIT_ERROR, (aboveMax as UsdtVerificationResult.Rejected).reason)
  }

  @Test
  fun viewModel_usdtOrderCreationProofSubmissionReviewAndSnapshotRoundTrip() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val pendingService =
      object : UsdtVerificationService {
        var shouldVerifyOnRecheck = false
        override suspend fun verifyDeposit(
          network: UsdtNetwork,
          expectedAmountUsdt: Double,
          txHash: String,
          alreadyCreditedHashes: Set<String>,
        ): UsdtVerificationResult {
          val normalized = txHash.trim().lowercase()
          return if (shouldVerifyOnRecheck) {
            UsdtVerificationResult.Verified(
              normalizedTxHash = normalized,
              verifiedAmountUsdt = expectedAmountUsdt,
              tokenContract = network.usdtContractAddress,
              recipientAddress = network.walletAddress,
              message = "Verified on-chain",
            )
          } else {
            UsdtVerificationResult.Pending(
              normalizedTxHash = normalized,
              onChainMatched = true,
              message = "Order Under Review",
            )
          }
        }
      }

    val vm =
      PnpPayViewModel(
        usdtVerificationService = pendingService,
        enableCountdownTicker = false,
        authAccountService = authService,
      )
    val mobile = "+919877778888"
    vm.registerAccount(
      fullName = "Arjun Verma",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val uid = vm.uiState.value.activeUserId

    // 1. Order creation enforces $10 - $1,000 range
    var overMaxOk = true
    var overMaxMsg = ""
    vm.createUsdtDepositOrder(UsdtNetwork.TON, 1200.0) { ok, msg, _ ->
      overMaxOk = ok
      overMaxMsg = msg
    }
    assertFalse(overMaxOk)
    assertEquals(MAXIMUM_USDT_DEPOSIT_ERROR, overMaxMsg)

    // 2. Lock 15-min order for 100 USDT on TON
    var createdRecord: UsdtDepositRecord? = null
    vm.createUsdtDepositOrder(UsdtNetwork.TON, 100.0) { ok, _, rec ->
      assertTrue(ok)
      createdRecord = rec
    }
    advanceUntilIdle()
    val order = createdRecord!!
    assertEquals(TxStatus.PENDING, order.status)
    assertTrue(order.isAwaitingPayment)
    assertNotNull(order.paymentExpiresAtEpochMs)

    // 3. Proof submission requires both TXID and screenshot
    var noScreenshotOk = true
    vm.submitUsdtDepositProof(
      orderId = order.id,
      network = UsdtNetwork.TON,
      amountUsdt = 100.0,
      txHash = "a".repeat(64),
      screenshotUri = null,
    ) { ok, _ -> noScreenshotOk = ok }
    assertFalse(noScreenshotOk)

    // 4. Submitting valid TXID + screenshot moves order into 2-hour Order Review (not awaiting payment)
    var submitOk = false
    vm.submitUsdtDepositProof(
      orderId = order.id,
      network = UsdtNetwork.TON,
      amountUsdt = 100.0,
      txHash = "a".repeat(64),
      screenshotUri = "content://media/picker/payment_100.jpg",
    ) { ok, _ -> submitOk = ok }
    advanceUntilIdle()
    assertTrue(submitOk)
    val reviewedOrder = vm.uiState.value.usdtDeposits.first { it.id == order.id }
    assertEquals(TxStatus.PENDING, reviewedOrder.status)
    assertFalse(reviewedOrder.isAwaitingPayment)
    assertEquals("content://media/picker/payment_100.jpg", reviewedOrder.screenshotUri)
    assertNotNull(reviewedOrder.reviewExpiresAtEpochMs)

    // 5. AccountSnapshotSerializer preserves new UsdtDepositRecord fields
    val stored = db.getAccountByMobile(mobile)!!
    val json =
      AccountSnapshotSerializer.encodeDatabase(
        AccountSnapshotSerializer.AccountDatabasePayload(
          mobileToUserId = mapOf(mobile to uid),
          accounts = mapOf(uid to stored),
        )
      )
    val restoredOrder =
      AccountSnapshotSerializer.decodeDatabase(json)!!.accounts[uid]!!.snapshot.usdtDeposits.first { it.id == order.id }
    assertEquals("content://media/picker/payment_100.jpg", restoredOrder.screenshotUri)
    assertFalse(restoredOrder.isAwaitingPayment)
    assertEquals(reviewedOrder.reviewExpiresAtEpochMs, restoredOrder.reviewExpiresAtEpochMs)

    // 6. Re-checking status credits balance once verified
    val beforeBalance = vm.uiState.value.previewBalanceUsdt
    pendingService.shouldVerifyOnRecheck = true
    var recheckOk = false
    vm.recheckUsdtDepositStatus(order.id) { ok, _ -> recheckOk = ok }
    advanceUntilIdle()
    assertTrue(recheckOk)
    assertEquals(beforeBalance + 100.0, vm.uiState.value.previewBalanceUsdt, 0.001)
    assertEquals(TxStatus.SUCCESS, vm.uiState.value.usdtDeposits.first { it.id == order.id }.status)
  }

  @Test
  fun paymentSectionOrdersAndViewModel_receiveOrderAndUpdateDetailsWorkCorrectly() = runTest {
    assertEquals(1, PAYMENT_SECTION_GROUPS.size)
    PAYMENT_SECTION_GROUPS.indices.forEach { tabIdx ->
      val orders = getPaymentSectionOrders(tabIdx)
      assertEquals(ORDER_LIST_COUNT, orders.size)
      assertEquals(ORDER_LIST_COUNT, orders.map { it.amount }.distinct().size)
      orders.forEachIndexed { idx, entry ->
        assertTrue(entry.amount >= ORDER_LIST_MIN_AMOUNT_INR)
        assertTrue(entry.amount <= ORDER_LIST_MAX_AMOUNT_INR)
        assertEquals(getAssignedBankAccountForOrderIndex(idx), entry.assignedBankAccount)
        val expectedCashback = calculateCashbackReward(entry.amount)
        assertEquals(expectedCashback, entry.cashback, 0.001)
        assertEquals(entry.amount + expectedCashback, entry.finalAmount, 0.01)
        assertTrue(entry.quantity in 10..44)
      }
    }

    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    val mobile = "+919800001111"
    vm.registerAccount(
      fullName = "Neha Kapoor",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val uid = vm.uiState.value.activeUserId

    val picked = getPaymentSectionOrders(0).first() // ₹1,000.00 (Order 1 -> Bank Account A)
    var doneMsg = ""
    vm.receivePaymentSectionOrder(picked) { msg -> doneMsg = msg }
    advanceUntilIdle()

    assertTrue(doneMsg.contains("received"))
    val active = vm.uiState.value.activeOrder!!
    assertEquals(picked.amount, active.inrAmount, 0.001)
    assertEquals(picked.cashback, active.rewardAmount, 0.001)
    assertEquals(900, active.expirySecondsRemaining)
    assertEquals(OrderStatus.AWAITING_PAYMENT, active.status)
    assertEquals("4797000100100506", active.payeeAccount)
    assertEquals("Pragesh Anuragi", active.payeeName)
    assertEquals("PUNB0479700", active.ifscCode)
    assertTrue(picked.id in vm.uiState.value.selectedPaymentOrderIds)

    var editMsg = ""
    vm.updateOrderPaymentDetails(
      payeeAccount = "9988776655",
      payeeName = "Merchant Two",
      ifscCode = "hdfc0001234",
      payoutWallet = "PhonePe",
      payoutAccount = "ACCT-9900",
      payoutUpi = "neha@ybl",
    ) { msg -> editMsg = msg }
    advanceUntilIdle()

    // Non-admin user cannot mutate locked bank/payout details on an order
    assertTrue(editMsg.contains("locked", ignoreCase = true) || editMsg.contains("admin", ignoreCase = true))
    val unchanged = vm.uiState.value.activeOrder!!
    assertEquals("4797000100100506", unchanged.payeeAccount)
    assertEquals("Pragesh Anuragi", unchanged.payeeName)
    assertEquals("PUNB0479700", unchanged.ifscCode)
    assertEquals("", unchanged.payoutWallet)
    assertEquals("", unchanged.payoutAccount)
    assertEquals("", unchanged.payoutUpi)

    // Snapshot serializer preserves selectedPaymentOrderIds
    val stored = db.getAccountByMobile(mobile)!!
    val json =
      AccountSnapshotSerializer.encodeDatabase(
        AccountSnapshotSerializer.AccountDatabasePayload(
          mobileToUserId = mapOf(mobile to uid),
          accounts = mapOf(uid to stored),
        )
      )
    val decodedSnap = AccountSnapshotSerializer.decodeDatabase(json)!!.accounts[uid]!!.snapshot
    assertTrue(picked.id in decodedSnap.selectedPaymentOrderIds)
  }

  @Test
  fun depositPointsAndRedemptionFormulas_matchConfiguredRules() {
    // Verified Deposit Points = Verified Deposit Amount * 0.20
    assertEquals(2000.0, calculateDepositPoints(10000.0), 0.001)
    assertEquals(200.0, calculateDepositPoints(1000.0), 0.001)
    assertEquals(20000.0, calculateDepositPoints(100000.0), 0.001)
    assertEquals(0.0, calculateDepositPoints(0.0), 0.001)
    assertEquals(0.0, calculateDepositPoints(-500.0), 0.001)

    // Points Redemption = 100 Points = ₹1 (multiples of 100 only)
    assertEquals(1.0, calculateRedemptionInr(100), 0.001)
    assertEquals(5.0, calculateRedemptionInr(500), 0.001)
    assertEquals(100.0, calculateRedemptionInr(10000), 0.001)
    assertEquals(0.0, calculateRedemptionInr(50), 0.001)
    assertEquals(0.0, calculateRedemptionInr(150), 0.001)
    assertEquals(2400, maxRedeemablePoints(2450.0))
  }

  @Test
  fun legacySnapshotMigration_resetsStatsOnceWithoutWipingCredentialsAvatarUpiOrAuditTx() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )

    val mobile = "+919811122233"
    val reg =
      authService.registerAccount(
        fullName = "Rohan Das",
        rawMobile = mobile,
        password = "LegacyUser9",
        confirmPassword = "LegacyUser9",
        otpCode = null,
        referralCode = "",
      ) as RegisterResult.Success
    val uid = reg.account.userId

    // Simulate pre-migration v0 stored snapshot containing old ₹502.80 stats, 1250 pts, 500 coins, 28 members,
    // plus custom avatarPath, UPI account, and historical financial transaction for audit.
    val legacyTx =
      DemoTransaction(
        id = "tx-audit-legacy-1",
        orderCode = "ORD-AUD1",
        title = "Historical Pay In",
        tab = TransactionTab.RECEIVE,
        currency = CurrencyType.INR,
        amount = 1500.0,
        rewardAmount = 0.0,
        date = "2026-10-10 10:00",
        status = TxStatus.SUCCESS,
        createdAtEpochMs = 1760090400000L,
      )
    val legacySnapshot =
      reg.account.copy(
        statsBaselineVersion = 0,
        profile = UserProfile(userId = uid, displayName = "Rohan Das", avatarPath = "/files/profile_photos/${uid}_avatar_1.jpg"),
        previewRewardInr = 46.80,
        actualPayableRewardInr = 456.00,
        currentScore = 1250.0,
        coins = 500.0,
        redeemedCoins = 120.0,
        totalPurchasesInr = 2500.0,
        teamStats =
          TeamStats(
            totalTeamMembers = 28,
            myTotalCommissions = 456.00,
            levelBCommission = 236.00,
            levelCCommission = 220.00,
          ),
        teamMembers =
          listOf(
            TeamMember(
              id = "m-old",
              name = "Old Member",
              level = "Level B",
              totalDepositInr = 1000.0,
              commissionEarnedInr = 20.0,
              joinedDate = "2026-10-01",
              isActive = true,
            )
          ),
        upiAccounts = listOf(UpiAccount(id = "upi-1", provider = UpiProvider.PHONEPE, upiId = "rohan@ybl")),
        transactions = listOf(legacyTx),
      )
    db.updateSnapshot(legacySnapshot)

    // Login triggers safe one-time migration from baseline v0 -> v2
    val loginRes = authService.loginWithPassword(mobile, "LegacyUser9") as LoginResult.Success
    val migrated = loginRes.account
    assertEquals(CURRENT_STATS_BASELINE_VERSION, migrated.statsBaselineVersion)
    assertEquals(0.0, migrated.previewRewardInr, 0.001)
    assertEquals(0.0, migrated.actualPayableRewardInr, 0.001)
    assertEquals(0.0, migrated.currentScore, 0.001)
    assertEquals(0.0, migrated.redeemedPoints, 0.001)
    assertEquals(0.0, migrated.coins, 0.001)
    assertEquals(0.0, migrated.redeemedCoins, 0.001)
    assertEquals(0.0, migrated.totalPurchasesInr, 0.001)
    assertEquals(0.0, migrated.teamStats.myTotalCommissions, 0.001)
    assertEquals(0, migrated.teamStats.totalTeamMembers)
    assertTrue(migrated.teamMembers.isEmpty())
    assertTrue(migrated.scoreHistory.isEmpty())

    // Credentials, avatar, UPI accounts, and historical financial transactions stay preserved
    assertEquals("/files/profile_photos/${uid}_avatar_1.jpg", migrated.profile.avatarPath)
    assertEquals(1, migrated.upiAccounts.size)
    assertEquals(1, migrated.transactions.size)
    assertEquals("tx-audit-legacy-1", migrated.transactions.first().id)

    // Earn new points after migration, then re-login -> points MUST NOT be re-reset
    val award =
      authService.awardVerifiedDepositPoints(
        userId = uid,
        depositTxId = "dep-post-mig-1",
        verifiedAmountInr = 10000.0,
        referenceCode = "REF10K",
        noteTitle = "Verified Deposit",
      ) as DepositPointsResult.Awarded
    assertEquals(2000.0, award.snapshot.currentScore, 0.001)

    val secondLogin = authService.loginWithPassword(mobile, "LegacyUser9") as LoginResult.Success
    assertEquals(2000.0, secondLogin.account.currentScore, 0.001)
    assertEquals(10000.0, secondLogin.account.totalDepositsInr, 0.001)
  }

  @Test
  fun pointsRedemption_enforcesMultiplesAtomicBalanceCreditAndDuplicateProtection() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    val mobile = "+919822233344"
    vm.registerAccount(
      fullName = "Kavya Nair",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val uid = vm.uiState.value.activeUserId
    // New account starts with 1,000 registration bonus points
    assertEquals(NEW_USER_REGISTRATION_POINTS, vm.uiState.value.currentScore, 0.001)

    // Award 2,000 additional points from verified ₹10,000 deposit (total 3,000 pts)
    authService.awardVerifiedDepositPoints(
      userId = uid,
      depositTxId = "dep-10k",
      verifiedAmountInr = 10000.0,
      referenceCode = "TX10K",
      noteTitle = "Verified ₹10,000 Deposit",
    ) as DepositPointsResult.Awarded
    vm.loginWithPassword(
      fullMobile = mobile,
      password = "StrongPass9",
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    assertEquals(3000.0, vm.uiState.value.currentScore, 0.001)

    // Invalid inputs rejected without changing points or ₹200.00 balance
    var sub100Ok = true
    vm.redeemPoints(50, requestId = "rdm-bad-1") { ok, _ -> sub100Ok = ok }
    advanceUntilIdle()
    assertFalse(sub100Ok)

    var nonMultipleOk = true
    vm.redeemPoints(150, requestId = "rdm-bad-2") { ok, _ -> nonMultipleOk = ok }
    advanceUntilIdle()
    assertFalse(nonMultipleOk)

    var overLimitOk = true
    vm.redeemPoints(3100, requestId = "rdm-bad-3") { ok, _ -> overLimitOk = ok }
    advanceUntilIdle()
    assertFalse(overLimitOk)
    assertEquals(3000.0, vm.uiState.value.currentScore, 0.001)
    assertEquals(200.00, vm.uiState.value.previewBalanceInr, 0.001)

    // Valid redemption: 1,200 pts -> ₹12.00 credited, 1,800 pts left
    var validOk = false
    vm.redeemPoints(1200, requestId = "rdm-valid-1") { ok, _ -> validOk = ok }
    advanceUntilIdle()
    assertTrue(validOk)
    assertEquals(1800.0, vm.uiState.value.currentScore, 0.001)
    assertEquals(1200.0, vm.uiState.value.redeemedPoints, 0.001)
    assertEquals(212.00, vm.uiState.value.previewBalanceInr, 0.001)
    assertEquals(12.00, vm.uiState.value.totalRedemptionsInr, 0.001)
    assertTrue(vm.uiState.value.walletTransactions.any { it.note.contains("1200 pts") && it.status == TxStatus.SUCCESS })
    assertTrue(vm.uiState.value.transactions.any { it.orderCode == "rdm-valid-1" && it.status == TxStatus.SUCCESS })
    assertTrue(vm.uiState.value.scoreHistory.any { it.reference == "rdm-valid-1" && it.isRollOut })

    // Duplicate requestId must be rejected cleanly without double credit
    var dupOk = true
    vm.redeemPoints(800, requestId = "rdm-valid-1") { ok, _ -> dupOk = ok }
    advanceUntilIdle()
    assertFalse(dupOk)
    assertEquals(1800.0, vm.uiState.value.currentScore, 0.001)
    assertEquals(212.00, vm.uiState.value.previewBalanceInr, 0.001)
  }

  @Test
  fun profilePhoto_isolatesPerUserAcrossLogoutAndLogin() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val userA =
      (authService.registerAccount("User A", "+919833300001", "PassUserA9", "PassUserA9", null, "") as RegisterResult.Success).account
    val userB =
      (authService.registerAccount("User B", "+919833300002", "PassUserB9", "PassUserB9", null, "") as RegisterResult.Success).account

    val updatedA = authService.updateUserAvatar(userA.userId, "/files/profile_photos/${userA.userId}_avatar_1.jpg")
    val updatedB = authService.updateUserAvatar(userB.userId, "/files/profile_photos/${userB.userId}_avatar_2.jpg")
    assertEquals("/files/profile_photos/${userA.userId}_avatar_1.jpg", updatedA?.profile?.avatarPath)
    assertEquals("/files/profile_photos/${userB.userId}_avatar_2.jpg", updatedB?.profile?.avatarPath)

    val reloginA = (authService.loginWithPassword("+919833300001", "PassUserA9") as LoginResult.Success).account
    val reloginB = (authService.loginWithPassword("+919833300002", "PassUserB9") as LoginResult.Success).account
    assertEquals("/files/profile_photos/${userA.userId}_avatar_1.jpg", reloginA.profile.avatarPath)
    assertEquals("/files/profile_photos/${userB.userId}_avatar_2.jpg", reloginB.profile.avatarPath)
  }

  @Test
  fun statisticsTrendsAndVolumes_computeLiveFromPostBaselineSuccessTransactionsOnly() {
    val nowMs = 1764144000000L // Fixed test reference timestamp
    val baselineMs = nowMs - 2 * 24 * 60 * 60 * 1000L
    val legacySeededId = LEGACY_SEEDED_TX_IDS.first()

    val txs =
      listOf(
        // Excluded: legacy seeded ID
        DemoTransaction(
          id = legacySeededId,
          orderCode = "LEG1",
          title = "Legacy Seeded",
          tab = TransactionTab.RECEIVE,
          currency = CurrencyType.INR,
          amount = 9999.0,
          rewardAmount = 0.0,
          date = "2026-11-26 10:00",
          status = TxStatus.SUCCESS,
          createdAtEpochMs = nowMs,
        ),
        // Excluded: pre-baseline timestamp
        DemoTransaction(
          id = "tx-pre-baseline",
          orderCode = "PRE1",
          title = "Before Reset",
          tab = TransactionTab.RECEIVE,
          currency = CurrencyType.INR,
          amount = 5000.0,
          rewardAmount = 0.0,
          date = "2026-11-20 10:00",
          status = TxStatus.SUCCESS,
          createdAtEpochMs = baselineMs - 60_000L,
        ),
        // Excluded: PENDING
        DemoTransaction(
          id = "tx-pending",
          orderCode = "PEND1",
          title = "Pending Deposit",
          tab = TransactionTab.RECEIVE,
          currency = CurrencyType.INR,
          amount = 3000.0,
          rewardAmount = 0.0,
          date = "2026-11-26 11:00",
          status = TxStatus.PENDING,
          createdAtEpochMs = nowMs,
        ),
        // Included: Post-baseline SUCCESS INR RECEIVE
        DemoTransaction(
          id = "tx-inr-ok",
          orderCode = "OK1",
          title = "Verified INR Deposit",
          tab = TransactionTab.RECEIVE,
          currency = CurrencyType.INR,
          amount = 1000.0,
          rewardAmount = 0.0,
          date = "2026-11-26 12:00",
          status = TxStatus.SUCCESS,
          createdAtEpochMs = nowMs,
        ),
        // Included: Post-baseline SUCCESS USDT RECEIVE (10 USDT = ₹1,140)
        DemoTransaction(
          id = "tx-usdt-ok",
          orderCode = "OK2",
          title = "Verified USDT Deposit",
          tab = TransactionTab.RECEIVE,
          currency = CurrencyType.USDT,
          amount = 10.0,
          rewardAmount = 0.0,
          date = "2026-11-26 12:15",
          status = TxStatus.SUCCESS,
          createdAtEpochMs = nowMs,
        ),
        // Included: Post-baseline SUCCESS INR PURCHASE
        DemoTransaction(
          id = "tx-buy-ok",
          orderCode = "BUY1",
          title = "Verified Order",
          tab = TransactionTab.PURCHASE,
          currency = CurrencyType.INR,
          amount = 450.0,
          rewardAmount = 23.4,
          date = "2026-11-26 12:30",
          status = TxStatus.SUCCESS,
          createdAtEpochMs = nowMs,
        ),
      )

    assertEquals(2140.0, computeReceiveVolumeInr(txs, baselineMs), 0.01)
    assertEquals(450.0, computePurchaseVolumeInr(txs, baselineMs), 0.01)

    val sevenDay = buildStatisticsTrendSeries(txs, baselineMs, monthly = false, nowEpochMs = nowMs)
    assertEquals(7, sevenDay.labels.size)
    assertEquals(7, sevenDay.values.size)
    assertEquals(2590f, sevenDay.values.last(), 0.5f)
    assertTrue(sevenDay.values.dropLast(1).all { it == 0f })

    val sixMonth = buildStatisticsTrendSeries(txs, baselineMs, monthly = true, nowEpochMs = nowMs)
    assertEquals(6, sixMonth.labels.size)
    assertEquals(6, sixMonth.values.size)
    assertEquals(2590f, sixMonth.values.last(), 0.5f)
  }

  @Test
  fun newUserRegistration_grants1000PointsOnceAndPersistsAcrossRelogin() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    val mobile = "+919899900011"
    vm.registerAccount(
      fullName = "Aarav Mehta",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    assertTrue(vm.uiState.value.isAuthenticated)
    assertTrue(vm.uiState.value.registrationBonusAwarded)
    assertEquals(1000.0, vm.uiState.value.currentScore, 0.001)
    assertTrue(
      vm.uiState.value.scoreHistory.any {
        it.pointsDelta == 1000.0 && it.title.contains("Registration", ignoreCase = true)
      }
    )

    // Logout & login again -> still 1000 points, never double-credited
    vm.logout()
    advanceUntilIdle()
    vm.loginWithPassword(
      fullMobile = mobile,
      password = "StrongPass9",
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    assertEquals(1000.0, vm.uiState.value.currentScore, 0.001)
    assertEquals(1, vm.uiState.value.scoreHistory.count { it.pointsDelta == 1000.0 })
  }

  @Test
  fun buyOrderCoinsAndRefund_award20PercentOnVerifiedAndReverseOrRefundOnFailed() = runTest {
    assertEquals(200.0, calculatePurchaseCoins(1000.0), 0.001)
    assertEquals(0.0, calculatePurchaseCoins(0.0), 0.001)
    assertEquals(2.0, calculateCoinRedemptionInr(100), 0.001)

    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    val mobile = "+919899900022"
    vm.registerAccount(
      fullName = "Sneha Roy",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    // 1. Verified Buy Order (₹1,000) awards 200 Coins (20%) & preserves Points at 1,000
    var okCompleted = false
    vm.recordVerifiedBuyOrder(
      totalPriceInr = 1000.0,
      status = BuyOrderStatus.COMPLETED,
      paymentCode = "PAY-771001",
      orderCode = "BUY-1001",
      deductedFromWallet = true,
    ) { ok, _, _ -> okCompleted = ok }
    advanceUntilIdle()
    assertTrue(okCompleted)
    assertEquals(200.0, vm.uiState.value.coins, 0.001)
    assertEquals(1000.0, vm.uiState.value.currentScore, 0.001)

    // Duplicate award for same BUY-1001 blocked
    val dupCoinRes =
      authService.awardVerifiedPurchaseCoins(
        userId = vm.uiState.value.activeUserId,
        orderCode = "BUY-1001",
        verifiedPurchaseInr = 1000.0,
      )
    assertTrue(dupCoinRes is PurchaseCoinsResult.AlreadyAwarded)

    // 2. Failed Buy Order awards 0 Coins and does not charge wallet
    vm.recordVerifiedBuyOrder(
      totalPriceInr = 500.0,
      status = BuyOrderStatus.FAILED,
      paymentCode = "PAY-771002",
      orderCode = "BUY-1002",
    )
    advanceUntilIdle()
    assertEquals(200.0, vm.uiState.value.coins, 0.001)

    // 3. Refunding BUY-1001 reverses 200 Coins and refunds deducted ₹1,000 automatically
    val balBeforeRefund = vm.uiState.value.previewBalanceInr
    var refundOk = false
    vm.refundBuyOrder("BUY-1001", "Order Cancelled") { ok, _ -> refundOk = ok }
    advanceUntilIdle()
    assertTrue(refundOk)
    assertEquals(0.0, vm.uiState.value.coins, 0.001)
    assertEquals(balBeforeRefund + 1000.0, vm.uiState.value.previewBalanceInr, 0.01)

    // Second refund for same order is blocked cleanly
    var secondRefundOk = true
    vm.refundBuyOrder("BUY-1001", "Duplicate") { ok, _ -> secondRefundOk = ok }
    advanceUntilIdle()
    assertFalse(secondRefundOk)
  }

  @Test
  fun coinRedemption_redeemsAt2PercentSeparatelyFromPointsAndPersists() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    val mobile = "+919899900033"
    vm.registerAccount(
      fullName = "Vikram Sen",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    // Verified ₹1,000 purchase awards 200 Coins; Points remain 1,000
    vm.recordVerifiedBuyOrder(
      totalPriceInr = 1000.0,
      status = BuyOrderStatus.SUCCESS,
      paymentCode = "PAY-881001",
      orderCode = "BUY-2001",
    )
    advanceUntilIdle()
    assertEquals(200.0, vm.uiState.value.coins, 0.001)
    assertEquals(1000.0, vm.uiState.value.currentScore, 0.001)

    // Redeem 100 Coins at 2% -> +₹2.00 INR; Points remain untouched at 1,000
    var coinRedeemOk = false
    vm.redeemCoins(100, requestId = "crdm-1") { ok, _ -> coinRedeemOk = ok }
    advanceUntilIdle()
    assertTrue(coinRedeemOk)
    assertEquals(100.0, vm.uiState.value.coins, 0.001)
    assertEquals(100.0, vm.uiState.value.redeemedCoins, 0.001)
    assertEquals(1000.0, vm.uiState.value.currentScore, 0.001)
    assertEquals(202.00, vm.uiState.value.previewBalanceInr, 0.01)

    // Duplicate coin redemption request blocked
    var dupCoinRedeemOk = true
    vm.redeemCoins(50, requestId = "crdm-1") { ok, _ -> dupCoinRedeemOk = ok }
    advanceUntilIdle()
    assertFalse(dupCoinRedeemOk)
    assertEquals(202.00, vm.uiState.value.previewBalanceInr, 0.01)

    // Verify persistence across logout/login
    vm.logout()
    advanceUntilIdle()
    vm.loginWithPassword(
      fullMobile = mobile,
      password = "StrongPass9",
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    assertEquals(100.0, vm.uiState.value.coins, 0.001)
    assertEquals(100.0, vm.uiState.value.redeemedCoins, 0.001)
    assertEquals(202.00, vm.uiState.value.previewBalanceInr, 0.01)
  }

  @Test
  fun teamReset_authorizesOwnerOnlyAndRejectsUserAndAdmin() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val mobile = "+919899900044"
    val reg =
      (authService.registerAccount("Owner Check", mobile, "StrongPass9", "StrongPass9", null, "") as RegisterResult.Success).account
    val uid = reg.userId

    val populatedUser =
      reg.copy(
        role = AccountRole.USER,
        teamStats = TeamStats(myTotalCommissions = 500.0, totalTeamMembers = 4, levelBCommission = 300.0, levelCCommission = 200.0),
        teamMembers =
          listOf(
            TeamMember("tm-1", "Member One", "Level B", 15000.0, 300.0, "2026-11-26", true)
          ),
      )
    db.updateSnapshot(populatedUser)

    // Standard USER cannot reset Team data
    val userAttempt = authService.resetTeamData(uid)
    assertTrue(userAttempt is TeamResetResult.Unauthorized)
    assertEquals(4, db.getAccountByUserId(uid)!!.snapshot.teamStats.totalTeamMembers)

    // ADMIN cannot reset Team data either
    db.updateSnapshot(populatedUser.copy(role = AccountRole.ADMIN))
    val adminAttempt = authService.resetTeamData(uid)
    assertTrue(adminAttempt is TeamResetResult.Unauthorized)
    assertEquals(4, db.getAccountByUserId(uid)!!.snapshot.teamStats.totalTeamMembers)

    // OWNER resets Team commissions & members to zero/empty
    db.updateSnapshot(populatedUser.copy(role = AccountRole.OWNER))
    val ownerAttempt = authService.resetTeamData(uid)
    assertTrue(ownerAttempt is TeamResetResult.Success)
    val cleared = (ownerAttempt as TeamResetResult.Success).snapshot
    assertEquals(0, cleared.teamStats.totalTeamMembers)
    assertEquals(0.0, cleared.teamStats.myTotalCommissions, 0.001)
    assertTrue(cleared.teamMembers.isEmpty())
  }

  @Test
  fun withdrawalValidation_enforcesAbove500RuleReserveDuplicateBlockAndAutoRefundOnFailure() = runTest {
    assertFalse(isValidWithdrawalAmount(0.0))
    assertFalse(isValidWithdrawalAmount(499.99))
    assertFalse(isValidWithdrawalAmount(500.0))
    assertTrue(isValidWithdrawalAmount(500.01))
    assertTrue(isValidWithdrawalAmount(501.0))

    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    var failPayout = false
    val fakeConfiguredWallet =
      object : WalletService {
        override val isBackendConfigured: Boolean = true
        override suspend fun fetchWallet(userId: String) = WalletLoadResult.Loaded(null, null, null, "ok")
        override suspend fun saveUpiAccount(
          userId: String,
          provider: UpiProvider,
          upiId: String,
          existingAccounts: List<UpiAccount>,
        ) = WalletUpiMutationResult.Saved(UpiAccount("upi-w1", provider, upiId), "Saved")

        override suspend fun verifyUpiAccount(
          userId: String,
          upiAccount: UpiAccount,
        ) = WalletUpiMutationResult.Saved(
          upiAccount.copy(
            isVerified = true,
            isEnabled = true,
            verifiedAtEpochMs = System.currentTimeMillis(),
            verificationExpiresAtEpochMs = System.currentTimeMillis() + 86_400_000L,
            verificationProvider = "NPCI Test Verifier",
            verificationMessage = "UPI verified successfully",
          ),
          "UPI verified successfully",
        )

        override suspend fun setUpiAccountEnabled(
          userId: String,
          upiAccountId: String,
          enabled: Boolean,
        ) = WalletUpiMutationResult.Saved(
          UpiAccount(upiAccountId, UpiProvider.PHONEPE, "riya@ybl", isEnabled = enabled),
          if (enabled) "Enabled" else "Disabled",
        )

        override suspend fun deleteUpiAccount(userId: String, upiAccountId: String) =
          WalletUpiMutationResult.Deleted(upiAccountId, "Deleted")

        override suspend fun initiateDeposit(userId: String, amountInr: Double) =
          WalletDepositResult.Rejected("Not used")

        override suspend fun verifyDepositStatus(userId: String, transactionId: String) =
          WalletDepositVerifyResult.Pending("Pending")

        override suspend fun submitPayout(
          userId: String,
          amountInr: Double,
          upiAccount: UpiAccount,
          availableBalanceInr: Double,
          requestId: String,
          allowInclusive500: Boolean,
        ): WalletPayoutResult =
          if (failPayout) {
            WalletPayoutResult.Rejected("Bank gateway timeout")
          } else {
            WalletPayoutResult.Submitted(
              transaction =
                WalletTransactionRecord(
                  id = "wtx-$requestId",
                  type = WalletTxType.PAYOUT,
                  amount = amountInr,
                  status = TxStatus.PENDING,
                  createdAt = "2026-11-26 22:00",
                ),
              message = "Payout submitted",
            )
          }
      }

    val vm =
      PnpPayViewModel(
        enableCountdownTicker = false,
        authAccountService = authService,
        walletService = fakeConfiguredWallet,
      )
    val mobile = "+919899900055"
    vm.registerAccount(
      fullName = "Riya Kapoor",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    vm.saveUpiAccount(UpiProvider.PHONEPE, "riya@ybl") { _, _ -> }
    advanceUntilIdle()
    val upiId = vm.uiState.value.upiAccounts.first().id

    // Fund balance via verified ₹100,000 deposit points -> 20,000 pts + redeem 20,000 pts (+₹200 -> ₹400),
    // and top up via ₹100,000 more -> ₹2,400 total
    val uid = vm.uiState.value.activeUserId
    authService.awardVerifiedDepositPoints(uid, "dep-w1", 500000.0, "DEP-W1", "Verified Deposit")
    vm.loginWithPassword(mobile, "StrongPass9", vm.uiState.value.loginPuzzle.answer.toString()) { _, _ -> }
    advanceUntilIdle()
    vm.redeemPoints(100000, requestId = "rdm-w1") { _, _ -> } // +₹1,000 -> ₹1,200.00 balance
    advanceUntilIdle()
    assertEquals(1200.00, vm.uiState.value.previewBalanceInr, 0.01)

    // <= ₹500 rejected
    var ok500 = true
    var msg500 = ""
    vm.submitWalletPayout(500.0, upiId, requestId = "wdr-500") { ok, msg ->
      ok500 = ok
      msg500 = msg
    }
    advanceUntilIdle()
    assertFalse(ok500)
    assertEquals(MINIMUM_WITHDRAWAL_ERROR, msg500)

    // Unverified UPI is rejected before verification
    var okUnverified = true
    var msgUnverified = ""
    vm.submitWalletPayout(600.0, upiId, requestId = "wdr-unverified") { ok, msg ->
      okUnverified = ok
      msgUnverified = msg
    }
    advanceUntilIdle()
    assertFalse(okUnverified)
    assertTrue(
      msgUnverified.contains("verified", ignoreCase = true) ||
        msgUnverified.contains("verify", ignoreCase = true)
    )

    // Verify UPI and then disable it -> disabled UPI rejected
    var verifiedOk = false
    vm.verifyUpiAccount(upiId) { ok, _ -> verifiedOk = ok }
    advanceUntilIdle()
    assertTrue(verifiedOk)

    vm.toggleUpiAccountEnabled(upiId, false) { _, _ -> }
    advanceUntilIdle()
    var okDisabled = true
    var msgDisabled = ""
    vm.submitWalletPayout(600.0, upiId, requestId = "wdr-disabled") { ok, msg ->
      okDisabled = ok
      msgDisabled = msg
    }
    advanceUntilIdle()
    assertFalse(okDisabled)
    assertTrue(msgDisabled.contains("disabled", ignoreCase = true))

    // Re-enable verified UPI -> > ₹500 (₹600) succeeds & reserves/deducts ₹600 -> ₹600.00 remaining
    vm.toggleUpiAccountEnabled(upiId, true) { _, _ -> }
    advanceUntilIdle()
    var ok600 = false
    vm.submitWalletPayout(600.0, upiId, requestId = "wdr-600") { ok, _ -> ok600 = ok }
    advanceUntilIdle()
    assertTrue(ok600)
    assertEquals(600.00, vm.uiState.value.previewBalanceInr, 0.01)

    // Duplicate requestId blocked
    var dupWithdrawOk = true
    vm.submitWalletPayout(501.0, upiId, requestId = "wdr-600") { ok, _ -> dupWithdrawOk = ok }
    advanceUntilIdle()
    assertFalse(dupWithdrawOk)
    assertEquals(600.00, vm.uiState.value.previewBalanceInr, 0.01)

    // Backend rejection auto-refunds deducted ₹550 back to ₹600.00
    failPayout = true
    var failOk = true
    var failMsg = ""
    vm.submitWalletPayout(550.0, upiId, requestId = "wdr-fail-550") { ok, msg ->
      failOk = ok
      failMsg = msg
    }
    advanceUntilIdle()
    assertFalse(failOk)
    assertTrue(failMsg.contains("refunded", ignoreCase = true))
    assertEquals(600.00, vm.uiState.value.previewBalanceInr, 0.01)
  }

  @Test
  fun orderHistoryAndRecentTransactions_includeNoScreenshotAndExcludeCashbackRecords() {
    val nowMs = 1764170000000L
    val orders =
      listOf(
        DemoOrder(
          orderCode = "ORD-NO-SS",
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
          isCashbackOrder = false,
          createdAtEpochMs = nowMs,
        ),
        DemoOrder(
          orderCode = "RCV-REV",
          inrAmount = 2000.0,
          rewardAmount = 104.0,
          expirySecondsRemaining = 0,
          instructions = "Review",
          payeeAccount = "ACC2",
          payeeName = "Desk",
          ifscCode = "PNPP001",
          paymentType = "Payout Verification",
          payoutWallet = "PhonePe",
          payoutAccount = "A1",
          payoutUpi = "u@ybl",
          status = OrderStatus.PENDING_REVIEW,
          voucherUri = "content://picker/proof.jpg",
          hasSampleVoucher = true,
          createdAt = "2026-11-26 20:50",
          isCashbackOrder = false,
          createdAtEpochMs = nowMs - 1000,
        ),
        DemoOrder(
          orderCode = "CBK-HIDE-ME",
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
          createdAt = "2026-11-26 20:00",
          isCashbackOrder = true,
          createdAtEpochMs = nowMs - 2000,
        ),
      )

    val transactions =
      listOf(
        DemoTransaction(
          id = "tx-cbk",
          orderCode = "CBK-TX-1",
          title = "Cashback Reward Entry",
          tab = TransactionTab.RECEIVE,
          currency = CurrencyType.INR,
          amount = 200.0,
          rewardAmount = 10.4,
          date = "2026-11-26 19:00",
          status = TxStatus.SUCCESS,
          isCashbackOrder = true,
          createdAtEpochMs = nowMs - 3000,
        ),
        DemoTransaction(
          id = "tx-fail",
          orderCode = "ORD-FAIL-1",
          title = "Failed Purchase",
          tab = TransactionTab.PURCHASE,
          currency = CurrencyType.INR,
          amount = 1500.0,
          rewardAmount = 0.0,
          date = "2026-11-26 18:20",
          status = TxStatus.FAILED,
          createdAtEpochMs = nowMs - 4000,
        ),
      )

    val entries = buildOrderHistoryEntries(orders, transactions, emptyList(), emptyList())
    assertTrue(entries.none { it.orderCode.startsWith("CBK-") })
    val noSs = entries.first { it.orderCode == "ORD-NO-SS" }
    assertEquals(OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT, noSs.badgeStatus)
    assertEquals(OrderHistoryTab.PURCHASE, noSs.tab)
    assertFalse(noSs.hasScreenshot)

    val rev = entries.first { it.orderCode == "RCV-REV" }
    assertEquals(OrderHistoryBadgeStatus.UNDER_REVIEW, rev.badgeStatus)
    assertEquals(OrderHistoryTab.RECEIVED, rev.tab)

    val fail = entries.first { it.orderCode == "ORD-FAIL-1" }
    assertEquals(OrderHistoryBadgeStatus.FAILED, fail.badgeStatus)

    // Home Recent Transactions helper excludes Cashback records
    val homeVisibleTxs = transactions.filterNot(::isCashbackTransactionRecord)
    assertEquals(1, homeVisibleTxs.size)
    assertEquals("ORD-FAIL-1", homeVisibleTxs.first().orderCode)
  }

  @Test
  fun premiumWithdrawal_enforcesInrAutoManualUsdtRules_andNeverGatesOwnDepositedFunds() = runTest {
    // 1. First Deposit Bonus eligibility: ₹2,500 qualifying deposit -> ₹200 bonus
    assertFalse(isFirstDepositBonusEligible(2499.99))
    assertEquals(0.0, computeQualifyingFirstDepositBonus(2499.99), 0.001)
    assertTrue(isFirstDepositBonusEligible(2500.0))
    assertEquals(200.0, computeQualifyingFirstDepositBonus(2500.0), 0.001)

    // 2. Validator enforces mode-specific minimums/maximums & wallet addresses
    assertTrue(
      validateWithdrawalRequest(
        mode = WithdrawalMethodOption.INR_AUTO,
        amount = 999.0,
        destination = "user@ybl",
        usdtNetwork = UsdtNetwork.TRON_TRC20,
        availableBalanceInr = 5000.0,
        eligibleVerifiedCashbackInr = 5000.0,
      ) is WithdrawalValidationResult.Invalid
    )
    assertTrue(
      validateWithdrawalRequest(
        mode = WithdrawalMethodOption.INR_AUTO,
        amount = 1000.0,
        destination = "user@ybl",
        usdtNetwork = UsdtNetwork.TRON_TRC20,
        availableBalanceInr = 5000.0,
        eligibleVerifiedCashbackInr = 500.0,
      ) is WithdrawalValidationResult.Invalid
    )
    assertTrue(
      validateWithdrawalRequest(
        mode = WithdrawalMethodOption.INR_MANUAL,
        amount = 499.0,
        destination = "user@ybl",
        usdtNetwork = UsdtNetwork.TRON_TRC20,
        availableBalanceInr = 5000.0,
        eligibleVerifiedCashbackInr = 0.0,
      ) is WithdrawalValidationResult.Invalid
    )
    assertTrue(
      validateWithdrawalRequest(
        mode = WithdrawalMethodOption.INR_MANUAL,
        amount = 500.0,
        destination = "user@ybl",
        usdtNetwork = UsdtNetwork.TRON_TRC20,
        availableBalanceInr = 500.0,
        eligibleVerifiedCashbackInr = 0.0,
      ) is WithdrawalValidationResult.Valid
    )
    assertTrue(
      validateWithdrawalRequest(
        mode = WithdrawalMethodOption.USDT_AUTO,
        amount = 9.9,
        destination = "TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25",
        usdtNetwork = UsdtNetwork.TRON_TRC20,
        availableBalanceInr = 200000.0,
        eligibleVerifiedCashbackInr = 0.0,
      ) is WithdrawalValidationResult.Invalid
    )
    assertTrue(
      validateWithdrawalRequest(
        mode = WithdrawalMethodOption.USDT_AUTO,
        amount = 1001.0,
        destination = "TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25",
        usdtNetwork = UsdtNetwork.TRON_TRC20,
        availableBalanceInr = 200000.0,
        eligibleVerifiedCashbackInr = 0.0,
      ) is WithdrawalValidationResult.Invalid
    )
    assertTrue(
      validateWithdrawalRequest(
        mode = WithdrawalMethodOption.USDT_MANUAL,
        amount = 29.0,
        destination = "TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25",
        usdtNetwork = UsdtNetwork.TRON_TRC20,
        availableBalanceInr = 200000.0,
        eligibleVerifiedCashbackInr = 0.0,
      ) is WithdrawalValidationResult.Invalid
    )
    assertTrue(
      validateWithdrawalRequest(
        mode = WithdrawalMethodOption.USDT_MANUAL,
        amount = 30.0,
        destination = "",
        usdtNetwork = UsdtNetwork.TRON_TRC20,
        availableBalanceInr = 200000.0,
        eligibleVerifiedCashbackInr = 0.0,
      ) is WithdrawalValidationResult.Invalid
    )
    assertTrue(isValidUsdtWithdrawalAddress("TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25", UsdtNetwork.TRON_TRC20))
    assertTrue(isValidUsdtWithdrawalAddress("0x8ca383a3c5df3a85aa57849cb96133989ce741ad", UsdtNetwork.BSC_BEP20))
    assertFalse(isValidUsdtWithdrawalAddress("0x8ca383a3c5df3a85aa57849cb96133989ce741ad", UsdtNetwork.TRON_TRC20))

    // 3. ViewModel processing: configured backend processes INR Manual (no extra deposit required),
    // processes verified cashback in INR Auto, and persists WithdrawalRecord across serializer round-trip
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val fakeWalletService =
      object : WalletService {
        override val isBackendConfigured: Boolean = true
        override suspend fun fetchWallet(userId: String) = WalletLoadResult.Loaded(null, null, null, "ok")
        override suspend fun saveUpiAccount(
          userId: String,
          provider: UpiProvider,
          upiId: String,
          existingAccounts: List<UpiAccount>,
        ) = WalletUpiMutationResult.Saved(UpiAccount("upi-p1", provider, upiId), "Saved")
        override suspend fun verifyUpiAccount(
          userId: String,
          upiAccount: UpiAccount,
        ) = WalletUpiMutationResult.Saved(
          upiAccount.copy(
            isVerified = true,
            isEnabled = true,
            verifiedAtEpochMs = System.currentTimeMillis(),
            verificationExpiresAtEpochMs = System.currentTimeMillis() + 86_400_000L,
            verificationProvider = "NPCI Test Verifier",
            verificationMessage = "UPI verified",
          ),
          "UPI verified",
        )
        override suspend fun deleteUpiAccount(userId: String, upiAccountId: String) =
          WalletUpiMutationResult.Deleted(upiAccountId, "Deleted")
        override suspend fun initiateDeposit(userId: String, amountInr: Double) =
          WalletDepositResult.Rejected("Not used")
        override suspend fun verifyDepositStatus(userId: String, transactionId: String) =
          WalletDepositVerifyResult.Pending("Pending")
        override suspend fun submitPayout(
          userId: String,
          amountInr: Double,
          upiAccount: UpiAccount,
          availableBalanceInr: Double,
          requestId: String,
          allowInclusive500: Boolean,
        ) =
          WalletPayoutResult.Submitted(
            transaction =
              WalletTransactionRecord(
                id = "pwtx-$requestId",
                type = WalletTxType.PAYOUT,
                amount = amountInr,
                status = TxStatus.PENDING,
                createdAt = "2026-11-27 01:15",
              ),
            message = "Submitted to payout gateway",
          )
      }

    val vm =
      PnpPayViewModel(
        enableCountdownTicker = false,
        authAccountService = authService,
        walletService = fakeWalletService,
      )
    val mobile = "+919822211100"
    vm.registerAccount(
      fullName = "Karan Verma",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    // Save & verify Karan's UPI handle before INR withdrawals
    vm.saveUpiAccount(UpiProvider.PHONEPE, "karan@ybl") { _, _ -> }
    advanceUntilIdle()
    val karanUpiId = vm.uiState.value.upiAccounts.first().id

    // Seed verified balance + verified cashback (even with totalDepositsInr == 0.0, INR Manual works!)
    val uid = vm.uiState.value.activeUserId
    val existing = db.getAccountByUserId(uid)!!
    authService.saveAccountSnapshot(
      existing.snapshot.copy(
        previewBalanceInr = 8000.0,
        previewBalanceUsdt = convertInrToUsdt(8000.0),
        actualPayableRewardInr = 1200.0,
        totalDepositsInr = 0.0,
      )
    )
    vm.loginWithPassword(mobile, "StrongPass9", vm.uiState.value.loginPuzzle.answer.toString()) { _, _ -> }
    advanceUntilIdle()

    // Unverified destination is rejected
    var unverifiedOk = true
    vm.submitPremiumWithdrawalRequest(
      mode = WithdrawalMethodOption.INR_MANUAL,
      amount = 500.0,
      destination = "karan@ybl",
      requestId = "pwdr-unverified-500",
    ) { ok, _ -> unverifiedOk = ok }
    advanceUntilIdle()
    assertFalse(unverifiedOk)

    // Verify UPI, then Manual ₹500 succeeds with 0 qualifying bonus and zero extra deposit required
    vm.verifyUpiAccount(karanUpiId) { _, _ -> }
    advanceUntilIdle()

    var manualOk = false
    vm.submitPremiumWithdrawalRequest(
      mode = WithdrawalMethodOption.INR_MANUAL,
      amount = 500.0,
      destination = "karan@ybl",
      requestId = "pwdr-manual-500",
    ) { ok, _ -> manualOk = ok }
    advanceUntilIdle()
    assertTrue(manualOk)
    assertEquals(7500.0, vm.uiState.value.previewBalanceInr, 0.01)

    // Automatic ₹1,000 processes eligible verified cashback (1200 -> 200 remaining)
    var autoOk = false
    vm.submitPremiumWithdrawalRequest(
      mode = WithdrawalMethodOption.INR_AUTO,
      amount = 1000.0,
      destination = "karan@ybl",
      requestId = "pwdr-auto-1000",
    ) { ok, _ -> autoOk = ok }
    advanceUntilIdle()
    assertTrue(autoOk)
    assertEquals(200.0, vm.uiState.value.actualPayableRewardInr, 0.01)
    assertEquals(6500.0, vm.uiState.value.previewBalanceInr, 0.01)
    assertEquals(WithdrawalStatusStage.PROCESSING, vm.uiState.value.withdrawalRequests.first().status)

    // Serializer preserves withdrawalRequests round-trip
    val saved = db.getAccountByUserId(uid)!!.snapshot
    val encoded = AccountSnapshotSerializer.encodeSnapshot(saved)
    val decoded = AccountSnapshotSerializer.decodeSnapshot(encoded)!!
    assertEquals(2, decoded.withdrawalRequests.size)
    assertEquals("pwdr-auto-1000", decoded.withdrawalRequests.first().requestId)
  }

  @Test
  fun blueWhiteThemeAndStatusColors_preserveBlueThemeAndGreenRedOrangeStatuses() {
    assertEquals(androidx.compose.ui.graphics.Color.White, PnpBackground)
    assertEquals(androidx.compose.ui.graphics.Color.White, TurqBackground)

    // Primary headers & buttons use Blue (blue channel dominates red & green)
    assertTrue(PnpGreen.blue > PnpGreen.red && PnpGreen.blue > PnpGreen.green)
    assertTrue(TurqPrimary.blue > TurqPrimary.red && TurqPrimary.blue > TurqPrimary.green)
    assertTrue(TurqHeaderStart.blue > TurqHeaderStart.red && TurqHeaderStart.blue > TurqHeaderStart.green)
    assertTrue(TurqHeaderEnd.blue > TurqHeaderEnd.red && TurqHeaderEnd.blue > TurqHeaderEnd.green)

    // Status colors: SUCCESS = GREEN, FAILED = RED, PENDING = ORANGE
    assertEquals(androidx.compose.ui.graphics.Color(0xFF16A34A), PnpSuccess)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF16A34A), TurqSuccess)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFDC2626), PnpError)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFEA580C), PnpPending)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFEA580C), TurqPending)
  }

  @Test
  fun usdtDepositOrder_createsExactEnteredAmountWith15mWindowAndDuplicateGuard() = runTest {
    var clockMs = 1_732_700_000_000L
    val vm = PnpPayViewModel(enableCountdownTicker = false, nowMillis = { clockMs })

    var createdOrder: UsdtDepositRecord? = null
    var createOk = false
    vm.createUsdtDepositOrder(UsdtNetwork.TRON_TRC20, 500.0) { ok, _, order ->
      createOk = ok
      createdOrder = order
    }
    assertTrue(createOk)
    assertNotNull(createdOrder)
    assertEquals(500.0, createdOrder!!.requestedAmountUsdt, 0.001)
    assertEquals(UsdtNetwork.TRON_TRC20, createdOrder!!.network)
    assertTrue(createdOrder!!.isAwaitingPayment)
    assertEquals(clockMs, createdOrder!!.createdAtEpochMs)
    assertEquals(clockMs + 900_000L, createdOrder!!.paymentExpiresAtEpochMs)
    assertEquals(createdOrder!!.id, vm.uiState.value.selectedUsdtDepositId)

    // Duplicate rapid tap within 2s does not duplicate order
    clockMs += 1_000L
    var secondOrder: UsdtDepositRecord? = null
    vm.createUsdtDepositOrder(UsdtNetwork.TRON_TRC20, 500.0) { _, _, order ->
      secondOrder = order
    }
    assertEquals(1, vm.uiState.value.usdtDeposits.size)
    assertEquals(createdOrder!!.id, secondOrder?.id)

    // Decimal custom amount is preserved accurately
    clockMs += 5_000L
    var decimalOrder: UsdtDepositRecord? = null
    vm.createUsdtDepositOrder(UsdtNetwork.BSC_BEP20, 12.50) { _, _, order ->
      decimalOrder = order
    }
    assertEquals(12.50, decimalOrder?.requestedAmountUsdt ?: 0.0, 0.001)
    assertEquals(2, vm.uiState.value.usdtDeposits.size)
  }

  @Test
  fun usdtDepositOrder_blocksAmountAndNetworkEditsAndDuplicateTxId() = runTest {
    var clockMs = 1_732_700_100_000L
    val pendingReviewService =
      object : UsdtVerificationService {
        override suspend fun verifyDeposit(
          network: UsdtNetwork,
          expectedAmountUsdt: Double,
          txHash: String,
          alreadyCreditedHashes: Set<String>,
        ): UsdtVerificationResult =
          UsdtVerificationResult.Pending(
            normalizedTxHash = txHash.trim().lowercase(),
            onChainMatched = false,
            message = "Your payment is under review. Review time: up to 2 hours.",
          )
      }
    val vm =
      PnpPayViewModel(
        enableCountdownTicker = false,
        usdtVerificationService = pendingReviewService,
        nowMillis = { clockMs },
      )

    var order500: UsdtDepositRecord? = null
    vm.createUsdtDepositOrder(UsdtNetwork.BSC_BEP20, 500.0) { _, _, rec -> order500 = rec }
    assertNotNull(order500)

    // Attempt to edit amount when submitting proof -> rejected
    var editAmtOk = true
    var editAmtMsg = ""
    vm.submitUsdtDepositProof(
      orderId = order500!!.id,
      network = UsdtNetwork.BSC_BEP20,
      amountUsdt = 600.0,
      txHash = "0x" + "a".repeat(64),
      screenshotUri = "content://picker/proof1.jpg",
    ) { ok, msg ->
      editAmtOk = ok
      editAmtMsg = msg
    }
    advanceUntilIdle()
    assertFalse(editAmtOk)
    assertTrue(editAmtMsg.contains("cannot be edited", ignoreCase = true))

    // Attempt to edit network when submitting proof -> rejected
    var editNetOk = true
    vm.submitUsdtDepositProof(
      orderId = order500!!.id,
      network = UsdtNetwork.TON,
      amountUsdt = 500.0,
      txHash = "0x" + "a".repeat(64),
      screenshotUri = "content://picker/proof1.jpg",
    ) { ok, _ -> editNetOk = ok }
    advanceUntilIdle()
    assertFalse(editNetOk)

    // Valid proof submission puts order Under Review (PENDING, never SUCCESS from screenshot alone)
    val sharedTxHash = "0x" + "b".repeat(64)
    var submitOk = false
    vm.submitUsdtDepositProof(
      orderId = order500!!.id,
      network = UsdtNetwork.BSC_BEP20,
      amountUsdt = 500.0,
      txHash = sharedTxHash,
      screenshotUri = "content://picker/proof1.jpg",
    ) { ok, _ -> submitOk = ok }
    advanceUntilIdle()
    assertTrue(submitOk)
    val updated = vm.uiState.value.usdtDeposits.first { it.id == order500!!.id }
    assertEquals(TxStatus.PENDING, updated.status)
    assertFalse(updated.isAwaitingPayment)
    assertFalse(updated.creditedToBalance)

    // Reusing the same TXID on another order is blocked
    clockMs += 5_000L
    var order200: UsdtDepositRecord? = null
    vm.createUsdtDepositOrder(UsdtNetwork.BSC_BEP20, 200.0) { _, _, rec -> order200 = rec }
    var dupTxOk = true
    var dupTxMsg = ""
    vm.submitUsdtDepositProof(
      orderId = order200!!.id,
      network = UsdtNetwork.BSC_BEP20,
      amountUsdt = 200.0,
      txHash = sharedTxHash,
      screenshotUri = "content://picker/proof2.jpg",
    ) { ok, msg ->
      dupTxOk = ok
      dupTxMsg = msg
    }
    advanceUntilIdle()
    assertFalse(dupTxOk)
    assertTrue(dupTxMsg.contains("already linked", ignoreCase = true))
  }

  @Test
  fun usdtAndInrTimers_persistAcrossSnapshotRestoreAndExpireOverdueOrdersToFailed() = runTest {
    var clockMs = 1_732_700_200_000L
    val db = InMemoryAuthDatabaseBackend()
    val authService = DefaultAuthAccountService(db, UnconfiguredSmsOtpGateway())
    val vm =
      PnpPayViewModel(
        enableCountdownTicker = false,
        authAccountService = authService,
        nowMillis = { clockMs },
      )

    vm.registerAccount(
      fullName = "Timer User",
      fullMobile = "+919877766554",
      password = "Password99",
      confirmPassword = "Password99",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    // Create INR order via Payment Section preset and USDT order via Place Order
    val presetOrder = getPaymentSectionOrders(0).first()
    vm.receivePaymentSectionOrder(presetOrder) {}
    var usdtOrder: UsdtDepositRecord? = null
    vm.createUsdtDepositOrder(UsdtNetwork.ETH_ERC20, 250.0) { _, _, rec -> usdtOrder = rec }
    advanceUntilIdle()
    val inrOrderCode = vm.uiState.value.orders.first { !it.isCashbackOrder }.orderCode
    assertNotNull(usdtOrder)

    // Serialize snapshot & verify paymentExpiresAtEpochMs survives encode/decode
    val uid = vm.uiState.value.activeUserId
    val savedSnapshot = db.getAccountByUserId(uid)!!.snapshot
    val roundTripped =
      AccountSnapshotSerializer.decodeSnapshot(AccountSnapshotSerializer.encodeSnapshot(savedSnapshot))!!
    val restoredInr = roundTripped.orders.first { it.orderCode == inrOrderCode }
    val restoredUsdt = roundTripped.usdtDeposits.first { it.id == usdtOrder!!.id }
    assertEquals(clockMs + 900_000L, restoredInr.paymentExpiresAtEpochMs)
    assertEquals(clockMs + 900_000L, restoredUsdt.paymentExpiresAtEpochMs)

    // Simulate closing app for 5 minutes (300s) then restoring in a fresh ViewModel
    clockMs += 300_000L
    val vmMid =
      PnpPayViewModel(
        enableCountdownTicker = false,
        authAccountService = authService,
        nowMillis = { clockMs },
      )
    vmMid.loginWithPassword(
      "+919877766554",
      "Password99",
      vmMid.uiState.value.loginPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    val midInr = vmMid.uiState.value.orders.first { it.orderCode == inrOrderCode }
    val midUsdt = vmMid.uiState.value.usdtDeposits.first { it.id == usdtOrder!!.id }
    assertEquals(OrderStatus.AWAITING_PAYMENT, midInr.status)
    assertEquals(600, midInr.expirySecondsRemaining)
    assertEquals(TxStatus.PENDING, midUsdt.status)
    assertTrue(midUsdt.isAwaitingPayment)

    // Simulate another 11 minutes elapsed (total 16m > 15m window) -> both auto-expire to FAILED/CANCELLED
    clockMs += 660_000L
    val vmExpired =
      PnpPayViewModel(
        enableCountdownTicker = false,
        authAccountService = authService,
        nowMillis = { clockMs },
      )
    vmExpired.loginWithPassword(
      "+919877766554",
      "Password99",
      vmExpired.uiState.value.loginPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    val expiredInr = vmExpired.uiState.value.orders.first { it.orderCode == inrOrderCode }
    val expiredUsdt = vmExpired.uiState.value.usdtDeposits.first { it.id == usdtOrder!!.id }
    assertEquals(OrderStatus.CANCELLED, expiredInr.status)
    assertEquals(0, expiredInr.expirySecondsRemaining)
    assertEquals(TxStatus.FAILED, expiredUsdt.status)
    assertFalse(expiredUsdt.isAwaitingPayment)
    assertTrue(vmExpired.uiState.value.transactions.any { it.orderCode == inrOrderCode && it.status == TxStatus.FAILED })
    assertTrue(vmExpired.uiState.value.transactions.any { it.orderCode == usdtOrder!!.orderCode && it.status == TxStatus.FAILED })

    // Late proof / voucher submissions on expired orders must fail
    var lateUsdtOk = true
    vmExpired.submitUsdtDepositProof(
      orderId = expiredUsdt.id,
      network = UsdtNetwork.ETH_ERC20,
      amountUsdt = 250.0,
      txHash = "0x" + "c".repeat(64),
      screenshotUri = "content://picker/late.jpg",
    ) { ok, _ -> lateUsdtOk = ok }
    advanceUntilIdle()
    assertFalse(lateUsdtOk)

    vmExpired.attachOrderReceipt(inrOrderCode, "content://picker/late_inr.jpg", false)
    assertEquals(
      OrderStatus.CANCELLED,
      vmExpired.uiState.value.orders.first { it.orderCode == inrOrderCode }.status,
    )
    var lateInrMsg = ""
    vmExpired.continueOrderPreview(inrOrderCode) { msg -> lateInrMsg = msg }
    advanceUntilIdle()
    assertTrue(lateInrMsg.contains("expired", ignoreCase = true))
  }

  @Test
  fun inrDeposit_isolatesPayeeDetailsBetweenOrdersAndHistoryRetainsFullMetadata() = runTest {
    var clockMs = 1_732_700_300_000L
    val vm = PnpPayViewModel(enableCountdownTicker = false, nowMillis = { clockMs })

    // Order 1 receives Real Bank Account A; unauthorized user edits are rejected
    val firstPreset = getPaymentSectionOrders(0).first()
    vm.receivePaymentSectionOrder(firstPreset) {}
    val firstOrder = vm.uiState.value.orders.first()
    val firstCode = firstOrder.orderCode
    assertEquals("4797000100100506", firstOrder.payeeAccount)
    assertEquals("Pragesh Anuragi", firstOrder.payeeName)
    assertEquals("PUNB0479700", firstOrder.ifscCode)

    var unauthorizedEditMsg = ""
    vm.updateOrderPaymentDetails(
      payeeAccount = "CUSTOM-ACC-111",
      payeeName = "Custom Payee One",
      ifscCode = "CUST0001111",
      payoutWallet = "PhonePe",
      payoutAccount = "PA-111",
      payoutUpi = "custom1@ybl",
    ) { msg -> unauthorizedEditMsg = msg }
    assertTrue(unauthorizedEditMsg.contains("locked", ignoreCase = true) || unauthorizedEditMsg.contains("admin", ignoreCase = true))
    assertEquals("4797000100100506", vm.uiState.value.orders.first { it.orderCode == firstCode }.payeeAccount)

    // Order 2 created later -> rotating Bank Account B, never inheriting edits
    clockMs += 5_000L
    val secondPreset = getPaymentSectionOrders(0)[1]
    vm.receivePaymentSectionOrder(secondPreset) {}
    val secondOrder = vm.uiState.value.orders.first()
    assertNotEquals(firstCode, secondOrder.orderCode)
    assertEquals("95400100000649", secondOrder.payeeAccount)
    assertEquals("Mr Pradeep", secondOrder.payeeName)
    assertEquals("BARB0BUPG8X", secondOrder.ifscCode)

    // Create a USDT order and verify buildOrderHistoryEntries retains per-order metadata & clickability
    var usdtOrder: UsdtDepositRecord? = null
    vm.createUsdtDepositOrder(UsdtNetwork.TON, 320.0) { _, _, rec -> usdtOrder = rec }
    assertNotNull(usdtOrder)
    assertTrue(vm.selectUsdtDepositByCode(usdtOrder!!.orderCode))
    assertEquals(usdtOrder!!.id, vm.uiState.value.selectedUsdtDepositId)

    val entries =
      buildOrderHistoryEntries(
        orders = vm.uiState.value.orders,
        transactions = vm.uiState.value.transactions,
        usdtDeposits = vm.uiState.value.usdtDeposits,
      )
    val usdtEntry = entries.first { it.orderCode == usdtOrder!!.orderCode }
    assertTrue(usdtEntry.isClickableOrder)
    assertEquals(CurrencyType.USDT, usdtEntry.currency)
    assertEquals(320.0, usdtEntry.depositAmount, 0.001)
    assertEquals(UsdtNetwork.TON, usdtEntry.network)
    assertEquals(UsdtNetwork.TON.walletAddress, usdtEntry.destinationAddress)
    assertEquals("Not Uploaded", usdtEntry.screenshotStatusLabel)

    val inrEntry = entries.first { it.orderCode == secondOrder.orderCode }
    assertTrue(inrEntry.isClickableOrder)
    assertEquals(CurrencyType.INR, inrEntry.currency)
    assertEquals(secondPreset.amount, inrEntry.depositAmount, 0.001)
    assertEquals("95400100000649", inrEntry.destinationAddress)
  }

  @Test
  fun orderList_hasExactlyTenUniqueOrdersWithRotatingRealBankAccounts() = runTest {
    val sectionOrders = getPaymentSectionOrders(0)
    assertEquals(10, sectionOrders.size)
    assertEquals(10, sectionOrders.map { it.amount }.distinct().size)
    assertEquals(1000.0, sectionOrders.minOf { it.amount }, 0.001)
    assertEquals(50000.0, sectionOrders.maxOf { it.amount }, 0.001)

    assertEquals(3, REAL_BANK_ACCOUNTS.size)
    val expectedAccounts =
      listOf(
        Triple("Pragesh Anuragi", "4797000100100506", "PUNB0479700"), // Order 1 -> A
        Triple("Mr Pradeep", "95400100000649", "BARB0BUPG8X"),        // Order 2 -> B
        Triple("Prince", "251511010000445", "BKIDOARYAGB"),           // Order 3 -> C
        Triple("Pragesh Anuragi", "4797000100100506", "PUNB0479700"), // Order 4 -> A
        Triple("Mr Pradeep", "95400100000649", "BARB0BUPG8X"),        // Order 5 -> B
        Triple("Prince", "251511010000445", "BKIDOARYAGB"),           // Order 6 -> C
        Triple("Pragesh Anuragi", "4797000100100506", "PUNB0479700"), // Order 7 -> A
        Triple("Mr Pradeep", "95400100000649", "BARB0BUPG8X"),        // Order 8 -> B
        Triple("Prince", "251511010000445", "BKIDOARYAGB"),           // Order 9 -> C
        Triple("Pragesh Anuragi", "4797000100100506", "PUNB0479700"), // Order 10 -> A
      )

    var clockMs = 1_732_800_000_000L
    val vm = PnpPayViewModel(enableCountdownTicker = false, nowMillis = { clockMs })
    sectionOrders.forEachIndexed { idx, preset ->
      clockMs += 5_000L
      vm.receivePaymentSectionOrder(preset) {}
      val createdOrder = vm.uiState.value.activeOrder!!
      val (expectedName, expectedAcc, expectedIfsc) = expectedAccounts[idx]
      assertEquals(preset.amount, createdOrder.inrAmount, 0.001)
      assertEquals(expectedName, createdOrder.payeeName)
      assertEquals(expectedAcc, createdOrder.payeeAccount)
      assertEquals(expectedIfsc, createdOrder.ifscCode)
      assertFalse(isLegacyDemoBankAccount(createdOrder.payeeAccount, createdOrder.payeeName, createdOrder.ifscCode))
    }
  }

  @Test
  fun newUserRegistrationCashback_credits200OnceForNewUsersAndZeroForExistingUsers() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )

    // 1. Seed an existing registered user BEFORE cashback feature / with existing balance — must NEVER receive ₹200
    val existingMobile = "+919800011122"
    val existingUid = "PNP_EXISTING_001"
    val existingSnapshot =
      AccountSnapshot(
        userId = existingUid,
        normalizedMobile = existingMobile,
        createdAtEpochMs = 1_700_000_000_000L,
        updatedAtEpochMs = 1_700_000_000_000L,
        statsBaselineVersion = CURRENT_STATS_BASELINE_VERSION,
        statsBaselineEpochMs = 1_700_000_000_000L,
        profile = UserProfile(userId = existingUid, displayName = "Existing User"),
        previewBalanceInr = 0.0,
        previewBalanceUsdt = 0.0,
        registrationBonusAwarded = false,
      )
    db.seedLegacySnapshotForTest(
      normalizedMobile = existingMobile,
      passwordHash = AuthCrypto.hashSecret("ExistingPass9"),
      snapshot = existingSnapshot,
    )

    val existingSecondMobile = "+919800011133"
    val existingSecondUid = "PNP_EXISTING_002"
    db.seedLegacySnapshotForTest(
      normalizedMobile = existingSecondMobile,
      passwordHash = AuthCrypto.hashSecret("ExistingPass9"),
      snapshot =
        existingSnapshot.copy(
          userId = existingSecondUid,
          normalizedMobile = existingSecondMobile,
          profile = UserProfile(userId = existingSecondUid, displayName = "Existing Two"),
          previewBalanceInr = 550.0,
          previewBalanceUsdt = convertInrToUsdt(550.0),
          registrationBonusAwarded = false,
        ),
    )

    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    // Unauthenticated initial state must have ₹0 and NO fake transactions
    assertEquals(0.0, vm.uiState.value.previewBalanceInr, 0.001)
    assertEquals(0.0, vm.uiState.value.previewBalanceUsdt, 0.001)
    assertTrue(vm.uiState.value.transactions.isEmpty())
    assertTrue(vm.uiState.value.walletTransactions.isEmpty())

    // 2. Existing users log in and receive ₹0 cashback
    var existingLoginOk = false
    vm.loginWithPassword(
      fullMobile = existingMobile,
      password = "ExistingPass9",
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { ok, _ -> existingLoginOk = ok }
    advanceUntilIdle()
    assertTrue(existingLoginOk)
    assertEquals(0.0, vm.uiState.value.previewBalanceInr, 0.001)
    assertEquals(0.0, vm.uiState.value.previewBalanceUsdt, 0.001)
    assertFalse(vm.uiState.value.registrationBonusAwarded)
    assertTrue(vm.uiState.value.transactions.isEmpty())
    assertTrue(vm.uiState.value.walletTransactions.isEmpty())

    vm.logout()
    advanceUntilIdle()

    var existingTwoOk = false
    vm.loginWithPassword(
      fullMobile = existingSecondMobile,
      password = "ExistingPass9",
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { ok, _ -> existingTwoOk = ok }
    advanceUntilIdle()
    assertTrue(existingTwoOk)
    assertEquals(550.0, vm.uiState.value.previewBalanceInr, 0.001)
    assertTrue(vm.uiState.value.transactions.none { it.title == REGISTRATION_CASHBACK_TITLE })
    assertTrue(vm.uiState.value.walletTransactions.isEmpty())

    vm.logout()
    advanceUntilIdle()

    // 3. Re-registering existing mobile number is rejected and credits nothing
    var reRegBlocked = false
    vm.registerAccount(
      fullName = "Existing Duplicate",
      fullMobile = existingMobile,
      password = "ExistingPass9",
      confirmPassword = "ExistingPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
      onAlreadyExists = { reRegBlocked = true },
    ) { _, _ -> }
    advanceUntilIdle()
    assertTrue(reRegBlocked)
    assertEquals(0.0, db.getAccountByUserId(existingUid)!!.snapshot.previewBalanceInr, 0.001)

    // 4. Brand-new user registration automatically credits exact ₹200 cashback once
    val newMobile = "+919877712345"
    var regOk = false
    vm.registerAccount(
      fullName = "Aarav Verma",
      fullMobile = newMobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { ok, _ -> regOk = ok }
    advanceUntilIdle()
    assertTrue(regOk)

    val newUid = vm.uiState.value.activeUserId
    assertEquals(NEW_USER_REGISTRATION_CASHBACK_INR, vm.uiState.value.previewBalanceInr, 0.001)
    assertEquals(convertInrToUsdt(200.0), vm.uiState.value.previewBalanceUsdt, 0.001)
    assertTrue(vm.uiState.value.registrationBonusAwarded)

    val expectedTxId = registrationCashbackTxId(newUid)
    val expectedWtxId = registrationCashbackWalletTxId(newUid)
    val expectedOrderCode = registrationCashbackOrderCode(newUid)
    assertEquals(1, vm.uiState.value.transactions.count { it.id == expectedTxId })
    val ledgerTx = vm.uiState.value.transactions.first { it.id == expectedTxId }
    assertEquals(expectedOrderCode, ledgerTx.orderCode)
    assertEquals(REGISTRATION_CASHBACK_TITLE, ledgerTx.title)
    assertEquals(TransactionTab.RECEIVE, ledgerTx.tab)
    assertEquals(CurrencyType.INR, ledgerTx.currency)
    assertEquals(200.0, ledgerTx.amount, 0.001)
    assertEquals(TxStatus.SUCCESS, ledgerTx.status)

    assertEquals(1, vm.uiState.value.walletTransactions.count { it.id == expectedWtxId })
    val walletTx = vm.uiState.value.walletTransactions.first { it.id == expectedWtxId }
    assertEquals(WalletTxType.DEPOSIT, walletTx.type)
    assertEquals(200.0, walletTx.amount, 0.001)
    assertEquals(TxStatus.SUCCESS, walletTx.status)

    // 5. Idempotency: re-applying cashback helper, logging out & logging back in never double-credits ₹200
    val storedSnap = db.getAccountByUserId(newUid)!!.snapshot
    val afterSecondApply = applyOneTimeRegistrationCashbackToSnapshot(storedSnap)
    assertEquals(200.0, afterSecondApply.previewBalanceInr, 0.001)
    assertEquals(1, afterSecondApply.transactions.count { it.id == expectedTxId })
    assertEquals(1, afterSecondApply.walletTransactions.count { it.id == expectedWtxId })

    vm.logout()
    advanceUntilIdle()
    vm.loginWithPassword(
      fullMobile = newMobile,
      password = "StrongPass9",
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    assertEquals(200.0, vm.uiState.value.previewBalanceInr, 0.001)
    assertEquals(1, vm.uiState.value.transactions.count { it.id == expectedTxId })
    assertEquals(1, vm.uiState.value.walletTransactions.count { it.id == expectedWtxId })

    // 6. Concurrent registration attempts for the same mobile create only 1 account with ₹200 once
    val raceMobile = "+919877799999"
    val r1 =
      async {
        authService.registerAccount("Race One", raceMobile, "StrongPass9", "StrongPass9", null, "")
      }
    val r2 =
      async {
        authService.registerAccount("Race Two", raceMobile, "StrongPass9", "StrongPass9", null, "")
      }
    val resList = listOf(r1.await(), r2.await())
    assertEquals(1, resList.count { it is RegisterResult.Success })
    assertEquals(1, resList.count { it is RegisterResult.AlreadyRegistered })
    val winner = (resList.first { it is RegisterResult.Success } as RegisterResult.Success).account
    assertEquals(200.0, winner.previewBalanceInr, 0.001)
    assertEquals(1, db.accountCountForMobile(raceMobile))

    // 7. Snapshot serialization round-trip preserves ₹200 cashback balance & transactions
    val json =
      AccountSnapshotSerializer.encodeDatabase(
        AccountSnapshotSerializer.AccountDatabasePayload(
          mobileToUserId = mapOf(newMobile to newUid),
          accounts = mapOf(newUid to db.getAccountByUserId(newUid)!!),
        )
      )
    val decoded = AccountSnapshotSerializer.decodeDatabase(json)!!.accounts[newUid]!!.snapshot
    assertEquals(200.0, decoded.previewBalanceInr, 0.001)
    assertTrue(decoded.registrationBonusAwarded)
    assertEquals(1, decoded.transactions.count { it.id == expectedTxId })
    assertEquals(1, decoded.walletTransactions.count { it.id == expectedWtxId })
  }

  @Test
  fun userPayoutDetails_resolveStrictlyPerUserWithoutDemoFallbacks() {
    val nowMs = 1_765_000_000_000L
    val emptyState = PnpUiState(activeUserId = "user-a")
    val (w0, a0, u0) = resolveVerifiedUserPayoutDetails(emptyState, nowMs)
    assertEquals("", w0)
    assertEquals("", a0)
    assertEquals("", u0)

    // Unverified, disabled, expired, or another user's records must NEVER leak into user-a payout details
    val bankOther =
      UserBankAccount(
        id = "b-other",
        userId = "user-b",
        accountHolderName = "Bob",
        accountNumber = "999988887777",
        ifscCode = "HDFC0001234",
        bankName = "HDFC",
        verificationStatus = BankAccountVerificationStatus.VERIFIED,
        isPrimary = true,
        createdAt = "2026-12-01 10:00",
        createdAtEpochMs = nowMs,
      )
    val upiExpired =
      UpiAccount(
        id = "upi-exp",
        provider = UpiProvider.PHONEPE,
        upiId = "alice@ybl",
        isVerified = true,
        isEnabled = true,
        verifiedAtEpochMs = nowMs - 100_000L,
        verificationExpiresAtEpochMs = nowMs - 10L,
      )
    val upiDisabled =
      UpiAccount(
        id = "upi-dis",
        provider = UpiProvider.GOOGLE_PAY,
        upiId = "alice@okicici",
        isVerified = true,
        isEnabled = false,
        verifiedAtEpochMs = nowMs - 10_000L,
        verificationExpiresAtEpochMs = nowMs + 86_400_000L,
      )
    val leakedState =
      PnpUiState(
        activeUserId = "user-a",
        bankAccounts = listOf(bankOther),
        upiAccounts = listOf(upiExpired, upiDisabled),
      )
    val (w1, a1, u1) = resolveVerifiedUserPayoutDetails(leakedState, nowMs)
    assertEquals("", w1)
    assertEquals("", a1)
    assertEquals("", u1)

    // Only user-a's verified bank account and enabled+verified non-expired UPI are resolved
    val bankOwn =
      UserBankAccount(
        id = "b-own",
        userId = "user-a",
        accountHolderName = "Alice",
        accountNumber = "123456789012",
        ifscCode = "SBIN0001234",
        bankName = "State Bank",
        verificationStatus = BankAccountVerificationStatus.VERIFIED,
        isPrimary = true,
        createdAt = "2026-12-01 10:05",
        createdAtEpochMs = nowMs,
      )
    val upiValid =
      UpiAccount(
        id = "upi-ok",
        provider = UpiProvider.MOBIKWIK,
        upiId = "alice@paytm",
        isVerified = true,
        isEnabled = true,
        verifiedAtEpochMs = nowMs - 10_000L,
        verificationExpiresAtEpochMs = nowMs + 86_400_000L,
      )
    val bankOnlyState =
      leakedState.copy(
        bankAccounts = listOf(bankOther, bankOwn),
      )
    val (wBank, aBank, uBank) = resolveVerifiedUserPayoutDetails(bankOnlyState, nowMs)
    assertEquals("State Bank", wBank)
    assertEquals("123456789012", aBank)
    assertEquals("", uBank)

    val ownState =
      leakedState.copy(
        bankAccounts = listOf(bankOther, bankOwn),
        upiAccounts = listOf(upiExpired, upiDisabled, upiValid),
      )
    val (w2, a2, u2) = resolveVerifiedUserPayoutDetails(ownState, nowMs)
    assertEquals("MobiKwik", w2)
    assertEquals("123456789012", a2)
    assertEquals("alice@paytm", u2)
  }

  @Test
  fun referralProgram_tracksOnlyVerifiedDepositsAndCredits400OnceAtTenThousand() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)

    // Register Referrer Alice (+₹200 registration cashback)
    val aliceMobile = "+919811122233"
    vm.registerAccount(
      fullName = "Alice Referrer",
      fullMobile = aliceMobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val aliceUid = vm.uiState.value.activeUserId
    val aliceCode = vm.uiState.value.profile.invitationCode
    assertEquals(200.0, vm.uiState.value.previewBalanceInr, 0.01)
    assertTrue(aliceCode.isNotBlank())

    vm.logout()
    advanceUntilIdle()

    // Register Bob using Alice's referral code (+₹200 registration cashback to Bob)
    val bobMobile = "+919844455566"
    vm.registerAccount(
      fullName = "Bob Invited",
      fullMobile = bobMobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = aliceCode,
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val bobUid = vm.uiState.value.activeUserId

    // Pending or Failed deposits MUST NOT progress referral qualification
    vm.recordVerifiedDepositForReferralForUser(bobUid, "dep-pending", 12000.0, TxStatus.PENDING)
    vm.recordVerifiedDepositForReferralForUser(bobUid, "dep-failed", 12000.0, TxStatus.FAILED)
    advanceUntilIdle()
    assertEquals(200.0, db.getAccountByUserId(aliceUid)!!.snapshot.previewBalanceInr, 0.01)

    // ₹4,000 + ₹5,000 = ₹9,000 verified -> still LOCKED (< ₹10,000), bonus NOT credited
    vm.recordVerifiedDepositForReferralForUser(bobUid, "dep-ok-1", 4000.0, TxStatus.SUCCESS)
    vm.recordVerifiedDepositForReferralForUser(bobUid, "dep-ok-2", 5000.0, TxStatus.SUCCESS)
    advanceUntilIdle()
    assertEquals(200.0, db.getAccountByUserId(aliceUid)!!.snapshot.previewBalanceInr, 0.01)

    // Duplicate TX ID ignored; additional ₹1,000 reaches ₹10,000 -> credits ₹400 ONCE to Alice (₹200 + ₹400 = ₹600)
    vm.recordVerifiedDepositForReferralForUser(bobUid, "dep-ok-2", 5000.0, TxStatus.SUCCESS)
    vm.recordVerifiedDepositForReferralForUser(bobUid, "dep-ok-3", 1000.0, TxStatus.SUCCESS)
    vm.recordVerifiedDepositForReferralForUser(bobUid, "dep-ok-4", 2000.0, TxStatus.SUCCESS)
    advanceUntilIdle()
    assertEquals(600.0, db.getAccountByUserId(aliceUid)!!.snapshot.previewBalanceInr, 0.01)
    assertEquals(400.0, REFERRAL_BONUS_INR, 0.001)
  }

  @Test
  fun referralAttributionHelper_gatesApkDownloadAndParsesClipboardTokens() {
    assertFalse(ReferralAttributionHelper.isApkDownloadConfigured(""))
    assertFalse(ReferralAttributionHelper.isApkDownloadConfigured("https://github.com/pnppay/pnppay-android/releases/download/v1.0/app.apk"))
    assertTrue(
      ReferralAttributionHelper.isApkDownloadConfigured(
        "https://github.com/org/pnppay/releases/download/v1.2.0/pnppay-release.apk"
      )
    )
    val parsed = ReferralAttributionHelper.parseClipboardReferralToken("pnppay-ref:PNP8899AA")
    assertEquals("PNP8899AA", parsed?.referralCode)
    assertEquals("https://pnp-pay.vercel.app/", buildReferralLink("PNP8899AA"))
    assertEquals(
      "https://pnp-pay.vercel.app/",
      ReferralAttributionHelper.parseReferralUri("https://pnp-pay.vercel.app/?ref=PNP8899AA")?.let {
        assertEquals("PNP8899AA", it.referralCode)
        PUBLIC_INVITATION_LINK
      },
    )
    assertTrue(
      ReferralAttributionHelper.buildReferralShareText(
        "https://pnppay.example/invite/LEGACY1",
        "PNP-TEST99",
      ).contains("https://pnp-pay.vercel.app/")
    )
  }

  @Test
  fun startupPopupStage_transitionsSequentiallyAndUsesConfiguredRates() {
    var stage = StartupPopupStage.ACCOUNT_SECURITY
    stage = advanceStartupPopup(stage)
    assertEquals(StartupPopupStage.HIGHEST_COMMISSION, stage)
    stage = advanceStartupPopup(stage)
    assertEquals(StartupPopupStage.DISMISSED, stage)
    // Dismissed state remains terminal so popups do not stack or re-trigger
    assertEquals(StartupPopupStage.DISMISSED, advanceStartupPopup(stage))

    assertEquals(114.0, USDT_TO_INR_RATE, 0.001)
    assertEquals(5.2, CASHBACK_RATE_PERCENT, 0.001)
  }

  @Test
  fun recentTransactions_deduplicateByOrderCodeKeepingLatestRecordOnly() {
    val olderPending =
      DemoTransaction(
        id = "tx-1",
        orderCode = "ORD-1001",
        title = "Order Slot Payment",
        tab = TransactionTab.PURCHASE,
        currency = CurrencyType.INR,
        amount = 1000.0,
        rewardAmount = 52.0,
        date = "2026-12-01 10:00",
        status = TxStatus.PENDING,
        createdAtEpochMs = 1_000L,
        updatedAtEpochMs = 1_000L,
      )
    val newerCompleted =
      olderPending.copy(
        id = "tx-2",
        title = "Order Completed",
        status = TxStatus.SUCCESS,
        updatedAtEpochMs = 5_000L,
      )
    val distinctOrder =
      DemoTransaction(
        id = "tx-3",
        orderCode = "ORD-1002",
        title = "Deposit Order",
        tab = TransactionTab.RECEIVE,
        currency = CurrencyType.INR,
        amount = 2000.0,
        rewardAmount = 104.0,
        date = "2026-12-01 10:05",
        status = TxStatus.PENDING,
        createdAtEpochMs = 3_000L,
        updatedAtEpochMs = 3_000L,
      )

    val deduplicated = deduplicateTransactionsByOrderCode(listOf(olderPending, distinctOrder, newerCompleted))
    assertEquals(2, deduplicated.size)
    assertEquals("ORD-1001", deduplicated[0].orderCode)
    assertEquals(TxStatus.SUCCESS, deduplicated[0].status)
    assertEquals("ORD-1002", deduplicated[1].orderCode)

    val upserted = upsertTransactionInList(listOf(olderPending, distinctOrder), newerCompleted)
    assertEquals(2, upserted.size)
    assertEquals(1, upserted.count { it.orderCode == "ORD-1001" })
    assertEquals(TxStatus.SUCCESS, upserted.first { it.orderCode == "ORD-1001" }.status)
  }

  @Test
  fun orderPayoutDisplay_tracksEnabledWithdrawalWalletAndPreventsFakeUpi() {
    val nowMs = 1_765_000_000_000L
    val orderWithFakeUpi =
      DemoOrder(
        orderCode = "ORD-REAL-1",
        inrAmount = 2000.0,
        rewardAmount = 104.0,
        expirySecondsRemaining = 900,
        instructions = "",
        payeeAccount = "4797000100100506",
        payeeName = "Pragesh Anuragi",
        ifscCode = "PUNB0479700",
        paymentType = "IMPS",
        payoutWallet = "Paytm Business",
        payoutAccount = "DisabledBank",
        payoutUpi = "fake@pnpupi",
        status = OrderStatus.AWAITING_PAYMENT,
        createdAt = "2026-12-01 10:00",
      )
    val disabledUpi =
      UpiAccount(
        id = "u-dis",
        provider = UpiProvider.PHONEPE,
        upiId = "old@ybl",
        isVerified = true,
        isEnabled = false,
      )
    val enabledUpi =
      UpiAccount(
        id = "u-en",
        provider = UpiProvider.GOOGLE_PAY_BUSINESS,
        upiId = "merchant@okicici",
        isVerified = true,
        isEnabled = true,
      )

    // With disabled wallet only -> Payout Account & Payout UPI resolve to empty -> "Not Configured" in UI
    val noEnabledState =
      PnpUiState(
        activeUserId = "uid-1",
        upiAccounts = listOf(disabledUpi),
      )
    val noEnabledDisplay = resolveOrderPayoutDisplay(noEnabledState, orderWithFakeUpi, nowMs)
    assertEquals("Paytm Business", noEnabledDisplay.payoutWallet)
    assertEquals("", noEnabledDisplay.payoutAccount)
    assertEquals("", noEnabledDisplay.payoutUpi)

    // With enabled wallet -> Payout Account & Payout UPI auto-update to enabled wallet's details
    val enabledState = noEnabledState.copy(upiAccounts = listOf(disabledUpi, enabledUpi))
    val enabledDisplay = resolveOrderPayoutDisplay(enabledState, orderWithFakeUpi, nowMs)
    assertEquals("Paytm Business", enabledDisplay.payoutWallet)
    assertEquals("Google Pay Business", enabledDisplay.payoutAccount)
    assertEquals("merchant@okicici", enabledDisplay.payoutUpi)
  }

  @Test
  fun cashbackAndPaymentQuantities_remainPreservedAfterOrderCreation() = runTest {
    val vm = PnpPayViewModel(enableCountdownTicker = false)
    val initialPaymentOrders = getPaymentSectionOrders(0)
    val expectedFirstQty = initialPaymentOrders.first().quantity
    assertTrue(expectedFirstQty > 0)

    vm.updateCashbackQuantity(vm.uiState.value.cashbackOffers.first().id, 2)
    val selectedQtyBefore = vm.uiState.value.cashbackOffers.first().selectedQuantity
    assertEquals(3, selectedQtyBefore)

    vm.receiveCashbackOffer(vm.uiState.value.cashbackOffers.first().id) {}
    advanceUntilIdle()
    assertEquals(selectedQtyBefore, vm.uiState.value.cashbackOffers.first().selectedQuantity)
    assertEquals(expectedFirstQty, getPaymentSectionOrders(0).first().quantity)
  }

  @Test
  fun orderIdGenerator_producesUniqueEightCharAlphanumericCodes() {
    val generated = LinkedHashSet<String>()
    repeat(200) {
      val code = OrderIdGenerator.generateUniqueOrderCode(generated)
      assertEquals(8, code.length)
      assertTrue(OrderIdGenerator.isValidOrderCode(code))
      assertTrue(generated.add(code))
    }
    assertFalse(OrderIdGenerator.isValidOrderCode("SHORT77"))
    assertFalse(OrderIdGenerator.isValidOrderCode("ORD-1234"))
    assertTrue(OrderIdGenerator.isValidOrderCode("a7k9m2p4"))
  }

  @Test
  fun viewModel_adminOrderSearchAndUsdtWalletValidationWorkCorrectly() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    vm.registerAccount(
      fullName = "Test Member",
      fullMobile = "+919800001111",
      password = "StrongPass1",
      confirmPassword = "StrongPass1",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()

    vm.receivePaymentSectionOrder(getPaymentSectionOrders(0).first()) {}
    advanceUntilIdle()
    val createdOrderCode = vm.uiState.value.activeOrder!!.orderCode
    assertTrue(OrderIdGenerator.isValidOrderCode(createdOrderCode))

    // Non-admin user cannot call adminSearchOrderById
    var unauthError: String? = null
    vm.adminSearchOrderById(createdOrderCode) { _, err -> unauthError = err }
    advanceUntilIdle()
    assertTrue(unauthError?.contains("Unauthorized") == true)

    // Save USDT wallet & check duplicate rejection
    var walletAddOk = false
    vm.addOrUpdateUsdtWallet(
      network = UsdtNetwork.TRON_TRC20,
      rawAddress = "TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25",
      label = "Main TRC20",
    ) { ok, _ -> walletAddOk = ok }
    advanceUntilIdle()
    assertTrue(walletAddOk)
    assertEquals(1, vm.uiState.value.usdtWallets.size)

    var dupWalletOk = true
    vm.addOrUpdateUsdtWallet(
      network = UsdtNetwork.TRON_TRC20,
      rawAddress = "TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25",
      label = "Duplicate TRC20",
    ) { ok, _ -> dupWalletOk = ok }
    advanceUntilIdle()
    assertFalse(dupWalletOk)
  }

  @Test
  fun offlineMode_blocksAuthAndFinancialOperationsAndRecoversOnReconnect() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val connectivity = MutableStateFlow(false)
    val vm =
      PnpPayViewModel(
        enableCountdownTicker = false,
        authAccountService = authService,
        connectivityFlow = connectivity,
      )
    advanceUntilIdle()

    assertFalse(vm.uiState.value.isOnline)

    // Offline login & registration must fail with Internet connection required
    var regOk = true
    var regMsg = ""
    vm.registerAccount(
      fullName = "Offline Tester",
      fullMobile = "+919876500111",
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { ok, msg ->
      regOk = ok
      regMsg = msg
    }
    advanceUntilIdle()
    assertFalse(regOk)
    assertEquals(OFFLINE_ERROR_MESSAGE, regMsg)
    assertFalse(vm.uiState.value.isAuthenticated)

    // Restore connectivity -> registration succeeds once with ₹200
    connectivity.value = true
    advanceUntilIdle()
    assertTrue(vm.uiState.value.isOnline)

    vm.registerAccount(
      fullName = "Online Member",
      fullMobile = "+919876500111",
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { ok, msg ->
      regOk = ok
      regMsg = msg
    }
    advanceUntilIdle()
    assertTrue(regOk)
    assertTrue(vm.uiState.value.isAuthenticated)
    assertEquals(200.0, vm.uiState.value.previewBalanceInr, 0.01)

    // Disconnect again -> financial, order, wallet & task operations fail cleanly without state mutation
    connectivity.value = false
    advanceUntilIdle()
    assertFalse(vm.uiState.value.isOnline)

    var inrMsg = ""
    vm.createNewPreviewOrder(500.0) { inrMsg = it }
    advanceUntilIdle()
    assertEquals(OFFLINE_ERROR_MESSAGE, inrMsg)
    assertTrue(vm.uiState.value.orders.isEmpty())

    var usdtOk = true
    var usdtMsg = ""
    vm.createUsdtDepositOrder(UsdtNetwork.TRON_TRC20, 50.0) { ok, msg, _ ->
      usdtOk = ok
      usdtMsg = msg
    }
    advanceUntilIdle()
    assertFalse(usdtOk)
    assertEquals(OFFLINE_ERROR_MESSAGE, usdtMsg)
    assertTrue(vm.uiState.value.usdtDeposits.isEmpty())

    var wdrOk = true
    var wdrMsg = ""
    vm.submitPremiumWithdrawalRequest(
      mode = WithdrawalMethodOption.INR_MANUAL,
      amount = 600.0,
      destination = "member@ybl",
    ) { ok, msg ->
      wdrOk = ok
      wdrMsg = msg
    }
    advanceUntilIdle()
    assertFalse(wdrOk)
    assertEquals(OFFLINE_ERROR_MESSAGE, wdrMsg)
    assertEquals(200.0, vm.uiState.value.previewBalanceInr, 0.01)

    var taskOk = true
    var taskMsg = ""
    vm.claimTaskReward(vm.uiState.value.taskRewards.lifetime.first().id, RewardType.LIFETIME) { ok, msg ->
      taskOk = ok
      taskMsg = msg
    }
    advanceUntilIdle()
    assertFalse(taskOk)
    assertEquals(OFFLINE_ERROR_MESSAGE, taskMsg)

    // Reconnect -> connectivity flips back to true and online actions resume
    connectivity.value = true
    advanceUntilIdle()
    assertTrue(vm.uiState.value.isOnline)
    var onlineUsdtOk = false
    vm.createUsdtDepositOrder(UsdtNetwork.TRON_TRC20, 50.0) { ok, _, _ -> onlineUsdtOk = ok }
    advanceUntilIdle()
    assertTrue(onlineUsdtOk)
    assertEquals(1, vm.uiState.value.usdtDeposits.size)
  }

  @Test
  fun ownerVsLimitedAdmin_enforcesStrictSeparationAcrossFinancialAndConfigActions() = runTest {
    // Role authorization helper checks
    assertFalse(isOwnerAdminAuthorized(AccountRole.USER, null))
    assertFalse(isOwnerAdminAuthorized(AccountRole.ADMIN, "ops@example.com"))
    assertTrue(isOwnerAdminAuthorized(AccountRole.ADMIN, PRIMARY_ADMIN_EMAIL))
    assertTrue(isOwnerAdminAuthorized(AccountRole.OWNER, "owner@example.com"))

    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    val mobile = "+919876500222"
    vm.registerAccount(
      fullName = "Limited Ops",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val uid = vm.uiState.value.activeUserId

    // Promote user in DB to Limited ADMIN (not OWNER, not PRIMARY_ADMIN_EMAIL)
    val limitedRec = db.getAccountByUserId(uid)!!
    db.updateSnapshot(limitedRec.snapshot.copy(role = AccountRole.ADMIN))
    vm.loginWithPassword(mobile, "StrongPass9", vm.uiState.value.loginPuzzle.answer.toString()) { _, _ -> }
    advanceUntilIdle()
    assertEquals(AccountRole.ADMIN, vm.uiState.value.accountRole)
    assertTrue(vm.uiState.value.isReferralAdminAuthorized)
    assertFalse(vm.uiState.value.isOwnerAdmin)

    // Limited admin is blocked from all financial, balance, withdrawal, freeze, config, bank & team-reset actions
    var ok = true
    var msg = ""
    vm.adminApproveDeposit("dep_1") { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))

    ok = true
    vm.adminRejectDeposit("dep_1", "reason") { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))

    ok = true
    vm.adminApproveManagedWithdrawal("wdr_1") { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))

    ok = true
    vm.adminRejectManagedWithdrawal("wdr_1", "reason") { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))

    ok = true
    vm.adminCompleteManagedWithdrawal("wdr_1", "TXN123") { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))

    ok = true
    vm.adminVerifyPublicOrderPayment("ptx_1", true) { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))

    ok = true
    vm.adminToggleUserFreeze("target_uid", true) { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))

    ok = true
    vm.adminUpdateAppConfiguration(AppConfiguration(minWithdrawalInr = 999.0)) { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))
    assertEquals(500.0, vm.uiState.value.appConfiguration.minWithdrawalInr, 0.01)

    ok = true
    vm.adminReviewReferral("ref_1", true) { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))

    ok = true
    vm.resetTeamData { b, m -> ok = b; msg = m }
    advanceUntilIdle()
    assertFalse(ok)
    assertTrue(msg.contains("Unauthorized"))

    // Owner role succeeds on owner configuration & freeze controls
    db.updateSnapshot(limitedRec.snapshot.copy(role = AccountRole.OWNER))
    vm.loginWithPassword(mobile, "StrongPass9", vm.uiState.value.loginPuzzle.answer.toString()) { _, _ -> }
    advanceUntilIdle()
    assertTrue(vm.uiState.value.isOwnerAdmin)

    var ownerConfigOk = false
    vm.adminUpdateAppConfiguration(AppConfiguration(minWithdrawalInr = 750.0)) { b, _ -> ownerConfigOk = b }
    advanceUntilIdle()
    assertTrue(ownerConfigOk)
    assertEquals(750.0, vm.uiState.value.appConfiguration.minWithdrawalInr, 0.01)
  }

  @Test
  fun existingUserLogin_preservesOriginalUidBalanceOrdersAndPreventsDuplicateRegistration() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    val mobile = "+919876500333"
    vm.registerAccount(
      fullName = "Priya Nair",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val originalUid = vm.uiState.value.activeUserId
    assertTrue(originalUid.isNotBlank())
    assertEquals(200.0, vm.uiState.value.previewBalanceInr, 0.01)

    // Create an order and verify points redemption -> balance becomes ₹300
    vm.receivePaymentSectionOrder(getPaymentSectionOrders(0).first()) {}
    advanceUntilIdle()
    val originalOrderCode = vm.uiState.value.orders.first().orderCode
    authService.awardVerifiedDepositPoints(originalUid, "dep-orig-1", 500000.0, "DEP-O1", "Verified")
    vm.loginWithPassword(mobile, "StrongPass9", vm.uiState.value.loginPuzzle.answer.toString()) { _, _ -> }
    advanceUntilIdle()
    vm.redeemPoints(10000, requestId = "rdm-orig-1") { _, _ -> }
    advanceUntilIdle()
    assertEquals(300.0, vm.uiState.value.previewBalanceInr, 0.01)

    // Duplicate registration with same mobile must fail and notify already exists
    vm.logout()
    advanceUntilIdle()
    assertFalse(vm.uiState.value.isAuthenticated)
    assertTrue(vm.uiState.value.orders.isEmpty())

    var dupExistsMobile = ""
    var dupOk = true
    var dupMsg = ""
    vm.registerAccount(
      fullName = "Duplicate Attempt",
      fullMobile = mobile,
      password = "StrongPass9",
      confirmPassword = "StrongPass9",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
      onAlreadyExists = { dupExistsMobile = it },
    ) { ok, msg ->
      dupOk = ok
      dupMsg = msg
    }
    advanceUntilIdle()
    assertEquals(mobile, dupExistsMobile)
    assertFalse(dupOk)
    assertTrue(dupMsg.contains("already", ignoreCase = true))

    // Logging in restores original UID, ₹300 balance, original order, and only 1 reg cashback tx
    var loginOk = false
    vm.loginWithPassword(mobile, "StrongPass9", vm.uiState.value.loginPuzzle.answer.toString()) { ok, _ ->
      loginOk = ok
    }
    advanceUntilIdle()
    assertTrue(loginOk)
    assertEquals(originalUid, vm.uiState.value.activeUserId)
    assertEquals(300.0, vm.uiState.value.previewBalanceInr, 0.01)
    assertEquals(1, vm.uiState.value.orders.count { it.orderCode == originalOrderCode })
    assertEquals(1, vm.uiState.value.transactions.count { it.title == REGISTRATION_CASHBACK_TITLE })
  }

  @Test
  fun registrationOtpSwitch_bypassesOtpWhenDisabledAndEnforcesWhenEnabled() = runTest {
    assertFalse(REGISTRATION_OTP_REQUIRED)
    val db = InMemoryAuthDatabaseBackend()
    val smsSpy = SpySmsOtpGateway()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = smsSpy,
        ioDispatcher = testDispatcher,
      )
    val vm =
      PnpPayViewModel(
        enableCountdownTicker = false,
        authAccountService = authService,
      )

    // With default REGISTRATION_OTP_REQUIRED = false, registration succeeds without OTP even when SMS gateway is configured
    val mobileNoOtp = "+919800011122"
    var regOk = false
    vm.registerAccount(
      fullName = "No Otp User",
      fullMobile = mobileNoOtp,
      password = "Password123",
      confirmPassword = "Password123",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { ok, _ -> regOk = ok }
    advanceUntilIdle()
    assertTrue(regOk)
    assertTrue(vm.uiState.value.isAuthenticated)
    assertEquals(PUBLIC_INVITATION_LINK, vm.uiState.value.profile.invitationLink)

    // Immediate logout & password login works cleanly
    vm.logout()
    advanceUntilIdle()
    var loginOk = false
    vm.loginWithPassword(mobileNoOtp, "Password123", vm.uiState.value.loginPuzzle.answer.toString()) { ok, _ ->
      loginOk = ok
    }
    advanceUntilIdle()
    assertTrue(loginOk)
    assertTrue(vm.uiState.value.isAuthenticated)

    // Flipping switch to requireOtp = true immediately enforces OTP again
    vm.logout()
    advanceUntilIdle()
    var enforcedOk = true
    var enforcedMsg = ""
    vm.registerAccountWithOtpSetting(
      fullName = "Otp Enforced",
      fullMobile = "+919800011133",
      password = "Password123",
      confirmPassword = "Password123",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
      requireOtp = true,
    ) { ok, msg ->
      enforcedOk = ok
      enforcedMsg = msg
    }
    advanceUntilIdle()
    assertFalse(enforcedOk)
    assertTrue(enforcedMsg.contains("OTP", ignoreCase = true))
  }

  @Test
  fun uniqueInviteCodes_generatedPerAccountAndRejectInvalidOrDuplicateReferrals() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)

    // Invalid / non-existent referral code MUST be rejected before creating an account
    var badRefOk = true
    var badRefMsg = ""
    vm.registerAccount(
      fullName = "Invalid Ref",
      fullMobile = "+919812300001",
      password = "Password123",
      confirmPassword = "Password123",
      otpCode = "",
      referralCode = "PNP-DOES-NOT-EXIST",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { ok, msg ->
      badRefOk = ok
      badRefMsg = msg
    }
    advanceUntilIdle()
    assertFalse(badRefOk)
    assertTrue(badRefMsg.contains("Invalid referral", ignoreCase = true))
    assertFalse(authService.isMobileRegistered("+919812300001"))

    // Register multiple users and verify every Invite Code is distinct and non-placeholder
    val generatedCodes = mutableSetOf<String>()
    val firstMobile = "+919812300010"
    vm.registerAccount(
      fullName = "Referrer One",
      fullMobile = firstMobile,
      password = "Password123",
      confirmPassword = "Password123",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val firstCode = vm.uiState.value.profile.invitationCode
    val firstUid = vm.uiState.value.activeUserId
    assertTrue(firstCode.startsWith("PNP-"))
    assertNotEquals("PNP-8492-INV", firstCode)
    generatedCodes.add(firstCode)

    vm.logout()
    advanceUntilIdle()

    for (idx in 2..12) {
      val m = "+9198123000${10 + idx}"
      var okRes = false
      vm.registerAccount(
        fullName = "User $idx",
        fullMobile = m,
        password = "Password123",
        confirmPassword = "Password123",
        otpCode = "",
        referralCode = firstCode,
        puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
      ) { ok, _ -> okRes = ok }
      advanceUntilIdle()
      assertTrue(okRes)
      assertEquals(firstUid, vm.uiState.value.referredByUserId)
      assertEquals(firstCode, vm.uiState.value.referredByCode)
      assertEquals(PUBLIC_INVITATION_LINK, vm.uiState.value.profile.invitationLink)
      assertTrue("Duplicate invite code generated!", generatedCodes.add(vm.uiState.value.profile.invitationCode))
      vm.logout()
      advanceUntilIdle()
    }
    assertEquals(12, generatedCodes.size)

    // Duplicate referral linking on existing referred account & self-referral blocked
    val secondUid = db.getAccountByMobile("+919812300012")!!.userId
    val dupLink = authService.linkReferralOnSignedInAccount(secondUid, firstCode)
    assertTrue(dupLink is com.example.data.ReferralLinkResult.Rejected)

    val selfLink = authService.linkReferralOnSignedInAccount(firstUid, firstCode)
    assertTrue(selfLink is com.example.data.ReferralLinkResult.Rejected)
  }

  @Test
  fun depositsWorkWithUnverifiedAndExpiredUpi_whileBalanceWaitForVerifiedApproval() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val walletService = DefaultWalletService(ioDispatcher = testDispatcher)
    val vm =
      PnpPayViewModel(
        enableCountdownTicker = false,
        authAccountService = authService,
        walletService = walletService,
      )
    vm.registerAccount(
      fullName = "Deposit Member",
      fullMobile = "+919822211100",
      password = "Password123",
      confirmPassword = "Password123",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { _, _ -> }
    advanceUntilIdle()
    val startingBalance = vm.uiState.value.previewBalanceInr
    assertEquals(200.0, startingBalance, 0.01)

    // Add an unverified UPI ID
    var saveUpiOk = false
    vm.saveUpiAccount(UpiProvider.PHONEPE, "unverified@ybl") { ok, _ -> saveUpiOk = ok }
    advanceUntilIdle()
    assertTrue(saveUpiOk)
    assertFalse(vm.uiState.value.upiAccounts.first().isVerified)

    // Create INR deposit order & receive payment section order & Wallet Pay In WITHOUT verifying UPI
    val sectionOrder = getPaymentSectionOrders(0).first()
    val customOrderAmount = if (sectionOrder.amount == 2000.0) 2500.0 else 2000.0
    var inrOrderMsg = ""
    vm.createNewPreviewOrder(customOrderAmount) { inrOrderMsg = it }
    advanceUntilIdle()
    assertTrue("Expected created message but got: $inrOrderMsg", inrOrderMsg.contains("created", ignoreCase = true))

    var sectionMsg = ""
    vm.receivePaymentSectionOrder(sectionOrder) { sectionMsg = it }
    advanceUntilIdle()
    assertTrue("Expected received message but got: $sectionMsg", sectionMsg.contains("received", ignoreCase = true))

    var payInOk = false
    vm.submitWalletDeposit(500.0, onRedirectUrl = {}) { ok, _ -> payInOk = ok }
    advanceUntilIdle()
    assertTrue(payInOk)

    // Balance must NOT increase until verified payment settlement
    assertEquals(startingBalance, vm.uiState.value.previewBalanceInr, 0.01)

    // Expired verified UPI account check: deposits remain allowed while expired UPI is still rejected for payouts
    val expiredUpi =
      UpiAccount(
        id = "upi-expired",
        provider = UpiProvider.GOOGLE_PAY,
        upiId = "expired@okicici",
        isVerified = true,
        isEnabled = true,
        verifiedAtEpochMs = System.currentTimeMillis() - 120_000L,
        verificationExpiresAtEpochMs = System.currentTimeMillis() - 60_000L,
      )
    assertTrue(expiredUpi.isExpired(System.currentTimeMillis()))
    assertFalse(expiredUpi.isActiveAndVerified(System.currentTimeMillis()))

    var secondPayInOk = false
    vm.submitWalletDeposit(750.0, onRedirectUrl = {}) { ok, _ -> secondPayInOk = ok }
    advanceUntilIdle()
    assertTrue(secondPayInOk)
    assertEquals(startingBalance, vm.uiState.value.previewBalanceInr, 0.01)

    // After earning verified points->INR above ₹500, Payout MUST still require verified UPI
    val uid = vm.uiState.value.activeUserId
    authService.awardVerifiedDepositPoints(uid, "dep-pts-1", 500000.0, "DEP-P1", "Verified")
    vm.loginWithPassword("+919822211100", "Password123", vm.uiState.value.loginPuzzle.answer.toString()) { _, _ -> }
    advanceUntilIdle()
    vm.redeemPoints(50000, requestId = "rdm-pts-1") { _, _ -> }
    advanceUntilIdle()
    assertTrue(vm.uiState.value.previewBalanceInr >= 600.0)

    var payoutOk = true
    var payoutMsg = ""
    vm.submitWalletPayout(600.0, vm.uiState.value.upiAccounts.first().id) { ok, msg ->
      payoutOk = ok
      payoutMsg = msg
    }
    advanceUntilIdle()
    assertFalse(payoutOk)
    assertTrue("Expected UPI verification error but got: $payoutMsg", payoutMsg.contains("verified", ignoreCase = true))
  }

  @Test
  fun upiSixStateLifecycle_and_serviceUnavailablePreservesUnverifiedPayoutBlock() = runTest {
    val nowMs = 1_765_000_000_000L
    val notVerified = UpiAccount(id = "u1", provider = UpiProvider.PHONEPE, upiId = "a@ybl")
    assertEquals(UpiVerificationStatus.NOT_VERIFIED, notVerified.resolvedVerificationStatus(nowMs))
    assertFalse(notVerified.isExpired(nowMs))
    assertFalse(notVerified.isActiveAndVerified(nowMs))

    val unavailable =
      notVerified.copy(
        verificationStatus = UpiVerificationStatus.SERVICE_UNAVAILABLE,
        isVerified = false,
      )
    assertEquals(UpiVerificationStatus.SERVICE_UNAVAILABLE, unavailable.resolvedVerificationStatus(nowMs))
    assertFalse(unavailable.isActiveAndVerified(nowMs))

    val expired =
      UpiAccount(
        id = "u2",
        provider = UpiProvider.MOBIKWIK,
        upiId = "exp@ikwik",
        isVerified = true,
        isEnabled = true,
        verifiedAtEpochMs = nowMs - 10_000L,
        verificationExpiresAtEpochMs = nowMs - 1L,
      )
    assertEquals(UpiVerificationStatus.REVERIFICATION_REQUIRED, expired.resolvedVerificationStatus(nowMs))
    assertFalse(expired.isActiveAndVerified(nowMs))

    val verified =
      UpiAccount(
        id = "u3",
        provider = UpiProvider.GOOGLE_PAY,
        upiId = "ok@okaxis",
        isVerified = true,
        verificationStatus = UpiVerificationStatus.VERIFIED,
        isEnabled = true,
        verifiedAtEpochMs = nowMs - 1_000L,
        verificationExpiresAtEpochMs = nowMs + 60_000L,
      )
    assertEquals(UpiVerificationStatus.VERIFIED, verified.resolvedVerificationStatus(nowMs))
    assertTrue(verified.isActiveAndVerified(nowMs))

    // Round-trip serialization preserves UpiVerificationStatus & ReferralRecord audit trail fields
    val refRecord =
      ReferralRecord(
        referralId = "ref_bob",
        referrerUserId = "PNP-ALICE",
        referrerCode = "PNP-ALICE-INV",
        referrerName = "Alice Referrer",
        referrerNormalizedMobile = "+919811122233",
        referredUserId = "PNP-BOB",
        referredDisplayName = "Bob User",
        referredNormalizedMobile = "+919822233344",
        referralDate = "2026-12-09 12:00",
        createdAtEpochMs = nowMs,
        updatedAtEpochMs = nowMs,
        referralType = "Deposit Qualification (₹10,000 -> ₹400)",
        status = ReferralStatus.BONUS_CREDITED,
        bonusCredited = true,
        bonusTransactionId = "refbonus_ref_bob",
        reviewHistory =
          listOf(
            ReferralReviewHistoryEntry(
              action = "Referral Linked",
              actorEmail = "PNP-BOB",
              note = "Linked via App Link",
              timestampLabel = "2026-12-09 12:00",
              timestampEpochMs = nowMs,
            ),
            ReferralReviewHistoryEntry(
              action = "₹400 Bonus Credited",
              actorEmail = "SYSTEM",
              note = "Credited ₹400",
              timestampLabel = "2026-12-09 12:15",
              timestampEpochMs = nowMs + 900_000L,
            ),
          ),
      )
    val baseAccount =
      AccountSnapshot(
        userId = "PNP-ALICE",
        normalizedMobile = "+919811122233",
        profile = UserProfile(userId = "PNP-ALICE", displayName = "Alice Referrer"),
        upiAccounts = listOf(unavailable, verified),
      )
    val payload =
      AccountSnapshotSerializer.AccountDatabasePayload(
        mobileToUserId = mapOf("+919811122233" to "PNP-ALICE"),
        accounts =
          mapOf(
            "PNP-ALICE" to
              com.example.data.StoredAccountRecord(
                userId = "PNP-ALICE",
                normalizedMobile = "+919811122233",
                passwordHash = "hash",
                snapshot = baseAccount,
              )
          ),
        referralRecords = mapOf("ref_bob" to refRecord),
      )
    val decoded = AccountSnapshotSerializer.decodeDatabase(AccountSnapshotSerializer.encodeDatabase(payload))!!
    val decodedUpi = decoded.accounts["PNP-ALICE"]!!.snapshot.upiAccounts
    assertEquals(UpiVerificationStatus.SERVICE_UNAVAILABLE, decodedUpi.first().verificationStatus)
    val decodedRef = decoded.referralRecords["ref_bob"]!!
    assertEquals("Alice Referrer", decodedRef.referrerName)
    assertEquals("+919811122233", decodedRef.referrerNormalizedMobile)
    assertEquals(2, decodedRef.reviewHistory.size)
    assertEquals("₹400 Bonus Credited", decodedRef.reviewHistory[1].action)
  }

  @Test
  fun referralAuditTrail_and_adminSearchMatchNameMobileAndBonusTxId() = runTest {
    val db = InMemoryAuthDatabaseBackend()
    val authService =
      DefaultAuthAccountService(
        database = db,
        smsGateway = UnconfiguredSmsOtpGateway(),
        ioDispatcher = testDispatcher,
      )
    val vm = PnpPayViewModel(enableCountdownTicker = false, authAccountService = authService)
    val puzzleAns = { vm.uiState.value.registerPuzzle.answer.toString() }

    vm.registerAccount("Alice AdminRef", "+919811100001", "StrongPass9", "StrongPass9", "", "", puzzleAns()) { _, _ -> }
    advanceUntilIdle()
    val aliceUid = vm.uiState.value.activeUserId
    val aliceCode = vm.uiState.value.profile.invitationCode
    vm.logout()
    advanceUntilIdle()

    vm.registerAccount("Bob Member", "+919811100002", "StrongPass9", "StrongPass9", "", aliceCode, puzzleAns()) { _, _ -> }
    advanceUntilIdle()
    val bobUid = vm.uiState.value.activeUserId

    vm.recordVerifiedDepositForReferralForUser(bobUid, "dep-audit-1", 10000.0, TxStatus.SUCCESS)
    advanceUntilIdle()

    val aliceRefs = db.getReferralsForReferrer(aliceUid)
    assertEquals(1, aliceRefs.size)
    val settled = aliceRefs.first()
    assertEquals("Alice AdminRef", settled.referrerName)
    assertEquals("+919811100001", settled.referrerNormalizedMobile)
    assertTrue(settled.bonusCredited)
    assertTrue(settled.reviewHistory.any { it.action == "Referral Linked" })
    assertTrue(settled.reviewHistory.any { it.action == "Target ₹10,000 Reached" })
    assertTrue(settled.reviewHistory.any { it.action == "₹400 Bonus Credited" })

    // Verify search filter matches by referrer name, referrer mobile, and bonus TXID
    assertEquals(
      1,
      com.example.data.filterReferralsForAdmin(
        aliceRefs,
        com.example.model.AdminReferralFilter.BONUS_CREDITED,
        "Alice AdminRef",
      ).size,
    )
    assertEquals(
      1,
      com.example.data.filterReferralsForAdmin(
        aliceRefs,
        com.example.model.AdminReferralFilter.ALL,
        "9811100001",
      ).size,
    )
    assertEquals(
      1,
      com.example.data.filterReferralsForAdmin(
        aliceRefs,
        com.example.model.AdminReferralFilter.ALL,
        settled.bonusTransactionId ?: "refbonus",
      ).size,
    )
  }
}


