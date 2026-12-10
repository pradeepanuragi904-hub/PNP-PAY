package com.example.firebase

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Centralized, thread-safe Firebase initialization bridge.
 *
 * Ensures [FirebaseApp] is initialized at most once using [Context.getApplicationContext] and
 * provides non-sensitive diagnostics if Google Services resources or [FirebaseInitProvider]
 * are missing or failed during startup.
 */
object FirebaseInitializer {
  private const val TAG = "FirebaseInit"
  private const val FIREBASE_INIT_PROVIDER = "com.google.firebase.provider.FirebaseInitProvider"
  private val initLock = Any()

  @Volatile private var lastDiagnosticMessage: String = "Not initialized yet"

  sealed interface InitResult {
    val isSuccess: Boolean
    val diagnosticMessage: String

    data class Ready(
      val app: FirebaseApp,
      val alreadyInitialized: Boolean,
      override val diagnosticMessage: String,
    ) : InitResult {
      override val isSuccess: Boolean = true
    }

    data class Failed(
      val reason: String,
      val error: Throwable? = null,
    ) : InitResult {
      override val isSuccess: Boolean = false
      override val diagnosticMessage: String = reason
    }
  }

  fun ensureInitialized(context: Context): InitResult {
    val appCtx = context.applicationContext ?: context

    existingDefaultApp(appCtx)?.let { existing ->
      val msg = buildReadySummary(appCtx, existing, alreadyInitialized = true)
      lastDiagnosticMessage = msg
      return InitResult.Ready(existing, alreadyInitialized = true, diagnosticMessage = msg)
    }

    synchronized(initLock) {
      existingDefaultApp(appCtx)?.let { existing ->
        val msg = buildReadySummary(appCtx, existing, alreadyInitialized = true)
        lastDiagnosticMessage = msg
        return InitResult.Ready(existing, alreadyInitialized = true, diagnosticMessage = msg)
      }

      val providerPresent = isFirebaseInitProviderDeclared(appCtx)
      val resourceOptions = runCatching { FirebaseOptions.fromResource(appCtx) }.getOrNull()
      val missingKeys = collectMissingResourceDiagnostics(appCtx)

      if (resourceOptions == null) {
        val reason =
          "FirebaseOptions.fromResource returned null for package=${appCtx.packageName}, " +
            "providerDeclared=$providerPresent, missingResources=$missingKeys"
        lastDiagnosticMessage = reason
        Log.e(TAG, reason)
        return InitResult.Failed(reason)
      }

      return try {
        val initialized =
          FirebaseApp.initializeApp(appCtx)
            ?: existingDefaultApp(appCtx)

        if (initialized == null) {
          val reason =
            "FirebaseApp.initializeApp returned null (package=${appCtx.packageName}, " +
              "projectId=${resourceOptions.projectId}, providerDeclared=$providerPresent)"
          lastDiagnosticMessage = reason
          Log.e(TAG, reason)
          InitResult.Failed(reason)
        } else {
          val msg = buildReadySummary(appCtx, initialized, alreadyInitialized = false)
          lastDiagnosticMessage = msg
          Log.i(TAG, msg)
          InitResult.Ready(initialized, alreadyInitialized = false, diagnosticMessage = msg)
        }
      } catch (t: Throwable) {
        val reason =
          "FirebaseApp.initializeApp failed (${t.javaClass.simpleName}: ${t.message ?: "unknown"}), " +
            "package=${appCtx.packageName}, providerDeclared=$providerPresent, missingResources=$missingKeys"
        lastDiagnosticMessage = reason
        Log.e(TAG, reason, t)
        InitResult.Failed(reason, t)
      }
    }
  }

  fun isInitialized(context: Context): Boolean = ensureInitialized(context).isSuccess

  fun getLastDiagnosticSummary(): String = lastDiagnosticMessage

  fun getApp(context: Context): FirebaseApp {
    return when (val res = ensureInitialized(context)) {
      is InitResult.Ready -> res.app
      is InitResult.Failed -> throw IllegalStateException(res.reason, res.error)
    }
  }

  fun getAuth(context: Context): FirebaseAuth {
    val app = getApp(context)
    return FirebaseAuth.getInstance(app)
  }

  fun getFirestore(context: Context): FirebaseFirestore {
    val appCtx = context.applicationContext ?: context
    val app = getApp(appCtx)
    val dbId = appCtx.getString(R.string.firestore_database_id).trim()
    return if (dbId.isNotEmpty()) {
      FirebaseFirestore.getInstance(app, dbId)
    } else {
      FirebaseFirestore.getInstance(app)
    }
  }

  private fun existingDefaultApp(appCtx: Context): FirebaseApp? {
    return runCatching {
      val apps = FirebaseApp.getApps(appCtx)
      if (apps.isNotEmpty()) {
        runCatching { FirebaseApp.getInstance() }.getOrElse { apps.first() }
      } else {
        null
      }
    }.getOrNull()
  }

  private fun isFirebaseInitProviderDeclared(context: Context): Boolean {
    return runCatching {
      val pm = context.packageManager
      val pkgInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(PackageManager.GET_PROVIDERS.toLong()),
          )
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(context.packageName, PackageManager.GET_PROVIDERS)
        }
      pkgInfo.providers?.any { it.name == FIREBASE_INIT_PROVIDER } == true
    }.getOrDefault(false)
  }

  private fun collectMissingResourceDiagnostics(context: Context): List<String> {
    val expected =
      listOf(
        "google_app_id" to R.string.google_app_id,
        "google_api_key" to R.string.google_api_key,
        "project_id" to R.string.project_id,
        "gcm_defaultSenderId" to R.string.gcm_defaultSenderId,
        "default_web_client_id" to R.string.default_web_client_id,
        "firestore_database_id" to R.string.firestore_database_id,
      )
    return expected.mapNotNull { (resName, directId) ->
      val value = runCatching { context.getString(directId) }.getOrNull()
      if (value.isNullOrBlank()) resName else null
    }
  }

  private fun buildReadySummary(
    context: Context,
    app: FirebaseApp,
    alreadyInitialized: Boolean,
  ): String {
    val opts = app.options
    val dbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrNull().orEmpty()
    val hasWebClientId =
      runCatching { context.getString(R.string.default_web_client_id).isNotBlank() }.getOrDefault(false)
    return "Firebase ready (name=${app.name}, alreadyInitialized=$alreadyInitialized, " +
      "projectId=${opts.projectId}, appIdPresent=${opts.applicationId.isNotBlank()}, " +
      "apiKeyPresent=${opts.apiKey.isNotBlank()}, webClientIdPresent=$hasWebClientId, " +
      "databaseId=${dbId.ifBlank { "(default)" }})"
  }
}
