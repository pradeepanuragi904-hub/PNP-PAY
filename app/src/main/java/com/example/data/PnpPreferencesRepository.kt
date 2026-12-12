package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AdminReferralFilter
import com.example.model.AppLanguage
import com.example.model.CURRENT_STATS_BASELINE_VERSION
import com.example.model.CurrencyType
import com.example.model.InviteCodeGenerator
import com.example.model.PendingReferralAttribution
import com.example.model.ReferralAttributionSource
import com.example.model.ReferralBonusTransaction
import com.example.model.ReferralRecord
import com.example.model.ReferralReviewHistoryEntry
import com.example.model.ReferralStatus
import com.example.model.normalizeInvitationLink
import com.example.model.normalizeReferralCode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val Context.pnpDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "pnp_pay_prefs")

data class FrontendPreferences(
  val preferredCurrency: CurrencyType = CurrencyType.INR,
  val preferredLanguage: AppLanguage = AppLanguage.ENGLISH,
  val preferredScoreTier: String = "Tier A (1 pt = ₹1.00)",
  val isAuthenticated: Boolean = false,
  val activeUserId: String? = null,
  val registeredName: String? = null,
  val registeredMobile: String? = null,
  val registeredPasswordHash: String? = null,
  val claimedLifetimeRewards: Set<String> = emptySet(),
  val claimedDailyReward: Boolean = false,
  val pendingReferralAttribution: PendingReferralAttribution? = null,
)

open class PnpPreferencesRepository(private val context: Context) {

  private object Keys {
    val PREFERRED_CURRENCY = stringPreferencesKey("preferred_currency")
    val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
    val PREFERRED_SCORE_TIER = stringPreferencesKey("preferred_score_tier")
    val IS_AUTHENTICATED = booleanPreferencesKey("is_authenticated")
    val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
    val ACCOUNTS_DATABASE_JSON = stringPreferencesKey("accounts_database_json")
    val REGISTERED_NAME = stringPreferencesKey("registered_name")
    val REGISTERED_MOBILE = stringPreferencesKey("registered_mobile")
    val REGISTERED_PASSWORD_HASH = stringPreferencesKey("registered_password_hash")
    val CLAIMED_LIFETIME_REWARDS = stringSetPreferencesKey("claimed_lifetime_rewards")
    val CLAIMED_DAILY_REWARD = booleanPreferencesKey("claimed_daily_reward")
    val PENDING_REFERRAL_CODE = stringPreferencesKey("pending_referral_code")
    val PENDING_REFERRAL_SOURCE = stringPreferencesKey("pending_referral_source")
    val PENDING_REFERRAL_CAPTURED_AT = longPreferencesKey("pending_referral_captured_at")
    val PENDING_REFERRAL_APK_DOWNLOADED = booleanPreferencesKey("pending_referral_apk_downloaded")
    val PENDING_REFERRAL_RAW_URI = stringPreferencesKey("pending_referral_raw_uri")
  }

  open val preferencesFlow: Flow<FrontendPreferences> by lazy {
    context.pnpDataStore.data.map { prefs ->
      val currencyStr = prefs[Keys.PREFERRED_CURRENCY] ?: CurrencyType.INR.name
      val currency =
        runCatching { CurrencyType.valueOf(currencyStr) }.getOrDefault(CurrencyType.INR)
      val languageStr = prefs[Keys.PREFERRED_LANGUAGE] ?: AppLanguage.ENGLISH.name
      val language =
        runCatching { AppLanguage.valueOf(languageStr) }.getOrDefault(AppLanguage.ENGLISH)
      val tier =
        prefs[Keys.PREFERRED_SCORE_TIER] ?: "Tier A (1 pt = ₹1.00)"
      val pendingCode = prefs[Keys.PENDING_REFERRAL_CODE]?.trim().orEmpty()
      val pendingAttribution =
        if (pendingCode.isNotEmpty()) {
          val srcName = prefs[Keys.PENDING_REFERRAL_SOURCE] ?: ReferralAttributionSource.APP_LINK.name
          val src =
            ReferralAttributionSource.entries.firstOrNull { it.name == srcName }
              ?: ReferralAttributionSource.APP_LINK
          PendingReferralAttribution(
            referralCode = pendingCode,
            source = src,
            capturedAtEpochMs = prefs[Keys.PENDING_REFERRAL_CAPTURED_AT] ?: 0L,
            apkDownloaded = prefs[Keys.PENDING_REFERRAL_APK_DOWNLOADED] ?: false,
            rawUri = prefs[Keys.PENDING_REFERRAL_RAW_URI].orEmpty(),
          )
        } else {
          null
        }
      FrontendPreferences(
        preferredCurrency = currency,
        preferredLanguage = language,
        preferredScoreTier = tier,
        isAuthenticated = prefs[Keys.IS_AUTHENTICATED] ?: false,
        activeUserId = prefs[Keys.ACTIVE_USER_ID],
        registeredName = prefs[Keys.REGISTERED_NAME],
        registeredMobile = prefs[Keys.REGISTERED_MOBILE],
        registeredPasswordHash = prefs[Keys.REGISTERED_PASSWORD_HASH],
        claimedLifetimeRewards = prefs[Keys.CLAIMED_LIFETIME_REWARDS] ?: emptySet(),
        claimedDailyReward = prefs[Keys.CLAIMED_DAILY_REWARD] ?: false,
        pendingReferralAttribution = pendingAttribution,
      )
    }
  }

  open suspend fun savePreferredCurrency(currency: CurrencyType) {
    context.pnpDataStore.edit { prefs -> prefs[Keys.PREFERRED_CURRENCY] = currency.name }
  }

  open suspend fun savePreferredLanguage(language: AppLanguage) {
    context.pnpDataStore.edit { prefs -> prefs[Keys.PREFERRED_LANGUAGE] = language.name }
  }

  open suspend fun savePreferredScoreTier(tier: String) {
    context.pnpDataStore.edit { prefs -> prefs[Keys.PREFERRED_SCORE_TIER] = tier }
  }

  open suspend fun saveActiveSession(userId: String?, isAuthenticated: Boolean) {
    context.pnpDataStore.edit { prefs ->
      prefs[Keys.IS_AUTHENTICATED] = isAuthenticated
      if (userId.isNullOrBlank()) {
        prefs.remove(Keys.ACTIVE_USER_ID)
      } else {
        prefs[Keys.ACTIVE_USER_ID] = userId
      }
    }
  }

  suspend fun saveAuthenticatedSession(isAuthenticated: Boolean) {
    context.pnpDataStore.edit { prefs -> prefs[Keys.IS_AUTHENTICATED] = isAuthenticated }
  }

  suspend fun saveRegisteredAccount(name: String, mobile: String, passwordHash: String) {
    context.pnpDataStore.edit { prefs ->
      prefs[Keys.REGISTERED_NAME] = name
      prefs[Keys.REGISTERED_MOBILE] = mobile
      prefs[Keys.REGISTERED_PASSWORD_HASH] = passwordHash
      prefs[Keys.IS_AUTHENTICATED] = true
    }
  }

  suspend fun updateRegisteredPassword(mobile: String, newPasswordHash: String) {
    context.pnpDataStore.edit { prefs ->
      prefs[Keys.REGISTERED_MOBILE] = mobile
      prefs[Keys.REGISTERED_PASSWORD_HASH] = newPasswordHash
    }
  }

  suspend fun saveClaimedTaskRewards(claimedLifetime: Set<String>, claimedDaily: Boolean) {
    context.pnpDataStore.edit { prefs ->
      prefs[Keys.CLAIMED_LIFETIME_REWARDS] = claimedLifetime
      prefs[Keys.CLAIMED_DAILY_REWARD] = claimedDaily
    }
  }

  data class LegacyFlatAccountData(
    val activeUserId: String?,
    val registeredName: String?,
    val registeredMobile: String?,
    val registeredPasswordHash: String?,
    val claimedLifetimeRewards: Set<String>,
    val claimedDailyReward: Boolean,
  )

  open suspend fun readLegacyFlatAccountData(): LegacyFlatAccountData? {
    val prefs = context.pnpDataStore.data.first()
    val mobile = prefs[Keys.REGISTERED_MOBILE]?.trim().orEmpty()
    val hash = prefs[Keys.REGISTERED_PASSWORD_HASH]?.trim().orEmpty()
    val name = prefs[Keys.REGISTERED_NAME]?.trim().orEmpty()
    val uid = prefs[Keys.ACTIVE_USER_ID]?.trim().orEmpty()
    if (mobile.isEmpty() && hash.isEmpty() && uid.isEmpty()) return null
    return LegacyFlatAccountData(
      activeUserId = uid.takeIf { it.isNotEmpty() },
      registeredName = name.takeIf { it.isNotEmpty() },
      registeredMobile = mobile.takeIf { it.isNotEmpty() },
      registeredPasswordHash = hash.takeIf { it.isNotEmpty() },
      claimedLifetimeRewards = prefs[Keys.CLAIMED_LIFETIME_REWARDS] ?: emptySet(),
      claimedDailyReward = prefs[Keys.CLAIMED_DAILY_REWARD] ?: false,
    )
  }

  open suspend fun readAccountsDatabaseJson(): String? {
    return context.pnpDataStore.data.first()[Keys.ACCOUNTS_DATABASE_JSON]
  }

  open suspend fun writeAccountsDatabaseJson(json: String) {
    context.pnpDataStore.edit { prefs ->
      prefs[Keys.ACCOUNTS_DATABASE_JSON] = json
    }
  }

  open suspend fun savePendingReferralAttribution(attribution: PendingReferralAttribution?) {
    context.pnpDataStore.edit { prefs ->
      if (attribution == null || attribution.referralCode.isBlank()) {
        prefs.remove(Keys.PENDING_REFERRAL_CODE)
        prefs.remove(Keys.PENDING_REFERRAL_SOURCE)
        prefs.remove(Keys.PENDING_REFERRAL_CAPTURED_AT)
        prefs.remove(Keys.PENDING_REFERRAL_APK_DOWNLOADED)
        prefs.remove(Keys.PENDING_REFERRAL_RAW_URI)
      } else {
        prefs[Keys.PENDING_REFERRAL_CODE] = attribution.referralCode
        prefs[Keys.PENDING_REFERRAL_SOURCE] = attribution.source.name
        prefs[Keys.PENDING_REFERRAL_CAPTURED_AT] = attribution.capturedAtEpochMs
        prefs[Keys.PENDING_REFERRAL_APK_DOWNLOADED] = attribution.apkDownloaded
        prefs[Keys.PENDING_REFERRAL_RAW_URI] = attribution.rawUri
      }
    }
  }
}

class PersistedAuthDatabaseBackend(
  private val prefsRepository: PnpPreferencesRepository,
  private val cpuDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : AuthDatabaseBackend {

  private val mutex = Mutex()
  private var loaded = false
  private val mobileToUserId = mutableMapOf<String, String>()
  private val accounts = mutableMapOf<String, StoredAccountRecord>()
  private val referralRecords = mutableMapOf<String, ReferralRecord>()
  private val referralBonusLedger = mutableListOf<ReferralBonusTransaction>()
  private var marketplaceState = SharedMarketplaceState()

  private fun resolveUidByMobileLocked(normalizedMobile: String): String? {
    val canonical = AuthCrypto.normalizeMobileNumber(normalizedMobile) ?: normalizedMobile.trim()
    for (candidate in AuthCrypto.mobileLookupCandidates(canonical)) {
      val uid = mobileToUserId[candidate]
      if (uid != null && uid in accounts) {
        if (candidate != canonical && canonical !in mobileToUserId) {
          mobileToUserId[canonical] = uid
        }
        return uid
      }
    }
    val matched =
      accounts.values.firstOrNull { rec ->
        val recCanon = AuthCrypto.normalizeMobileNumber(rec.normalizedMobile) ?: rec.normalizedMobile.trim()
        recCanon == canonical || rec.normalizedMobile in AuthCrypto.mobileLookupCandidates(canonical)
      }
    if (matched != null) {
      mobileToUserId[canonical] = matched.userId
      return matched.userId
    }
    return null
  }

  private suspend fun ensureLoaded() {
    if (loaded) return
    val raw = prefsRepository.readAccountsDatabaseJson()
    val payload = withContext(cpuDispatcher) { AccountSnapshotSerializer.decodeDatabase(raw) }
    var migratedAny = false
    val now = System.currentTimeMillis()
    if (payload != null) {
      mobileToUserId.clear()
      mobileToUserId.putAll(payload.mobileToUserId)
      accounts.clear()
      referralRecords.clear()
      referralRecords.putAll(payload.referralRecords)
      referralBonusLedger.clear()
      referralBonusLedger.addAll(payload.referralBonusTransactions)
      marketplaceState = payload.sharedMarketplace
      payload.accounts.forEach { (uid, rec) ->
        val canonMobile =
          AuthCrypto.normalizeMobileNumber(rec.normalizedMobile) ?: rec.normalizedMobile.trim()
        val updatedRec =
          if (rec.snapshot.statsBaselineVersion < CURRENT_STATS_BASELINE_VERSION) {
            migratedAny = true
            rec.copy(
              normalizedMobile = canonMobile.ifBlank { rec.normalizedMobile },
              snapshot = migrateSnapshotStatsBaselineIfNeeded(rec.snapshot, now),
            )
          } else if (canonMobile.isNotBlank() && canonMobile != rec.normalizedMobile) {
            migratedAny = true
            rec.copy(
              normalizedMobile = canonMobile,
              snapshot = rec.snapshot.copy(normalizedMobile = canonMobile),
            )
          } else {
            rec
          }
        accounts[uid] = updatedRec
        if (canonMobile.isNotBlank() && mobileToUserId[canonMobile] == null) {
          mobileToUserId[canonMobile] = uid
          migratedAny = true
        }
      }
    }
    val legacy = runCatching { prefsRepository.readLegacyFlatAccountData() }.getOrNull()
    if (legacy != null && !legacy.registeredMobile.isNullOrBlank()) {
      val canonicalLegacyMobile =
        AuthCrypto.normalizeMobileNumber(legacy.registeredMobile) ?: legacy.registeredMobile.trim()
      val legacyPasswordHash = legacy.registeredPasswordHash.orEmpty()
      val existingUid = resolveUidByMobileLocked(canonicalLegacyMobile)
      if (existingUid == null) {
        var uid =
          legacy.activeUserId?.trim()?.takeIf { it.isNotEmpty() && it !in accounts }
            ?: AuthCrypto.generatePermanentUserId()
        while (uid in accounts) {
          uid = AuthCrypto.generatePermanentUserId()
        }
        val legacySnapshot =
          DefaultAccountProvisioner.createNewAccountSnapshot(
            userId = uid,
            displayName = legacy.registeredName?.takeIf { it.isNotBlank() } ?: "PNP Member",
            normalizedMobile = canonicalLegacyMobile,
            referralCode = "",
            nowEpochMs = now,
            grantRegistrationCashback = true,
          ).copy(
            claimedLifetimeRewards = legacy.claimedLifetimeRewards,
            claimedDailyReward = legacy.claimedDailyReward,
          )
        accounts[uid] =
          StoredAccountRecord(
            userId = uid,
            normalizedMobile = canonicalLegacyMobile,
            passwordHash = legacyPasswordHash,
            snapshot = legacySnapshot,
          )
        mobileToUserId[canonicalLegacyMobile] = uid
        migratedAny = true
      } else {
        val existingRec = accounts[existingUid]
        if (existingRec != null && existingRec.passwordHash.isBlank() && legacyPasswordHash.isNotBlank()) {
          accounts[existingUid] = existingRec.copy(passwordHash = legacyPasswordHash)
          migratedAny = true
        }
      }
    }
    if (migratedAny) {
      flushLocked()
    }
    loaded = true
  }

  private suspend fun flushLocked() {
    val dbPayload =
      AccountSnapshotSerializer.AccountDatabasePayload(
        mobileToUserId = mobileToUserId.toMap(),
        accounts = accounts.toMap(),
        referralRecords = referralRecords.toMap(),
        referralBonusTransactions = referralBonusLedger.toList(),
        sharedMarketplace = marketplaceState,
      )
    val encoded = withContext(cpuDispatcher) { AccountSnapshotSerializer.encodeDatabase(dbPayload) }
    prefsRepository.writeAccountsDatabaseJson(encoded)
  }

  override suspend fun isMobileRegistered(normalizedMobile: String): Boolean =
    mutex.withLock {
      ensureLoaded()
      resolveUidByMobileLocked(normalizedMobile) != null
    }

  override suspend fun getAccountByMobile(normalizedMobile: String): StoredAccountRecord? =
    mutex.withLock {
      ensureLoaded()
      val uid = resolveUidByMobileLocked(normalizedMobile) ?: return@withLock null
      accounts[uid]
    }

  override suspend fun getAccountByUserId(userId: String): StoredAccountRecord? =
    mutex.withLock {
      ensureLoaded()
      accounts[userId]
    }

  override suspend fun createAccountAtomically(
    normalizedMobile: String,
    passwordHash: String,
    initialSnapshotFactory: (userId: String) -> AccountSnapshot,
  ): RegisterResult =
    mutex.withLock {
      ensureLoaded()
      val canonical = AuthCrypto.normalizeMobileNumber(normalizedMobile) ?: normalizedMobile.trim()
      if (resolveUidByMobileLocked(canonical) != null) {
        return@withLock RegisterResult.AlreadyRegistered(
          existingMobile = canonical,
          message = "This mobile number is already registered. Please log in to your existing account.",
        )
      }
      var newUserId = AuthCrypto.generatePermanentUserId()
      while (newUserId in accounts) {
        newUserId = AuthCrypto.generatePermanentUserId()
      }
      val snapshot = initialSnapshotFactory(newUserId)
      val record =
        StoredAccountRecord(
          userId = newUserId,
          normalizedMobile = canonical,
          passwordHash = passwordHash,
          snapshot = snapshot,
        )
      mobileToUserId[canonical] = newUserId
      accounts[newUserId] = record
      flushLocked()
      RegisterResult.Success(
        account = snapshot,
        message = "Account created with permanent ID $newUserId.",
      )
    }

  override suspend fun updatePasswordHash(
    userId: String,
    newPasswordHash: String,
    updatedAtEpochMs: Long,
  ): Boolean =
    mutex.withLock {
      ensureLoaded()
      val existing = accounts[userId] ?: return@withLock false
      accounts[userId] =
        existing.copy(
          passwordHash = newPasswordHash,
          snapshot = existing.snapshot.copy(updatedAtEpochMs = updatedAtEpochMs),
        )
      flushLocked()
      true
    }

  override suspend fun upsertRecoveredAccountWithPassword(
    snapshot: AccountSnapshot,
    newPasswordHash: String,
  ): Boolean =
    mutex.withLock {
      ensureLoaded()
      val canonical =
        AuthCrypto.normalizeMobileNumber(snapshot.normalizedMobile) ?: snapshot.normalizedMobile.trim()
      if (canonical.isEmpty() || snapshot.userId.isBlank()) return@withLock false
      val existingUid = resolveUidByMobileLocked(canonical)
      val targetUid = existingUid ?: snapshot.userId
      val existingRec = accounts[targetUid]
      val nextSnapshot =
        (existingRec?.snapshot ?: snapshot).copy(
          userId = targetUid,
          normalizedMobile = canonical,
          updatedAtEpochMs = System.currentTimeMillis(),
        )
      accounts[targetUid] =
        StoredAccountRecord(
          userId = targetUid,
          normalizedMobile = canonical,
          passwordHash = newPasswordHash,
          snapshot = nextSnapshot,
        )
      mobileToUserId[canonical] = targetUid
      flushLocked()
      true
    }

  override suspend fun upsertRecoveredAccount(snapshot: AccountSnapshot): Boolean =
    mutex.withLock {
      ensureLoaded()
      val cleanUid = snapshot.userId.trim()
      if (cleanUid.isEmpty()) return@withLock false
      val canonical =
        AuthCrypto.normalizeMobileNumber(snapshot.normalizedMobile) ?: snapshot.normalizedMobile.trim()
      val existingByUid = accounts[cleanUid]
      val existingUidByMobile = if (canonical.isNotEmpty()) resolveUidByMobileLocked(canonical) else null
      val existingByMobile = existingUidByMobile?.let { accounts[it] }

      if (existingByUid == null && existingByMobile != null) {
        val existingPnp = existingByMobile.snapshot.profile.userId.trim()
        val incomingPnp = snapshot.profile.userId.trim()
        if (
          existingPnp.startsWith("PNP", ignoreCase = true) &&
            incomingPnp.startsWith("PNP", ignoreCase = true) &&
            !existingPnp.equals(incomingPnp, ignoreCase = true)
        ) {
          return@withLock false
        }
      }

      val baseExisting = existingByUid ?: existingByMobile
      val merged =
        mergePreservedSnapshotFields(
          existing = baseExisting?.snapshot,
          incoming = snapshot,
          targetUid = cleanUid,
          canonicalMobile = canonical,
        )
      if (existingByUid != null && hasMeaningfulAccountData(existingByUid.snapshot) && isEffectivelyEmptySnapshot(merged)) {
        return@withLock false
      }
      if (existingUidByMobile != null && existingUidByMobile != cleanUid && baseExisting === existingByMobile) {
        accounts.remove(existingUidByMobile)
      }
      val storedMobile = canonical.ifBlank { baseExisting?.normalizedMobile.orEmpty() }
      accounts[cleanUid] =
        StoredAccountRecord(
          userId = cleanUid,
          normalizedMobile = storedMobile,
          passwordHash = baseExisting?.passwordHash.orEmpty(),
          snapshot = merged,
        )
      if (storedMobile.isNotEmpty()) {
        mobileToUserId[storedMobile] = cleanUid
      }
      flushLocked()
      true
    }

  override suspend fun updateSnapshot(snapshot: AccountSnapshot): Boolean =
    mutex.withLock {
      ensureLoaded()
      val existing = accounts[snapshot.userId] ?: return@withLock false
      if (hasMeaningfulAccountData(existing.snapshot) && isEffectivelyEmptySnapshot(snapshot)) {
        return@withLock false
      }
      val existingCanon =
        AuthCrypto.normalizeMobileNumber(existing.normalizedMobile) ?: existing.normalizedMobile.trim()
      val incomingCanon =
        AuthCrypto.normalizeMobileNumber(snapshot.normalizedMobile) ?: snapshot.normalizedMobile.trim()
      if (existingCanon.isNotEmpty() && incomingCanon.isNotEmpty() && existingCanon != incomingCanon) {
        return@withLock false
      }
      val merged =
        mergePreservedSnapshotFields(
          existing = existing.snapshot,
          incoming = snapshot,
          targetUid = existing.userId,
          canonicalMobile = incomingCanon.ifBlank { existingCanon },
          preserveNonEmptyCollections = false,
        )
      accounts[snapshot.userId] =
        existing.copy(
          normalizedMobile = merged.normalizedMobile.ifBlank { existing.normalizedMobile },
          snapshot = merged,
        )
      if (merged.normalizedMobile.isNotBlank()) {
        mobileToUserId[merged.normalizedMobile] = existing.userId
      }
      flushLocked()
      true
    }

  override suspend fun updateUserAvatarAtomically(
    userId: String,
    avatarPath: String?,
    updatedAtEpochMs: Long,
  ): AccountSnapshot? =
    mutex.withLock {
      ensureLoaded()
      val existing = accounts[userId] ?: return@withLock null
      val updatedSnapshot =
        existing.snapshot.copy(
          profile = existing.snapshot.profile.copy(avatarPath = avatarPath),
          updatedAtEpochMs = updatedAtEpochMs,
        )
      accounts[userId] = existing.copy(snapshot = updatedSnapshot)
      flushLocked()
      updatedSnapshot
    }

  override suspend fun awardVerifiedDepositPointsAtomically(
    userId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
    referenceCode: String,
    noteTitle: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): DepositPointsResult =
    mutex.withLock {
      ensureLoaded()
      val existing =
        accounts[userId]
          ?: return@withLock DepositPointsResult.Rejected("Account not found for deposit points.")
      val res =
        applyVerifiedDepositPointsToSnapshot(
          snapshot = existing.snapshot,
          depositTxId = depositTxId,
          verifiedAmountInr = verifiedAmountInr,
          referenceCode = referenceCode,
          noteTitle = noteTitle,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (res is DepositPointsResult.Awarded) {
        accounts[userId] = existing.copy(snapshot = res.snapshot)
        flushLocked()
      }
      res
    }

  override suspend fun redeemPointsAtomically(
    userId: String,
    pointsToRedeem: Int,
    requestId: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): PointsRedeemResult =
    mutex.withLock {
      ensureLoaded()
      val existing =
        accounts[userId]
          ?: return@withLock PointsRedeemResult.Rejected("Account not found for points redemption.")
      val res =
        applyPointsRedemptionToSnapshot(
          snapshot = existing.snapshot,
          pointsToRedeem = pointsToRedeem,
          requestId = requestId,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (res is PointsRedeemResult.Success) {
        accounts[userId] = existing.copy(snapshot = res.snapshot)
        flushLocked()
      }
      res
    }

  override suspend fun awardVerifiedPurchaseCoinsAtomically(
    userId: String,
    orderCode: String,
    verifiedPurchaseInr: Double,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): PurchaseCoinsResult =
    mutex.withLock {
      ensureLoaded()
      val existing =
        accounts[userId]
          ?: return@withLock PurchaseCoinsResult.Rejected("Account not found for purchase coins.")
      val res =
        applyVerifiedPurchaseCoinsToSnapshot(
          snapshot = existing.snapshot,
          orderCode = orderCode,
          verifiedPurchaseInr = verifiedPurchaseInr,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (res is PurchaseCoinsResult.Awarded) {
        accounts[userId] = existing.copy(snapshot = res.snapshot)
        flushLocked()
      }
      res
    }

  override suspend fun reversePurchaseCoinsAndRefundAtomically(
    userId: String,
    orderCode: String,
    refundInr: Double,
    reason: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): CoinReversalResult =
    mutex.withLock {
      ensureLoaded()
      val existing =
        accounts[userId]
          ?: return@withLock CoinReversalResult.Rejected("Account not found for refund.")
      val res =
        applyPurchaseRefundToSnapshot(
          snapshot = existing.snapshot,
          orderCode = orderCode,
          refundInr = refundInr,
          reason = reason,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (res is CoinReversalResult.Reversed) {
        accounts[userId] = existing.copy(snapshot = res.snapshot)
        flushLocked()
      }
      res
    }

  override suspend fun redeemCoinsAtomically(
    userId: String,
    coinsToRedeem: Int,
    requestId: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): CoinRedeemResult =
    mutex.withLock {
      ensureLoaded()
      val existing =
        accounts[userId]
          ?: return@withLock CoinRedeemResult.Rejected("Account not found for coin redemption.")
      val res =
        applyCoinRedemptionToSnapshot(
          snapshot = existing.snapshot,
          coinsToRedeem = coinsToRedeem,
          requestId = requestId,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (res is CoinRedeemResult.Success) {
        accounts[userId] = existing.copy(snapshot = res.snapshot)
        flushLocked()
      }
      res
    }

  override suspend fun resetTeamDataAtomically(
    userId: String,
    nowEpochMs: Long,
  ): TeamResetResult =
    mutex.withLock {
      ensureLoaded()
      val existing =
        accounts[userId]
          ?: return@withLock TeamResetResult.Rejected("Account not found.")
      val res = applyTeamResetToSnapshot(existing.snapshot, nowEpochMs)
      if (res is TeamResetResult.Success) {
        accounts[userId] = existing.copy(snapshot = res.snapshot)
        flushLocked()
      }
      res
    }

  override suspend fun reserveWithdrawalAtomically(
    userId: String,
    amountInr: Double,
    requestId: String,
    nowEpochMs: Long,
    allowInclusive500: Boolean,
  ): WithdrawalReserveResult =
    mutex.withLock {
      ensureLoaded()
      val existing =
        accounts[userId]
          ?: return@withLock WithdrawalReserveResult.Rejected("Account not found.")
      val res =
        applyWithdrawalReserveToSnapshot(
          snapshot = existing.snapshot,
          amountInr = amountInr,
          requestId = requestId,
          nowEpochMs = nowEpochMs,
          allowInclusive500 = allowInclusive500,
        )
      if (res is WithdrawalReserveResult.Reserved) {
        accounts[userId] = existing.copy(snapshot = res.snapshot)
        flushLocked()
      }
      res
    }

  override suspend fun refundFailedWithdrawalAtomically(
    userId: String,
    amountInr: Double,
    requestId: String,
    reason: String,
    nowEpochMs: Long,
    dateLabel: String,
  ): WithdrawalRefundResult =
    mutex.withLock {
      ensureLoaded()
      val existing =
        accounts[userId]
          ?: return@withLock WithdrawalRefundResult.Rejected("Account not found.")
      val res =
        applyWithdrawalRefundToSnapshot(
          snapshot = existing.snapshot,
          amountInr = amountInr,
          requestId = requestId,
          reason = reason,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
        )
      if (res is WithdrawalRefundResult.Refunded) {
        accounts[userId] = existing.copy(snapshot = res.snapshot)
        flushLocked()
      }
      res
    }

  override suspend fun createAccountWithReferralAtomically(
    normalizedMobile: String,
    passwordHash: String,
    rawReferralCode: String,
    attributionSource: ReferralAttributionSource,
    apkDownloaded: Boolean,
    nowEpochMs: Long,
    dateLabel: String,
    initialSnapshotFactory: (userId: String) -> AccountSnapshot,
  ): RegisterResult =
    mutex.withLock {
      ensureLoaded()
      val canonical = AuthCrypto.normalizeMobileNumber(normalizedMobile) ?: normalizedMobile.trim()
      if (resolveUidByMobileLocked(canonical) != null) {
        return@withLock RegisterResult.AlreadyRegistered(
          existingMobile = canonical,
          message = "This mobile number is already registered. Please log in to your existing account.",
        )
      }
      var newUserId = AuthCrypto.generatePermanentUserId()
      while (newUserId in accounts) {
        newUserId = AuthCrypto.generatePermanentUserId()
      }
      val existingInviteCodes =
        accounts.values.mapTo(HashSet()) { normalizeReferralCode(it.snapshot.profile.invitationCode) }
      val rawBaseSnapshot = initialSnapshotFactory(newUserId)
      val rawInvNorm = normalizeReferralCode(rawBaseSnapshot.profile.invitationCode)
      val guaranteedInviteCode =
        if (rawInvNorm.isEmpty() || rawInvNorm == "PNP-8492-INV" || rawInvNorm in existingInviteCodes) {
          InviteCodeGenerator.generateUniqueInviteCode(existingInviteCodes)
        } else {
          rawBaseSnapshot.profile.invitationCode.trim()
        }
      val baseSnapshot =
        rawBaseSnapshot.copy(
          profile =
            rawBaseSnapshot.profile.copy(
              invitationCode = guaranteedInviteCode,
              invitationLink = normalizeInvitationLink(rawBaseSnapshot.profile.invitationLink),
            )
        )
      val cleanCode = normalizeReferralCode(rawReferralCode)
      if (cleanCode.isNotEmpty()) {
        if (cleanCode == normalizeReferralCode(baseSnapshot.profile.invitationCode)) {
          return@withLock RegisterResult.Error("Self-referral is not permitted.")
        }
        val referrer =
          resolveReferrerRecordInMap(accounts, cleanCode)
            ?: return@withLock RegisterResult.Error("Invalid referral code. Please check and try again.")
        val referrerCanonMobile =
          AuthCrypto.normalizeMobileNumber(referrer.normalizedMobile) ?: referrer.normalizedMobile.trim()
        if (referrer.userId == newUserId ||
          (referrerCanonMobile.isNotBlank() && referrerCanonMobile == canonical)
        ) {
          return@withLock RegisterResult.Error("Self-referral is not permitted.")
        }
        if (canonical.isNotBlank() &&
          referralRecords.values.any {
            val recMobile =
              AuthCrypto.normalizeMobileNumber(it.referredNormalizedMobile) ?: it.referredNormalizedMobile.trim()
            recMobile.isNotBlank() &&
              recMobile == canonical &&
              it.status != ReferralStatus.REJECTED
          }
        ) {
          return@withLock RegisterResult.Error("This mobile number already has a linked referral record.")
        }
      }
      val record =
        StoredAccountRecord(
          userId = newUserId,
          normalizedMobile = canonical,
          passwordHash = passwordHash,
          snapshot = baseSnapshot.copy(normalizedMobile = canonical),
        )
      mobileToUserId[canonical] = newUserId
      accounts[newUserId] = record

      var finalSnapshot = record.snapshot
      if (cleanCode.isNotEmpty()) {
        val linkRes =
          linkReferralRelationInMap(
            accounts = accounts,
            referrals = referralRecords,
            referredUserId = newUserId,
            rawReferralCode = cleanCode,
            attributionSource = attributionSource,
            apkDownloaded = apkDownloaded,
            nowEpochMs = nowEpochMs,
            dateLabel = dateLabel,
          )
        if (linkRes is ReferralLinkResult.Linked) {
          finalSnapshot = linkRes.updatedReferredSnapshot
        } else if (linkRes is ReferralLinkResult.Rejected) {
          accounts.remove(newUserId)
          mobileToUserId.remove(canonical)
          return@withLock RegisterResult.Error(linkRes.reason)
        }
      }
      flushLocked()
      RegisterResult.Success(
        account = finalSnapshot,
        message = "Account created with permanent ID $newUserId.",
      )
    }

  override suspend fun linkReferralOnExistingAccountAtomically(
    referredUserId: String,
    rawReferralCode: String,
    attributionSource: ReferralAttributionSource,
    apkDownloaded: Boolean,
    nowEpochMs: Long,
    dateLabel: String,
  ): ReferralLinkResult =
    mutex.withLock {
      ensureLoaded()
      val res =
        linkReferralRelationInMap(
          accounts = accounts,
          referrals = referralRecords,
          referredUserId = referredUserId,
          rawReferralCode = rawReferralCode,
          attributionSource = attributionSource,
          apkDownloaded = apkDownloaded,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
        )
      if (res is ReferralLinkResult.Linked) {
        flushLocked()
      }
      res
    }

  override suspend fun processVerifiedDepositForReferralAtomically(
    referredUserId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
    nowEpochMs: Long,
    dateLabel: String,
  ): ReferralDepositProgressResult =
    mutex.withLock {
      ensureLoaded()
      val res =
        processVerifiedDepositForReferralInMap(
          accounts = accounts,
          referrals = referralRecords,
          bonusLedger = referralBonusLedger,
          referredUserId = referredUserId,
          depositTxId = depositTxId,
          verifiedAmountInr = verifiedAmountInr,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
        )
      if (res is ReferralDepositProgressResult.Progressed ||
        (res is ReferralDepositProgressResult.DuplicateOrIgnored && res.referral != null)
      ) {
        flushLocked()
      }
      res
    }

  override suspend fun getReferralsForReferrer(referrerUserId: String): List<ReferralRecord> =
    mutex.withLock {
      ensureLoaded()
      referralRecords.values
        .filter { it.referrerUserId == referrerUserId }
        .sortedByDescending { it.updatedAtEpochMs }
    }

  override suspend fun getAllReferralsForAdmin(
    requesterUserId: String,
    requesterEmail: String?,
    filter: AdminReferralFilter,
    searchQuery: String,
  ): List<ReferralRecord> =
    mutex.withLock {
      ensureLoaded()
      if (!isRequesterAdminInMap(accounts, requesterUserId, requesterEmail)) {
        return@withLock emptyList()
      }
      filterReferralsForAdmin(referralRecords.values, filter, searchQuery)
    }

  override suspend fun getAllReferralBonusTransactions(
    requesterUserId: String,
    requesterEmail: String?,
  ): List<ReferralBonusTransaction> =
    mutex.withLock {
      ensureLoaded()
      if (!isRequesterAdminInMap(accounts, requesterUserId, requesterEmail)) {
        return@withLock emptyList()
      }
      referralBonusLedger.sortedByDescending { it.createdAtEpochMs }
    }

  override suspend fun reviewReferralByAdminAtomically(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    approve: Boolean,
    reason: String,
    nowEpochMs: Long,
    dateLabel: String,
  ): AdminReferralReviewResult =
    mutex.withLock {
      ensureLoaded()
      val res =
        reviewReferralByAdminInMap(
          accounts = accounts,
          referrals = referralRecords,
          bonusLedger = referralBonusLedger,
          requesterUserId = requesterUserId,
          requesterEmail = requesterEmail,
          referralId = referralId,
          approve = approve,
          reason = reason,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
        )
      if (res is AdminReferralReviewResult.Updated) {
        flushLocked()
      }
      res
    }

  override suspend fun flagReferralSuspiciousAtomically(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    reason: String,
    nowEpochMs: Long,
  ): AdminReferralReviewResult =
    mutex.withLock {
      ensureLoaded()
      if (!isRequesterAdminInMap(accounts, requesterUserId, requesterEmail)) {
        return@withLock AdminReferralReviewResult.Unauthorized("Admin authorization required.")
      }
      val existing =
        referralRecords[referralId]
          ?: return@withLock AdminReferralReviewResult.Rejected("Referral record not found.")
      val cleanReason = reason.trim().ifBlank { "Flagged for compliance review" }
      val actor = requesterEmail?.takeIf { it.isNotBlank() } ?: requesterUserId
      val flagEntry =
        ReferralReviewHistoryEntry(
          action = "Flagged Suspicious",
          actorEmail = actor,
          note = cleanReason,
          timestampLabel = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(nowEpochMs)),
          timestampEpochMs = nowEpochMs,
        )
      val flagged =
        existing.copy(
          suspiciousFlag = true,
          suspiciousReason = cleanReason,
          complianceVerified = false,
          reviewedByAdminId = actor,
          updatedAtEpochMs = nowEpochMs,
          reviewHistory = existing.reviewHistory + flagEntry,
        )
      referralRecords[referralId] = flagged
      flushLocked()
      AdminReferralReviewResult.Updated(
        referral = flagged,
        bonusCreditedNow = false,
        bonusTransaction = null,
        updatedReferrerSnapshot = accounts[existing.referrerUserId]?.snapshot,
        message = "Referral $referralId flagged as suspicious.",
      )
    }

  override suspend fun getMarketplaceState(): SharedMarketplaceState =
    mutex.withLock {
      ensureLoaded()
      marketplaceState
    }

  override suspend fun saveMarketplaceState(state: SharedMarketplaceState) {
    mutex.withLock {
      ensureLoaded()
      marketplaceState = state
      flushLocked()
    }
  }

  override suspend fun listAccountSnapshots(): List<AccountSnapshot> =
    mutex.withLock {
      ensureLoaded()
      accounts.values.map { it.snapshot }
    }
}
