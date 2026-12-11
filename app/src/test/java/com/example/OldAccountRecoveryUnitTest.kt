package com.example

import android.content.Context
import android.content.ContextWrapper
import com.example.data.AccountSnapshot
import com.example.data.AuthCrypto
import com.example.data.DefaultAccountProvisioner
import com.example.data.DefaultAuthAccountService
import com.example.data.FrontendPreferences
import com.example.data.OtpPurpose
import com.example.data.PersistedAuthDatabaseBackend
import com.example.data.PnpPreferencesRepository
import com.example.data.SmsOtpGateway
import com.example.firebase.AccountRecoveryNotFoundException
import com.example.firebase.AccountRecoveryUnavailableException
import com.example.firebase.FirestoreIdentityLink
import com.example.firebase.FirestoreUserAccount
import com.example.firebase.IdentityConflictException
import com.example.firebase.LinkedSubcollectionHistory
import com.example.firebase.PnpFirestoreRepository
import com.example.model.CurrencyType
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.OrderStatus
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.model.UpiAccount
import com.example.model.UpiProvider
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtDepositStage
import com.example.model.UsdtNetwork
import com.example.model.UserProfile
import com.example.model.WithdrawalMethodOption
import com.example.model.WithdrawalRecord
import com.example.model.WithdrawalStatusStage
import com.example.viewmodel.PnpPayViewModel
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import sun.misc.Unsafe

@OptIn(ExperimentalCoroutinesApi::class)
class OldAccountRecoveryUnitTest {

  private val testDispatcher = StandardTestDispatcher()

  private class StubContext : ContextWrapper(null)

  private fun createStubContext(): Context {
    val field = Unsafe::class.java.getDeclaredField("theUnsafe")
    field.isAccessible = true
    val unsafe = field.get(null) as Unsafe
    return unsafe.allocateInstance(StubContext::class.java) as Context
  }

  private class InMemoryPrefsRepo(context: Context) : PnpPreferencesRepository(context) {
    private val state = MutableStateFlow(FrontendPreferences())
    override val preferencesFlow: Flow<FrontendPreferences> = state.asStateFlow()

    var legacyFlatData: LegacyFlatAccountData? = null
    var accountsDbJson: String? = null
    var savedActiveUid: String? = null
    var savedAuthenticated: Boolean = false

    override suspend fun saveActiveSession(userId: String?, isAuthenticated: Boolean) {
      savedActiveUid = userId
      savedAuthenticated = isAuthenticated
      state.value = state.value.copy(activeUserId = userId, isAuthenticated = isAuthenticated)
    }

    override suspend fun savePreferredCurrency(currency: CurrencyType) {
      state.value = state.value.copy(preferredCurrency = currency)
    }

    override suspend fun savePreferredScoreTier(tier: String) {
      state.value = state.value.copy(preferredScoreTier = tier)
    }

    override suspend fun savePendingReferralAttribution(attribution: com.example.model.PendingReferralAttribution?) {
      state.value = state.value.copy(pendingReferralAttribution = attribution)
    }

    override suspend fun readLegacyFlatAccountData(): LegacyFlatAccountData? = legacyFlatData

    override suspend fun readAccountsDatabaseJson(): String? = accountsDbJson

    override suspend fun writeAccountsDatabaseJson(json: String) {
      accountsDbJson = json
    }
  }

  private class CapturingSmsOtpGateway : SmsOtpGateway {
    override val isConfigured: Boolean = true
    override val providerRequirementMessage: String = ""
    val sentOtps = mutableMapOf<Pair<String, OtpPurpose>, String>()

    override suspend fun deliverOtp(mobile: String, otpCode: String, purpose: OtpPurpose): Result<Unit> {
      sentOtps[mobile to purpose] = otpCode
      return Result.success(Unit)
    }
  }

  /**
   * Exercises the real recovery logic inside [PnpFirestoreRepository.resolveOrRecoverUserAccount]
   * and [PnpFirestoreRepository.lookupCanonicalAccountForRecovery] against deterministic in-memory
   * Firestore document/subcollection storage without requiring live Firebase network calls.
   */
  private class FakeRecoveryFirestoreRepository(
    var fakeAuthUid: String? = "new-firebase-uid-999",
  ) : PnpFirestoreRepository(
    dbProvider = { error("Direct Firestore client should not be touched by fake hooks") },
    authProvider = { error("Direct FirebaseAuth should not be touched by fake hooks") },
  ) {

    val users = linkedMapOf<String, FirestoreUserAccount>()
    val identityLinks = linkedMapOf<Pair<String, String>, FirestoreIdentityLink>()
    val subcollections = linkedMapOf<Pair<String, String>, MutableMap<String, MutableMap<String, Any>>>()
    val linkedHistories = linkedMapOf<String, LinkedSubcollectionHistory>()
    var transientUserLookupFailureUids = mutableSetOf<String>()
    var initCallsCount = 0
    var createdNewAccount: FirestoreUserAccount? = null
    val copiedDocIds = mutableListOf<Triple<String, String, String>>() // source, target, subcol

    override fun currentAuthenticatedUid(): String? = fakeAuthUid

    override suspend fun fetchUserAccountDocForRecovery(targetUid: String): UserDocLookupOutcome {
      if (targetUid in transientUserLookupFailureUids) {
        return UserDocLookupOutcome.Unavailable(
          FirebaseFirestoreException("Simulated network unavailable", FirebaseFirestoreException.Code.UNAVAILABLE)
        )
      }
      val found = users[targetUid] ?: return UserDocLookupOutcome.NotFound
      return UserDocLookupOutcome.Found(found)
    }

    override suspend fun fetchIdentityLinkOutcome(
      identityType: String,
      normalizedValue: String?,
    ): IdentityLinkLookupOutcome {
      val cleanVal = normalizedValue?.trim()?.takeIf { it.isNotEmpty() } ?: return IdentityLinkLookupOutcome.NotFound
      val found =
        identityLinks[identityType.lowercase() to cleanVal]
          ?: identityLinks[identityType.lowercase() to cleanVal.lowercase()]
          ?: return IdentityLinkLookupOutcome.NotFound
      return IdentityLinkLookupOutcome.Found(found)
    }

    override suspend fun updateUserIdentityMetadata(targetUid: String, updates: Map<String, Any>) {
      val existing = users[targetUid] ?: return
      @Suppress("UNCHECKED_CAST")
      val updatedLinked = (updates["linkedUids"] as? List<String>) ?: existing.linkedUids
      users[targetUid] =
        existing.copy(
          email = (updates["email"] as? String) ?: existing.email,
          mobileNumber = (updates["mobileNumber"] as? String) ?: existing.mobileNumber,
          linkedUids = updatedLinked,
        )
    }

    override suspend fun createClonedUserAccountDoc(
      targetUid: String,
      createMap: Map<String, Any>,
      sourceUid: String,
    ) {
      val src = users[sourceUid]
      @Suppress("UNCHECKED_CAST")
      val linked = (createMap["linkedUids"] as? List<String>) ?: listOf(sourceUid, targetUid)
      val cloned =
        (src ?: FirestoreUserAccount()).copy(
          uid = targetUid,
          email = (createMap["email"] as? String) ?: src?.email,
          mobileNumber = (createMap["mobileNumber"] as? String) ?: src?.mobileNumber,
          pnpAccountId = (createMap["pnpAccountId"] as? String) ?: src?.pnpAccountId.orEmpty(),
          balanceInr = (createMap["balanceInr"] as? Number)?.toDouble() ?: (src?.balanceInr ?: 0.0),
          balanceUsdt = (createMap["balanceUsdt"] as? Number)?.toDouble() ?: (src?.balanceUsdt ?: 0.0),
          linkedUids = linked,
          createdAt = (createMap["createdAt"] as? Timestamp) ?: src?.createdAt,
        )
      users[targetUid] = cloned
      if (src != null) {
        users[sourceUid] = src.copy(linkedUids = (src.linkedUids + targetUid).distinct())
      }
    }

    override suspend fun copySubcollectionIfMissing(
      sourceUid: String,
      targetUid: String,
      subcollectionName: String,
    ) {
      val sourceMap = subcollections[sourceUid to subcollectionName] ?: return
      val targetMap = subcollections.getOrPut(targetUid to subcollectionName) { linkedMapOf() }
      for ((docId, data) in sourceMap) {
        if (docId in targetMap) continue
        val copy = LinkedHashMap<String, Any>(data)
        copy["userId"] = targetUid
        targetMap[docId] = copy
        copiedDocIds.add(Triple(sourceUid, targetUid, "$subcollectionName/$docId"))
      }
    }

    override suspend fun publishIdentityLinkForKey(
      identityType: String,
      normalizedValue: String?,
      primaryUid: String,
      pnpAccountId: String,
      linkedUid: String,
      displayName: String,
    ) {
      val cleanVal = normalizedValue?.trim()?.takeIf { it.isNotEmpty() } ?: return
      val key = identityType.lowercase() to cleanVal.lowercase()
      val existing = identityLinks[key]
      identityLinks[key] =
        if (existing == null) {
          FirestoreIdentityLink(
            id = "${identityType}_test",
            identityType = identityType.lowercase(),
            identityKey = cleanVal.lowercase(),
            primaryUid = fakeAuthUid ?: primaryUid,
            pnpAccountId = pnpAccountId,
            linkedUids = listOfNotNull(fakeAuthUid, primaryUid, linkedUid).distinct(),
            displayName = displayName,
          )
        } else {
          existing.copy(linkedUids = (existing.linkedUids + linkedUid).distinct())
        }
    }

    override suspend fun fetchLinkedHistoricalRecords(
      linkedUids: List<String>,
    ): LinkedSubcollectionHistory {
      val mergedOrders = linkedUids.flatMap { linkedHistories[it]?.orders.orEmpty() }
      val mergedDeposits = linkedUids.flatMap { linkedHistories[it]?.usdtDeposits.orEmpty() }
      val mergedWithdrawals = linkedUids.flatMap { linkedHistories[it]?.withdrawals.orEmpty() }
      val mergedTxs = linkedUids.flatMap { linkedHistories[it]?.transactions.orEmpty() }
      val mergedUpis = linkedUids.flatMap { linkedHistories[it]?.upiAccounts.orEmpty() }
      val mergedWallets = linkedUids.flatMap { linkedHistories[it]?.usdtWallets.orEmpty() }
      return LinkedSubcollectionHistory(
        orders = mergedOrders.distinctBy { it.orderCode },
        usdtDeposits = mergedDeposits.distinctBy { it.orderCode.ifBlank { it.id } },
        withdrawals = mergedWithdrawals.distinctBy { it.requestId },
        transactions = mergedTxs.distinctBy { it.id.ifBlank { it.orderCode } },
        upiAccounts = mergedUpis.distinctBy { it.upiId.lowercase() },
        usdtWallets = mergedWallets.distinctBy { "${it.network.name}:${it.walletAddress.lowercase()}" },
      )
    }

    override suspend fun ensureUserAccountInitialized(
      snapshot: AccountSnapshot,
      email: String?,
    ): Result<FirestoreUserAccount> {
      initCallsCount += 1
      val uid = currentAuthenticatedUid() ?: return Result.failure(IllegalStateException("Unauthenticated"))
      val created =
        FirestoreUserAccount(
          uid = uid,
          displayName = snapshot.profile.displayName.ifBlank { "PNP Member" },
          email = email,
          mobileNumber = snapshot.normalizedMobile.takeIf { it.isNotBlank() },
          pnpAccountId = snapshot.profile.userId.ifBlank { AuthCrypto.generatePermanentUserId() },
          balanceInr = 200.0,
          balanceUsdt = 1.75,
          registrationCashbackCredited = true,
          linkedUids = listOf(uid),
          createdAt = Timestamp(Date(1_740_000_000_000L)),
        )
      users[uid] = created
      createdNewAccount = created
      return Result.success(created)
    }
  }

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun firestoreRecovery_recoversOldAccountAcrossUidChange_andPreservesAllHistoryAndBalances() = runTest {
    val repo = FakeRecoveryFirestoreRepository(fakeAuthUid = "firebase-new-uid-002")

    val originalCreatedAt = Timestamp(Date(1_700_123_456_000L))
    val oldUid = "firebase-old-uid-001"
    val oldAccount =
      FirestoreUserAccount(
        uid = oldUid,
        displayName = "Rajesh Kumar",
        email = "rajesh@example.com",
        mobileNumber = "+919876543210",
        pnpAccountId = "PNP-ORIG7788",
        balanceInr = 45250.75,
        balanceUsdt = 396.94,
        currentScore = 840.0,
        coins = 120.0,
        totalDepositsInr = 50000.0,
        registrationCashbackCredited = true,
        linkedUids = listOf(oldUid),
        createdAt = originalCreatedAt,
      )
    repo.users[oldUid] = oldAccount
    // Stored under legacy unprefixed 10-digit candidate key to verify multi-candidate mobile lookup
    repo.identityLinks["mobile" to "9876543210"] =
      FirestoreIdentityLink(
        id = "mobile_legacy",
        identityType = "mobile",
        identityKey = "9876543210",
        primaryUid = oldUid,
        pnpAccountId = "PNP-ORIG7788",
        linkedUids = listOf(oldUid),
        displayName = "Rajesh Kumar",
      )

    // Pre-existing subcollections on old UID + partial transaction already in target UID
    repo.subcollections[oldUid to "orders"] =
      linkedMapOf("ORD-101" to linkedMapOf("userId" to oldUid, "orderCode" to "ORD-101", "inrAmount" to 5000.0))
    repo.subcollections[oldUid to "withdrawals"] =
      linkedMapOf("WD-201" to linkedMapOf("userId" to oldUid, "requestId" to "WD-201", "amount" to 2500.0))
    repo.subcollections[oldUid to "transactions"] =
      linkedMapOf(
        "TX-KEEP" to linkedMapOf("userId" to oldUid, "orderCode" to "ORD-000", "title" to "Old Version"),
        "TX-101" to linkedMapOf("userId" to oldUid, "orderCode" to "ORD-101", "title" to "Recovered Deposit"),
      )
    repo.subcollections["firebase-new-uid-002" to "transactions"] =
      linkedMapOf("TX-KEEP" to linkedMapOf("userId" to "firebase-new-uid-002", "orderCode" to "ORD-000", "title" to "Existing Target Version"))

    val recoveryDescriptor =
      AccountSnapshot(
        userId = "firebase-new-uid-002",
        normalizedMobile = "+919876543210",
        profile = UserProfile(userId = "", displayName = "Rajesh Kumar"),
      )

    val result =
      repo.resolveOrRecoverUserAccount(
        snapshot = recoveryDescriptor,
        email = null,
        allowCreateNewAccount = false,
      )

    assertTrue("Expected recovery to succeed: $result", result.isSuccess)
    val recovered = result.getOrThrow()
    assertEquals("PNP-ORIG7788", recovered.pnpAccountId)
    assertEquals(originalCreatedAt, recovered.createdAt)
    assertEquals(45250.75, recovered.balanceInr, 0.001)
    assertEquals(396.94, recovered.balanceUsdt, 0.001)
    assertEquals(0, repo.initCallsCount)
    assertTrue(oldUid in recovered.linkedUids)
    assertTrue("firebase-new-uid-002" in recovered.linkedUids)

    // Existing doc in target subcollection was NOT overwritten, while missing docs DID copy over!
    val targetTxs = repo.subcollections["firebase-new-uid-002" to "transactions"]!!
    assertEquals("Existing Target Version", targetTxs["TX-KEEP"]!!["title"])
    assertNotNull(targetTxs["TX-101"])
    assertNotNull(repo.subcollections["firebase-new-uid-002" to "orders"]!!["ORD-101"])
    assertNotNull(repo.subcollections["firebase-new-uid-002" to "withdrawals"]!!["WD-201"])
  }

  @Test
  fun firestoreRecovery_missingIdentityLink_failsClosedWithoutCreatingNewAccount() = runTest {
    val repo = FakeRecoveryFirestoreRepository(fakeAuthUid = "firebase-login-uid-404")

    val result =
      repo.resolveOrRecoverUserAccount(
        snapshot =
          AccountSnapshot(
            userId = "firebase-login-uid-404",
            normalizedMobile = "+919911223344",
            profile = UserProfile(userId = "", displayName = ""),
          ),
        email = null,
        allowCreateNewAccount = false,
      )

    assertTrue("Expected failure when no account matches", result.isFailure)
    assertTrue(result.exceptionOrNull() is AccountRecoveryNotFoundException)
    assertEquals(0, repo.initCallsCount)
    assertNull(repo.createdNewAccount)
    assertTrue(repo.users.isEmpty())
  }

  @Test
  fun firestoreRecovery_remoteUnavailableAndConflict_failClosedWithoutCreatingEmptyAccount() = runTest {
    // Spin up real HTTP server returning 500 first, then 409 conflict
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var statusCode = 500
    var bodyText = """{"message":"Backend temporarily down"}"""
    server.createContext("/api/auth/recover-identity") { exchange ->
      val bytes = bodyText.toByteArray(Charsets.UTF_8)
      exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.start()
    try {
      val baseUrl = "http://127.0.0.1:${server.address.port}"
      val repo = FakeRecoveryFirestoreRepository(fakeAuthUid = "firebase-uid-http-err")

      val err500 =
        repo.resolveOrRecoverUserAccount(
          snapshot =
            AccountSnapshot(
              userId = "firebase-uid-http-err",
              normalizedMobile = "+919900112233",
              profile = UserProfile(userId = "", displayName = ""),
            ),
          email = null,
          backendBaseUrl = baseUrl,
          idToken = "valid-test-token",
          allowCreateNewAccount = true, // Even with create allowed, 500 MUST fail closed!
        )
      assertTrue(err500.isFailure)
      assertTrue(err500.exceptionOrNull() is AccountRecoveryUnavailableException)
      assertEquals(0, repo.initCallsCount)

      statusCode = 409
      bodyText = """{"message":"Multiple PNP accounts match"}"""
      val err409 =
        repo.resolveOrRecoverUserAccount(
          snapshot =
            AccountSnapshot(
              userId = "firebase-uid-http-err",
              normalizedMobile = "+919900112233",
              profile = UserProfile(userId = "", displayName = ""),
            ),
          email = null,
          backendBaseUrl = baseUrl,
          idToken = "valid-test-token",
          allowCreateNewAccount = true,
        )
      assertTrue(err409.isFailure)
      assertTrue(err409.exceptionOrNull() is IdentityConflictException)
      assertEquals(0, repo.initCallsCount)
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun firestoreRecovery_genuinelyNewUser_createsNewAccountWhenAllowed() = runTest {
    val repo = FakeRecoveryFirestoreRepository(fakeAuthUid = "firebase-fresh-uid-007")

    val res =
      repo.resolveOrRecoverUserAccount(
        snapshot =
          AccountSnapshot(
            userId = "firebase-fresh-uid-007",
            normalizedMobile = "+919800001111",
            profile = UserProfile(userId = "PNP-FRESH007", displayName = "Fresh User"),
          ),
        email = "fresh@example.com",
        allowCreateNewAccount = true,
      )

    assertTrue(res.isSuccess)
    assertEquals(1, repo.initCallsCount)
    val created = res.getOrThrow()
    assertEquals("PNP-FRESH007", created.pnpAccountId)
    assertEquals(200.0, created.balanceInr, 0.01)
    assertNotNull(repo.identityLinks["mobile" to "+919800001111"])
    assertNotNull(repo.identityLinks["email" to "fresh@example.com"])
  }

  @Test
  fun persistedBackend_migratesOtpOnlyLegacyUser_guardsEmptyOverwrite_andPersistsRecoveredPnpId() = runTest {
    val prefs = InMemoryPrefsRepo(createStubContext())
    prefs.legacyFlatData =
      PnpPreferencesRepository.LegacyFlatAccountData(
        activeUserId = "PNP-LEGACY-OTP",
        registeredName = "Legacy OTP User",
        registeredMobile = "9876001122",
        registeredPasswordHash = null, // No password hash (legacy OTP-only account!)
        claimedLifetimeRewards = setOf("tier_500"),
        claimedDailyReward = true,
      )

    val backend = PersistedAuthDatabaseBackend(prefs)
    val migrated = backend.getAccountByMobile("+919876001122")
    assertNotNull("Expected OTP-only legacy account to migrate without requiring passwordHash", migrated)
    assertEquals("PNP-LEGACY-OTP", migrated!!.userId)
    assertTrue(migrated.snapshot.claimedDailyReward)

    // Upsert full recovered cloud account (same permanent PNP ID under new Firebase UID)
    val recoveredAt = 1_690_000_000_000L
    val recoveredSnapshot =
      DefaultAccountProvisioner.createNewAccountSnapshot(
        userId = "firebase-uid-recovered-1",
        displayName = "Recovered Cloud Member",
        normalizedMobile = "+919876540000",
        referralCode = "",
        nowEpochMs = recoveredAt,
        grantRegistrationCashback = false,
      ).copy(
        profile = UserProfile(userId = "PNP-CLOUD-OLD99", displayName = "Recovered Cloud Member"),
        previewBalanceInr = 18900.0,
        previewBalanceUsdt = 165.79,
        orders =
          listOf(
            DemoOrder(
              orderCode = "ORD-R1",
              inrAmount = 5000.0,
              rewardAmount = 260.0,
              expirySecondsRemaining = 0,
              instructions = "Completed order",
              payeeAccount = "4797000100100506",
              payeeName = "Pragesh Anuragi",
              ifscCode = "PUNB0479700",
              paymentType = "IMPS/NEFT",
              payoutWallet = "TRC20",
              payoutAccount = "4797000100100506",
              payoutUpi = "rajesh@upi",
              status = OrderStatus.COMPLETED,
              createdAt = "2026-01-10 12:00",
              createdAtEpochMs = recoveredAt,
            )
          ),
        transactions =
          listOf(
            DemoTransaction(
              id = "tx-r1",
              orderCode = "ORD-R1",
              title = "INR Deposit",
              tab = TransactionTab.RECEIVE,
              currency = CurrencyType.INR,
              amount = 18900.0,
              rewardAmount = 0.0,
              date = "2026-01-10 12:00",
              status = TxStatus.SUCCESS,
            )
          ),
        withdrawalRequests =
          listOf(
            WithdrawalRecord(
              id = "wd-r1",
              requestId = "wd-r1",
              mode = WithdrawalMethodOption.INR_AUTO,
              currency = CurrencyType.INR,
              amount = 2000.0,
              amountInrEquivalent = 2000.0,
              destination = "user@upi",
              status = WithdrawalStatusStage.COMPLETED,
              statusMessage = "Paid",
              createdAt = "2026-01-11 10:00",
              createdAtEpochMs = recoveredAt + 1000L,
              qualifyingBonusInr = 0.0,
            )
          ),
        usdtDeposits =
          listOf(
            UsdtDepositRecord(
              id = "dep-r1",
              orderCode = "DEP-R1",
              network = UsdtNetwork.TRON_TRC20,
              recipientAddress = "T123456789012345678901234567890123",
              tokenContract = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t",
              requestedAmountUsdt = 100.0,
              verifiedAmountUsdt = 100.0,
              txHash = "0xabc",
              status = TxStatus.SUCCESS,
              stage = UsdtDepositStage.APPROVED,
              verificationMessage = "Credited",
              createdAt = "2026-01-09 09:00",
              creditedToBalance = true,
            )
          ),
        upiAccounts = listOf(UpiAccount(id = "upi-r1", provider = UpiProvider.PHONEPE, upiId = "rajesh@ybl", isVerified = true)),
      )

    assertTrue(backend.upsertRecoveredAccount(recoveredSnapshot))

    // Reload from JSON store to verify durability across restart
    val reloadedBackend = PersistedAuthDatabaseBackend(prefs)
    val loaded = reloadedBackend.getAccountByMobile("9876540000")!!
    assertEquals("firebase-uid-recovered-1", loaded.userId)
    assertEquals("PNP-CLOUD-OLD99", loaded.snapshot.profile.userId)
    assertEquals(recoveredAt, loaded.snapshot.createdAtEpochMs)
    assertEquals(18900.0, loaded.snapshot.previewBalanceInr, 0.01)
    assertEquals(1, loaded.snapshot.orders.size)
    assertEquals(1, loaded.snapshot.transactions.size)
    assertEquals(1, loaded.snapshot.withdrawalRequests.size)
    assertEquals(1, loaded.snapshot.usdtDeposits.size)

    // Attempting to overwrite with an effectively empty snapshot MUST be rejected
    val wipedSnapshot =
      AccountSnapshot(
        userId = "firebase-uid-recovered-1",
        normalizedMobile = "+919876540000",
        profile = UserProfile(userId = "firebase-uid-recovered-1"),
        createdAtEpochMs = System.currentTimeMillis(),
      )
    assertFalse(reloadedBackend.updateSnapshot(wipedSnapshot))
    val stillIntact = reloadedBackend.getAccountByUserId("firebase-uid-recovered-1")!!.snapshot
    assertEquals("PNP-CLOUD-OLD99", stillIntact.profile.userId)
    assertEquals(recoveredAt, stillIntact.createdAtEpochMs)
    assertEquals(18900.0, stillIntact.previewBalanceInr, 0.01)

    // Attempting to overwrite same mobile with a conflicting PNP ID MUST be blocked
    val conflicting =
      recoveredSnapshot.copy(
        userId = "firebase-uid-other-2",
        profile = UserProfile(userId = "PNP-DIFFERENT-999"),
      )
    assertFalse(reloadedBackend.upsertRecoveredAccount(conflicting))
  }

  @Test
  fun viewModel_otpLogin_doesNotCreateNewAccountOnMissing_andPreservesPnpIdAndHistoryAcrossPersist() = runTest {
    val prefs = InMemoryPrefsRepo(createStubContext())
    val backend = PersistedAuthDatabaseBackend(prefs, cpuDispatcher = testDispatcher)
    val smsGateway = CapturingSmsOtpGateway()
    val authService =
      DefaultAuthAccountService(
        database = backend,
        smsGateway = smsGateway,
        ioDispatcher = testDispatcher,
      )
    val vm =
      PnpPayViewModel(
        prefsRepository = prefs,
        enableCountdownTicker = false,
        authAccountService = authService,
        firebaseAuthProvider = { null },
      )
    advanceUntilIdle()

    // 1. Unknown number OTP login fails closed and does NOT create an empty account
    var unknownLoginOk = true
    var unknownLoginMsg = ""
    vm.loginWithOtp(
      fullMobile = "+919811112222",
      otpCode = "123456",
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { ok, msg ->
      unknownLoginOk = ok
      unknownLoginMsg = msg
    }
    advanceUntilIdle()
    assertFalse(unknownLoginOk)
    assertTrue(unknownLoginMsg.isNotBlank())
    assertFalse(vm.uiState.value.isAuthenticated)
    assertNull(authService.getAccountSnapshotByMobile("+919811112222"))

    // 2. Existing user with Firebase-UID key and permanent PNP ID recovers cleanly and stays intact after saves
    val originalCreatedMs = 1_685_000_000_000L
    val oldMobile = "+919833334444"
    val oldSnapshot =
      DefaultAccountProvisioner.createNewAccountSnapshot(
        userId = "firebase-uid-abc",
        displayName = "Anita Verma",
        normalizedMobile = oldMobile,
        referralCode = "",
        nowEpochMs = originalCreatedMs,
        grantRegistrationCashback = true,
      ).copy(
        profile = UserProfile(userId = "PNP-ANITA-01", displayName = "Anita Verma"),
        previewBalanceInr = 9500.0,
        previewBalanceUsdt = 83.33,
        orders =
          listOf(
            DemoOrder(
              orderCode = "ORD-A1",
              inrAmount = 3000.0,
              rewardAmount = 156.0,
              expirySecondsRemaining = 0,
              instructions = "Completed order",
              payeeAccount = "4797000100100506",
              payeeName = "Pragesh Anuragi",
              ifscCode = "PUNB0479700",
              paymentType = "IMPS/NEFT",
              payoutWallet = "TRC20",
              payoutAccount = "4797000100100506",
              payoutUpi = "anita@upi",
              status = OrderStatus.COMPLETED,
              createdAt = "2026-01-12 08:30",
              createdAtEpochMs = originalCreatedMs,
            )
          ),
        withdrawalRequests =
          listOf(
            WithdrawalRecord(
              id = "wd-a1",
              requestId = "wd-a1",
              mode = WithdrawalMethodOption.INR_AUTO,
              currency = CurrencyType.INR,
              amount = 1500.0,
              amountInrEquivalent = 1500.0,
              destination = "anita@upi",
              status = WithdrawalStatusStage.COMPLETED,
              statusMessage = "Paid",
              createdAt = "2026-01-12 09:00",
              createdAtEpochMs = originalCreatedMs + 1000L,
              qualifyingBonusInr = 0.0,
            )
          ),
      )
    assertTrue(authService.upsertRecoveredAccount(oldSnapshot))

    var sendOk = false
    vm.sendAuthOtp(oldMobile, OtpPurpose.LOGIN) { ok, _ -> sendOk = ok }
    advanceUntilIdle()
    assertTrue(sendOk)
    val sentCode = smsGateway.sentOtps[oldMobile to OtpPurpose.LOGIN]!!

    var loginOk = false
    vm.loginWithOtp(
      fullMobile = oldMobile,
      otpCode = sentCode,
      puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString(),
    ) { ok, _ -> loginOk = ok }
    advanceUntilIdle()
    assertTrue(loginOk)
    assertTrue(vm.uiState.value.isAuthenticated)
    assertEquals("PNP-ANITA-01", vm.uiState.value.profile.userId)
    assertEquals(9500.0, vm.uiState.value.previewBalanceInr, 0.01)
    assertEquals(1, vm.uiState.value.orders.size)
    assertEquals(1, vm.uiState.value.withdrawalRequests.size)

    // Mutate currency preference to trigger buildSnapshotFromState + persistCurrentAccountSnapshot
    vm.setPreferredCurrency(CurrencyType.USDT)
    advanceUntilIdle()

    val savedAfterPersist = backend.getAccountByUserId("firebase-uid-abc")!!.snapshot
    assertEquals("PNP-ANITA-01", savedAfterPersist.profile.userId)
    assertEquals(originalCreatedMs, savedAfterPersist.createdAtEpochMs)
    assertEquals(9500.0, savedAfterPersist.previewBalanceInr, 0.01)
    assertEquals(1, savedAfterPersist.orders.size)
    assertEquals(1, savedAfterPersist.withdrawalRequests.size)
  }

  @Test
  fun viewModel_newUserRegistration_stillWorksCleanly() = runTest {
    val prefs = InMemoryPrefsRepo(createStubContext())
    val smsGateway = CapturingSmsOtpGateway()
    val authService =
      DefaultAuthAccountService(
        database = PersistedAuthDatabaseBackend(prefs, cpuDispatcher = testDispatcher),
        smsGateway = smsGateway,
        ioDispatcher = testDispatcher,
      )
    val vm =
      PnpPayViewModel(
        prefsRepository = prefs,
        enableCountdownTicker = false,
        authAccountService = authService,
        firebaseAuthProvider = { null },
      )
    advanceUntilIdle()

    val newMobile = "+919844445555"
    var otpSent = false
    vm.sendAuthOtp(newMobile, OtpPurpose.REGISTRATION) { ok, _ -> otpSent = ok }
    advanceUntilIdle()
    assertTrue(otpSent)
    val code = smsGateway.sentOtps[newMobile to OtpPurpose.REGISTRATION]!!

    var regOk = false
    var regMsg = ""
    vm.registerAccountWithOtpSetting(
      fullName = "Brand New User",
      fullMobile = newMobile,
      password = "NewUserPass9",
      confirmPassword = "NewUserPass9",
      otpCode = code,
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
      requireOtp = true,
    ) { ok, msg ->
      regOk = ok
      regMsg = msg
    }
    advanceUntilIdle()

    assertTrue("Registration failed: $regMsg", regOk)
    assertTrue(vm.uiState.value.isAuthenticated)
    assertTrue(vm.uiState.value.profile.userId.startsWith("PNP-"))
    assertEquals(200.0, vm.uiState.value.previewBalanceInr, 0.01)
  }
}
