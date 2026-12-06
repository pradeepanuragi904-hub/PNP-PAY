package com.example.data

import com.example.model.*

/**
 * Pure Kotlin JSON serializer/parser for [SharedMarketplaceState] using [PnpJson],
 * enabling durable persistence in both [PersistedAuthDatabaseBackend] and unit tests.
 */
object MarketplaceSerializer {

  fun encodeState(s: SharedMarketplaceState): Map<String, Any?> =
    linkedMapOf(
      "bankAccounts" to
        s.bankAccounts.map { b ->
          linkedMapOf(
            "id" to b.id,
            "userId" to b.userId,
            "accountHolderName" to b.accountHolderName,
            "accountNumber" to b.accountNumber,
            "ifscCode" to b.ifscCode,
            "bankName" to b.bankName,
            "verificationStatus" to b.verificationStatus.name,
            "isPrimary" to b.isPrimary,
            "createdAt" to b.createdAt,
            "createdAtEpochMs" to b.createdAtEpochMs,
            "updatedAtEpochMs" to b.updatedAtEpochMs,
          )
        },
      "upiDetails" to
        s.upiDetails.map { u ->
          linkedMapOf(
            "id" to u.id,
            "userId" to u.userId,
            "upiId" to u.upiId,
            "providerName" to u.providerName,
            "verificationStatus" to u.verificationStatus.name,
            "isPrimary" to u.isPrimary,
            "isEnabled" to u.isEnabled,
            "verifiedAtEpochMs" to u.verifiedAtEpochMs,
            "verificationExpiresAtEpochMs" to u.verificationExpiresAtEpochMs,
            "verificationProvider" to u.verificationProvider,
            "verificationMessage" to u.verificationMessage,
            "createdAt" to u.createdAt,
            "createdAtEpochMs" to u.createdAtEpochMs,
          )
        },
      "depositRequests" to
        s.depositRequests.map { d ->
          linkedMapOf(
            "id" to d.id,
            "depositCode" to d.depositCode,
            "userId" to d.userId,
            "userName" to d.userName,
            "amountInr" to d.amountInr,
            "paymentMethod" to d.paymentMethod,
            "submittedUid" to d.submittedUid,
            "transactionId" to d.transactionId,
            "screenshotUri" to d.screenshotUri,
            "status" to d.status.name,
            "providerVerificationStatus" to d.providerVerificationStatus.name,
            "providerVerificationNote" to d.providerVerificationNote,
            "autoWithdrawalTriggered" to d.autoWithdrawalTriggered,
            "autoWithdrawalOrderId" to d.autoWithdrawalOrderId,
            "reviewedByAdminEmail" to d.reviewedByAdminEmail,
            "rejectionReason" to d.rejectionReason,
            "createdAt" to d.createdAt,
            "createdAtEpochMs" to d.createdAtEpochMs,
            "approvedAtEpochMs" to d.approvedAtEpochMs,
          )
        },
      "managedWithdrawals" to
        s.managedWithdrawals.map { w ->
          linkedMapOf(
            "id" to w.id,
            "requestId" to w.requestId,
            "userId" to w.userId,
            "userName" to w.userName,
            "isAutomatic" to w.isAutomatic,
            "sourceDepositId" to w.sourceDepositId,
            "method" to w.method.name,
            "amountInr" to w.amountInr,
            "accountHolderName" to w.accountHolderName,
            "bankAccountNumber" to w.bankAccountNumber,
            "ifscCode" to w.ifscCode,
            "bankName" to w.bankName,
            "upiId" to w.upiId,
            "qrPayload" to w.qrPayload,
            "status" to w.status.name,
            "publicOrderId" to w.publicOrderId,
            "rejectionReason" to w.rejectionReason,
            "reviewedByAdminEmail" to w.reviewedByAdminEmail,
            "createdAt" to w.createdAt,
            "createdAtEpochMs" to w.createdAtEpochMs,
            "updatedAtEpochMs" to w.updatedAtEpochMs,
            "transactionId" to w.transactionId,
            "payoutWallet" to w.payoutWallet,
            "statusHistory" to
              w.statusHistory.map { sh ->
                linkedMapOf(
                  "status" to sh.status,
                  "changedAtLabel" to sh.changedAtLabel,
                  "changedAtEpochMs" to sh.changedAtEpochMs,
                  "changedBy" to sh.changedBy,
                  "note" to sh.note,
                )
              },
          )
        },
      "publicOrders" to
        s.publicOrders.map { o ->
          linkedMapOf(
            "id" to o.id,
            "orderId" to o.orderId,
            "withdrawalId" to o.withdrawalId,
            "ownerUserId" to o.ownerUserId,
            "ownerUserName" to o.ownerUserName,
            "amountInr" to o.amountInr,
            "rewardInr" to o.rewardInr,
            "cashbackPercent" to o.cashbackPercent,
            "isAutomatic" to o.isAutomatic,
            "method" to o.method.name,
            "accountHolderName" to o.accountHolderName,
            "bankAccountNumber" to o.bankAccountNumber,
            "ifscCode" to o.ifscCode,
            "bankName" to o.bankName,
            "upiId" to o.upiId,
            "qrPayload" to o.qrPayload,
            "status" to o.status.name,
            "claimedByUserId" to o.claimedByUserId,
            "claimedByUserName" to o.claimedByUserName,
            "claimedAtEpochMs" to o.claimedAtEpochMs,
            "claimExpiresAtEpochMs" to o.claimExpiresAtEpochMs,
            "activePaymentTxId" to o.activePaymentTxId,
            "createdAt" to o.createdAt,
            "createdAtEpochMs" to o.createdAtEpochMs,
            "updatedAtEpochMs" to o.updatedAtEpochMs,
          )
        },
      "orderPaymentTransactions" to
        s.orderPaymentTransactions.map { p ->
          linkedMapOf(
            "id" to p.id,
            "orderId" to p.orderId,
            "withdrawalId" to p.withdrawalId,
            "payerUserId" to p.payerUserId,
            "payerUserName" to p.payerUserName,
            "payerSubmittedUid" to p.payerSubmittedUid,
            "receiverUserId" to p.receiverUserId,
            "receiverUserName" to p.receiverUserName,
            "amountInr" to p.amountInr,
            "transactionId" to p.transactionId,
            "screenshotUri" to p.screenshotUri,
            "paymentMethodLabel" to p.paymentMethodLabel,
            "status" to p.status.name,
            "providerVerificationStatus" to p.providerVerificationStatus.name,
            "reviewedByAdminEmail" to p.reviewedByAdminEmail,
            "rejectionReason" to p.rejectionReason,
            "createdAt" to p.createdAt,
            "createdAtEpochMs" to p.createdAtEpochMs,
            "updatedAtEpochMs" to p.updatedAtEpochMs,
          )
        },
      "walletLedger" to
        s.walletLedger.map { l ->
          linkedMapOf(
            "id" to l.id,
            "userId" to l.userId,
            "referenceId" to l.referenceId,
            "entryType" to l.entryType.name,
            "direction" to l.direction.name,
            "amountInr" to l.amountInr,
            "balanceAfterInr" to l.balanceAfterInr,
            "note" to l.note,
            "createdAt" to l.createdAt,
            "createdAtEpochMs" to l.createdAtEpochMs,
          )
        },
      "adminApprovals" to
        s.adminApprovals.map { a ->
          linkedMapOf(
            "id" to a.id,
            "targetType" to a.targetType,
            "targetId" to a.targetId,
            "userId" to a.userId,
            "decision" to a.decision,
            "amountInr" to a.amountInr,
            "adminEmail" to a.adminEmail,
            "note" to a.note,
            "createdAt" to a.createdAt,
            "createdAtEpochMs" to a.createdAtEpochMs,
          )
        },
      "auditLogs" to
        s.auditLogs.map { a ->
          linkedMapOf(
            "id" to a.id,
            "actorUid" to a.actorUid,
            "actorEmail" to a.actorEmail,
            "action" to a.action,
            "entityType" to a.entityType,
            "entityId" to a.entityId,
            "summary" to a.summary,
            "createdAt" to a.createdAt,
            "createdAtEpochMs" to a.createdAtEpochMs,
          )
        },
      "paymentProviderEvents" to
        s.paymentProviderEvents.map { e ->
          linkedMapOf(
            "id" to e.id,
            "eventType" to e.eventType,
            "referenceId" to e.referenceId,
            "transactionId" to e.transactionId,
            "status" to e.status.name,
            "details" to e.details,
            "createdAt" to e.createdAt,
            "createdAtEpochMs" to e.createdAtEpochMs,
          )
        },
      "appConfiguration" to
        linkedMapOf(
          "id" to s.appConfiguration.id,
          "autoWithdrawalEnabled" to s.appConfiguration.autoWithdrawalEnabled,
          "autoWithdrawalRuleType" to s.appConfiguration.autoWithdrawalRuleType.name,
          "autoWithdrawalFixedAmountInr" to s.appConfiguration.autoWithdrawalFixedAmountInr,
          "autoWithdrawalPercentage" to s.appConfiguration.autoWithdrawalPercentage,
          "minWithdrawalInr" to s.appConfiguration.minWithdrawalInr,
          "maxWithdrawalInr" to s.appConfiguration.maxWithdrawalInr,
          "cashbackInterestRatePercent" to s.appConfiguration.cashbackInterestRatePercent,
          "interestHoldHours" to s.appConfiguration.interestHoldHours,
          "allowManualWithdrawal" to s.appConfiguration.allowManualWithdrawal,
          "allowPublicOrderClaiming" to s.appConfiguration.allowPublicOrderClaiming,
          "requireAdminApprovalForDeposits" to s.appConfiguration.requireAdminApprovalForDeposits,
          "requireAdminApprovalForManualWithdrawals" to s.appConfiguration.requireAdminApprovalForManualWithdrawals,
          "orderClaimExpiryMinutes" to s.appConfiguration.orderClaimExpiryMinutes,
          "bankVerificationEndpointConfigured" to s.appConfiguration.bankVerificationEndpointConfigured,
          "updatedByAdminEmail" to s.appConfiguration.updatedByAdminEmail,
          "updatedAtEpochMs" to s.appConfiguration.updatedAtEpochMs,
        ),
      "userBalances" to s.userBalances,
      "userReservedBalances" to s.userReservedBalances,
      "frozenUsers" to s.frozenUsers.toList(),
      "userNames" to s.userNames,
    )

  @Suppress("UNCHECKED_CAST")
  fun decodeState(map: Map<String, Any?>?): SharedMarketplaceState {
    if (map == null) return SharedMarketplaceState()
    val bankAccounts =
      ((map["bankAccounts"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        UserBankAccount(
          id = m["id"] as? String ?: return@mapNotNull null,
          userId = m["userId"] as? String ?: return@mapNotNull null,
          accountHolderName = m["accountHolderName"] as? String ?: "",
          accountNumber = m["accountNumber"] as? String ?: "",
          ifscCode = m["ifscCode"] as? String ?: "",
          bankName = m["bankName"] as? String ?: "",
          verificationStatus =
            enumOrDefault(m["verificationStatus"] as? String, BankAccountVerificationStatus.VERIFIED),
          isPrimary = m["isPrimary"] as? Boolean ?: true,
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
          updatedAtEpochMs = (m["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val upiDetails =
      ((map["upiDetails"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        UserUpiDetail(
          id = m["id"] as? String ?: return@mapNotNull null,
          userId = m["userId"] as? String ?: return@mapNotNull null,
          upiId = m["upiId"] as? String ?: return@mapNotNull null,
          providerName = m["providerName"] as? String ?: "UPI",
          verificationStatus =
            enumOrDefault(
              m["verificationStatus"] as? String,
              BankAccountVerificationStatus.PENDING_VERIFICATION,
            ),
          isPrimary = m["isPrimary"] as? Boolean ?: false,
          isEnabled = m["isEnabled"] as? Boolean ?: true,
          verifiedAtEpochMs = (m["verifiedAtEpochMs"] as? Number)?.toLong(),
          verificationExpiresAtEpochMs = (m["verificationExpiresAtEpochMs"] as? Number)?.toLong(),
          verificationProvider = (m["verificationProvider"] as? String).orEmpty(),
          verificationMessage = (m["verificationMessage"] as? String).orEmpty(),
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val depositRequests =
      ((map["depositRequests"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        DepositRequest(
          id = m["id"] as? String ?: return@mapNotNull null,
          depositCode = m["depositCode"] as? String ?: "",
          userId = m["userId"] as? String ?: return@mapNotNull null,
          userName = m["userName"] as? String ?: "",
          amountInr = (m["amountInr"] as? Number)?.toDouble() ?: 0.0,
          paymentMethod = m["paymentMethod"] as? String ?: "",
          submittedUid = m["submittedUid"] as? String ?: "",
          transactionId = m["transactionId"] as? String ?: "",
          screenshotUri = m["screenshotUri"] as? String ?: "",
          status = enumOrDefault(m["status"] as? String, DepositStatus.PENDING),
          providerVerificationStatus =
            enumOrDefault(
              m["providerVerificationStatus"] as? String,
              ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED,
            ),
          providerVerificationNote = m["providerVerificationNote"] as? String ?: "",
          autoWithdrawalTriggered = m["autoWithdrawalTriggered"] as? Boolean ?: false,
          autoWithdrawalOrderId = m["autoWithdrawalOrderId"] as? String,
          reviewedByAdminEmail = m["reviewedByAdminEmail"] as? String,
          rejectionReason = m["rejectionReason"] as? String ?: "",
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
          approvedAtEpochMs = (m["approvedAtEpochMs"] as? Number)?.toLong(),
        )
      }

    val managedWithdrawals =
      ((map["managedWithdrawals"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        ManagedWithdrawalRequest(
          id = m["id"] as? String ?: return@mapNotNull null,
          requestId = m["requestId"] as? String ?: "",
          userId = m["userId"] as? String ?: return@mapNotNull null,
          userName = m["userName"] as? String ?: "",
          isAutomatic = m["isAutomatic"] as? Boolean ?: false,
          sourceDepositId = m["sourceDepositId"] as? String,
          method = enumOrDefault(m["method"] as? String, ManualWithdrawalMethod.UPI_ID),
          amountInr = (m["amountInr"] as? Number)?.toDouble() ?: 0.0,
          accountHolderName = m["accountHolderName"] as? String ?: "",
          bankAccountNumber = m["bankAccountNumber"] as? String ?: "",
          ifscCode = m["ifscCode"] as? String ?: "",
          bankName = m["bankName"] as? String ?: "",
          upiId = m["upiId"] as? String ?: "",
          qrPayload = m["qrPayload"] as? String ?: "",
          status = enumOrDefault(m["status"] as? String, ManagedWithdrawalStatus.PENDING),
          publicOrderId = m["publicOrderId"] as? String,
          rejectionReason = m["rejectionReason"] as? String ?: "",
          reviewedByAdminEmail = m["reviewedByAdminEmail"] as? String,
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
          updatedAtEpochMs = (m["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
          transactionId = (m["transactionId"] as? String).orEmpty(),
          payoutWallet = (m["payoutWallet"] as? String).orEmpty(),
          statusHistory =
            ((m["statusHistory"] as? List<Any?>).orEmpty()).mapNotNull { shItem ->
              val sh = shItem as? Map<String, Any?> ?: return@mapNotNull null
              OrderStatusHistoryEntry(
                status = (sh["status"] as? String).orEmpty(),
                changedAtLabel = (sh["changedAtLabel"] as? String).orEmpty(),
                changedAtEpochMs = (sh["changedAtEpochMs"] as? Number)?.toLong() ?: 0L,
                changedBy = (sh["changedBy"] as? String).orEmpty(),
                note = (sh["note"] as? String).orEmpty(),
              )
            },
        )
      }

    val publicOrders =
      ((map["publicOrders"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        PublicOrder(
          id = m["id"] as? String ?: return@mapNotNull null,
          orderId = m["orderId"] as? String ?: "",
          withdrawalId = m["withdrawalId"] as? String ?: "",
          ownerUserId = m["ownerUserId"] as? String ?: "",
          ownerUserName = m["ownerUserName"] as? String ?: "",
          amountInr = (m["amountInr"] as? Number)?.toDouble() ?: 0.0,
          rewardInr = (m["rewardInr"] as? Number)?.toDouble() ?: 0.0,
          cashbackPercent = (m["cashbackPercent"] as? Number)?.toDouble() ?: CASHBACK_RATE_PERCENT,
          isAutomatic = m["isAutomatic"] as? Boolean ?: false,
          method = enumOrDefault(m["method"] as? String, ManualWithdrawalMethod.UPI_ID),
          accountHolderName = m["accountHolderName"] as? String ?: "",
          bankAccountNumber = m["bankAccountNumber"] as? String ?: "",
          ifscCode = m["ifscCode"] as? String ?: "",
          bankName = m["bankName"] as? String ?: "",
          upiId = m["upiId"] as? String ?: "",
          qrPayload = m["qrPayload"] as? String ?: "",
          status = enumOrDefault(m["status"] as? String, PublicOrderStatus.AVAILABLE),
          claimedByUserId = m["claimedByUserId"] as? String,
          claimedByUserName = m["claimedByUserName"] as? String,
          claimedAtEpochMs = (m["claimedAtEpochMs"] as? Number)?.toLong(),
          claimExpiresAtEpochMs = (m["claimExpiresAtEpochMs"] as? Number)?.toLong(),
          activePaymentTxId = m["activePaymentTxId"] as? String,
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
          updatedAtEpochMs = (m["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val orderPaymentTransactions =
      ((map["orderPaymentTransactions"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        OrderPaymentTransaction(
          id = m["id"] as? String ?: return@mapNotNull null,
          orderId = m["orderId"] as? String ?: "",
          withdrawalId = m["withdrawalId"] as? String ?: "",
          payerUserId = m["payerUserId"] as? String ?: "",
          payerUserName = m["payerUserName"] as? String ?: "",
          payerSubmittedUid = m["payerSubmittedUid"] as? String ?: "",
          receiverUserId = m["receiverUserId"] as? String ?: "",
          receiverUserName = m["receiverUserName"] as? String ?: "",
          amountInr = (m["amountInr"] as? Number)?.toDouble() ?: 0.0,
          transactionId = m["transactionId"] as? String ?: "",
          screenshotUri = m["screenshotUri"] as? String ?: "",
          paymentMethodLabel = m["paymentMethodLabel"] as? String ?: "UPI / Bank",
          status = enumOrDefault(m["status"] as? String, PaymentTransactionStatus.PAYMENT_PENDING),
          providerVerificationStatus =
            enumOrDefault(
              m["providerVerificationStatus"] as? String,
              ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED,
            ),
          reviewedByAdminEmail = m["reviewedByAdminEmail"] as? String,
          rejectionReason = m["rejectionReason"] as? String ?: "",
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
          updatedAtEpochMs = (m["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val walletLedger =
      ((map["walletLedger"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        WalletLedgerEntry(
          id = m["id"] as? String ?: return@mapNotNull null,
          userId = m["userId"] as? String ?: "",
          referenceId = m["referenceId"] as? String ?: "",
          entryType = enumOrDefault(m["entryType"] as? String, LedgerEntryType.DEPOSIT_CREDIT),
          direction = enumOrDefault(m["direction"] as? String, LedgerDirection.CREDIT),
          amountInr = (m["amountInr"] as? Number)?.toDouble() ?: 0.0,
          balanceAfterInr = (m["balanceAfterInr"] as? Number)?.toDouble() ?: 0.0,
          note = m["note"] as? String ?: "",
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val adminApprovals =
      ((map["adminApprovals"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        AdminApprovalRecord(
          id = m["id"] as? String ?: return@mapNotNull null,
          targetType = m["targetType"] as? String ?: "",
          targetId = m["targetId"] as? String ?: "",
          userId = m["userId"] as? String ?: "",
          decision = m["decision"] as? String ?: "",
          amountInr = (m["amountInr"] as? Number)?.toDouble() ?: 0.0,
          adminEmail = m["adminEmail"] as? String ?: "",
          note = m["note"] as? String ?: "",
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val auditLogs =
      ((map["auditLogs"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        AuditLogEntry(
          id = m["id"] as? String ?: return@mapNotNull null,
          actorUid = m["actorUid"] as? String ?: "",
          actorEmail = m["actorEmail"] as? String ?: "",
          action = m["action"] as? String ?: "",
          entityType = m["entityType"] as? String ?: "",
          entityId = m["entityId"] as? String ?: "",
          summary = m["summary"] as? String ?: "",
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val providerEvents =
      ((map["paymentProviderEvents"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        PaymentProviderEvent(
          id = m["id"] as? String ?: return@mapNotNull null,
          eventType = m["eventType"] as? String ?: "",
          referenceId = m["referenceId"] as? String ?: "",
          transactionId = m["transactionId"] as? String ?: "",
          status =
            enumOrDefault(m["status"] as? String, ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED),
          details = m["details"] as? String ?: "",
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val cfgMap = map["appConfiguration"] as? Map<String, Any?>
    val appConfiguration =
      if (cfgMap != null) {
        AppConfiguration(
          id = cfgMap["id"] as? String ?: "global_config",
          autoWithdrawalEnabled = cfgMap["autoWithdrawalEnabled"] as? Boolean ?: true,
          autoWithdrawalRuleType =
            enumOrDefault(
              cfgMap["autoWithdrawalRuleType"] as? String,
              AutoWithdrawalRuleType.FULL_ELIGIBLE_BALANCE,
            ),
          autoWithdrawalFixedAmountInr =
            (cfgMap["autoWithdrawalFixedAmountInr"] as? Number)?.toDouble() ?: 1000.0,
          autoWithdrawalPercentage =
            (cfgMap["autoWithdrawalPercentage"] as? Number)?.toDouble() ?: 100.0,
          minWithdrawalInr = (cfgMap["minWithdrawalInr"] as? Number)?.toDouble() ?: 500.0,
          maxWithdrawalInr = (cfgMap["maxWithdrawalInr"] as? Number)?.toDouble() ?: 50000.0,
          cashbackInterestRatePercent =
            (cfgMap["cashbackInterestRatePercent"] as? Number)?.toDouble() ?: CASHBACK_RATE_PERCENT,
          interestHoldHours = (cfgMap["interestHoldHours"] as? Number)?.toInt() ?: 24,
          allowManualWithdrawal = cfgMap["allowManualWithdrawal"] as? Boolean ?: true,
          allowPublicOrderClaiming = cfgMap["allowPublicOrderClaiming"] as? Boolean ?: true,
          requireAdminApprovalForDeposits =
            cfgMap["requireAdminApprovalForDeposits"] as? Boolean ?: true,
          requireAdminApprovalForManualWithdrawals =
            cfgMap["requireAdminApprovalForManualWithdrawals"] as? Boolean ?: true,
          orderClaimExpiryMinutes = (cfgMap["orderClaimExpiryMinutes"] as? Number)?.toInt() ?: 15,
          bankVerificationEndpointConfigured =
            cfgMap["bankVerificationEndpointConfigured"] as? Boolean ?: false,
          updatedByAdminEmail = cfgMap["updatedByAdminEmail"] as? String ?: PRIMARY_ADMIN_EMAIL,
          updatedAtEpochMs = (cfgMap["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      } else {
        AppConfiguration()
      }

    val userBalances =
      ((map["userBalances"] as? Map<String, Any?>).orEmpty()).mapNotNull { (k, v) ->
        (v as? Number)?.toDouble()?.let { k to it }
      }.toMap()
    val userReservedBalances =
      ((map["userReservedBalances"] as? Map<String, Any?>).orEmpty()).mapNotNull { (k, v) ->
        (v as? Number)?.toDouble()?.let { k to it }
      }.toMap()
    val frozenUsers =
      ((map["frozenUsers"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet()
    val userNames =
      ((map["userNames"] as? Map<String, Any?>).orEmpty()).mapNotNull { (k, v) ->
        (v as? String)?.let { k to it }
      }.toMap()

    return SharedMarketplaceState(
      bankAccounts = bankAccounts,
      upiDetails = upiDetails,
      depositRequests = depositRequests,
      managedWithdrawals = managedWithdrawals,
      publicOrders = publicOrders,
      orderPaymentTransactions = orderPaymentTransactions,
      walletLedger = walletLedger,
      adminApprovals = adminApprovals,
      auditLogs = auditLogs,
      paymentProviderEvents = providerEvents,
      appConfiguration = appConfiguration,
      userBalances = userBalances,
      userReservedBalances = userReservedBalances,
      frozenUsers = frozenUsers,
      userNames = userNames,
    )
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: default
}
