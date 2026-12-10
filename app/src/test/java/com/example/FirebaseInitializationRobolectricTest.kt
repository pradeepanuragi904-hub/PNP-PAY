package com.example

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.credentials.CredentialManager
import androidx.test.core.app.ApplicationProvider
import com.example.firebase.FirebaseInitializer
import com.example.firebase.PnpFirestoreRepository
import com.example.firebase.PnpMarketplaceFirestoreRepository
import com.example.firebase.isFirebaseConfigured
import com.example.firebase.onGoogleSignInClicked
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseInitializationRobolectricTest {

  @Test
  fun firebaseApp_auth_and_firestore_initializeOnce_and_succeed() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val first = FirebaseInitializer.ensureInitialized(context)
    assertTrue("Expected Firebase initialization to succeed: ${first.diagnosticMessage}", first.isSuccess)

    val second = FirebaseInitializer.ensureInitialized(context)
    assertTrue("Expected repeated initialization to stay Ready", second.isSuccess)
    assertEquals(1, FirebaseApp.getApps(context).size)

    val app = FirebaseApp.getInstance()
    assertNotNull(app)
    assertEquals("gen-lang-client-0827302846", app.options.projectId)
    assertSame(app, FirebaseInitializer.getApp(context))

    val auth = FirebaseAuth.getInstance()
    assertNotNull(auth)
    assertSame(auth, FirebaseInitializer.getAuth(context))

    val defaultFirestore = FirebaseFirestore.getInstance()
    assertNotNull(defaultFirestore)

    val namedFirestore = FirebaseInitializer.getFirestore(context)
    assertNotNull(namedFirestore)
    assertEquals(
      "ai-studio-android-pnppay-65c450d8-b9e8-42d3-a21f-04a55ae0897c",
      context.getString(R.string.firestore_database_id),
    )

    assertTrue(isFirebaseConfigured(context))
    assertEquals("gen-lang-client-0827302846", context.getString(R.string.project_id))
    assertEquals("553758858584", context.getString(R.string.gcm_defaultSenderId))
    assertTrue(context.getString(R.string.google_app_id).startsWith("1:553758858584:android:"))
    assertTrue(context.getString(R.string.google_api_key).isNotBlank())
    assertEquals(
      "553758858584-kl56t6kk2fnm2ecf00784nvjcd4dldg2.apps.googleusercontent.com",
      context.getString(R.string.default_web_client_id),
    )

    // Verify repositories initialize cleanly without throwing uninitialized errors
    val repo = PnpFirestoreRepository(context)
    val marketplaceRepo = PnpMarketplaceFirestoreRepository(context)
    assertNotNull(repo)
    assertNotNull(marketplaceRepo)
  }

  @Test
  fun firebaseInitProvider_isDeclaredInMergedManifest() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pkgInfo =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
          context.packageName,
          PackageManager.PackageInfoFlags.of(PackageManager.GET_PROVIDERS.toLong()),
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PROVIDERS)
      }
    val hasProvider =
      pkgInfo.providers?.any { it.name == "com.google.firebase.provider.FirebaseInitProvider" } == true
    assertTrue("FirebaseInitProvider must be declared in merged manifest", hasProvider)
  }

  @Test
  fun googleSignInClicked_withActivityContext_doesNotFailWithFirebaseNotInitializedError() {
    val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
    val credentialManager = CredentialManager.create(activity)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var reportedError: String? = null
    onGoogleSignInClicked(
      context = activity,
      credentialManager = credentialManager,
      onAuthSuccess = {},
      onAuthError = { reportedError = it },
      scope = scope,
      onAuthCancelled = {},
    )

    assertFalse(
      "Unexpected 'Firebase is not initialized yet' error: $reportedError",
      reportedError?.contains("Firebase is not initialized yet", ignoreCase = true) == true,
    )
    assertTrue(FirebaseApp.getApps(activity).isNotEmpty())
  }
}
