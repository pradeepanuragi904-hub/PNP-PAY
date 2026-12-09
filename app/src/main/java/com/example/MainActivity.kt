package com.example

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.NetworkConnectivityMonitor
import com.example.data.OtpPurpose
import com.example.data.PnpPreferencesRepository
import com.example.data.ProfilePhotoStorage
import com.example.data.ProofImageStorage
import com.example.data.ReferralAttributionHelper
import com.example.firebase.FirebaseInitializer
import com.example.firebase.FirebasePhoneAuthManager
import com.example.firebase.PnpFirestoreRepository
import com.example.firebase.PnpMarketplaceFirestoreRepository
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.findActivity
import com.example.firebase.signOutFromFirebase
import com.example.model.CurrencyType
import com.example.model.OFFLINE_ERROR_MESSAGE
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.example.ui.components.AccountSecurityPopupDialog
import com.example.ui.components.HighestCommissionPopupDialog
import com.example.ui.components.LaunchSplashOverlay
import com.example.ui.components.LoadingOverlay
import com.example.ui.components.PnpBottomBar
import com.example.ui.components.PnpNavigationRail
import com.example.ui.components.PnpRoutes
import com.example.ui.components.StartupPopupStage
import com.example.data.AccountSnapshot
import com.example.ui.components.advanceStartupPopup
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.BuyOrdersHistoryScreen
import com.example.ui.screens.CashbackScreen
import com.example.ui.screens.ForgotPasswordScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MessageScreen
import com.example.ui.screens.MyAccountScreen
import com.example.ui.screens.OrderHistoryScreen
import com.example.ui.screens.OrderScreen
import com.example.ui.screens.PaymentHistoryScreen
import com.example.ui.screens.PaymentSectionScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.screens.ScoreScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TaskRewardScreen
import com.example.ui.screens.TeamScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.screens.UsdtDepositScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.WithdrawalScreen
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
import com.example.ui.theme.PnpPayTheme
import com.example.viewmodel.PnpPayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

class MainActivity : ComponentActivity() {
  private val latestIntentFlow = MutableStateFlow<Intent?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    FirebaseInitializer.ensureInitialized(applicationContext)
    latestIntentFlow.value = intent
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )
    setContent {
      PnpPayTheme {
        PnpPayApp(latestIntentFlow = latestIntentFlow)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    latestIntentFlow.value = intent
  }
}

@Composable
fun PnpPayApp(latestIntentFlow: StateFlow<Intent?> = MutableStateFlow(null)) {
  val activityContext = LocalContext.current
  val context = activityContext.applicationContext
  val firebaseInitResult = remember(context) { FirebaseInitializer.ensureInitialized(context) }
  val firebaseConfigured = firebaseInitResult.isSuccess
  val prefsRepo = remember { PnpPreferencesRepository(context) }
  val firestoreRepo =
    remember(context, firebaseConfigured) {
      if (firebaseConfigured) PnpFirestoreRepository(context) else null
    }
  val marketplaceRepo =
    remember(context, firebaseConfigured) {
      if (firebaseConfigured) PnpMarketplaceFirestoreRepository(context) else null
    }
  val proofImageStorage = remember(context) { ProofImageStorage(context) }
  val photoStorage = remember(context) { ProfilePhotoStorage(context) }
  val connectivityMonitor = remember(context) { NetworkConnectivityMonitor(context) }
  val phoneAuthManager =
    remember(activityContext) {
      FirebasePhoneAuthManager(
        context = context,
        activityProvider = { activityContext.findActivity() },
      )
    }
  val viewModel: PnpPayViewModel =
    viewModel(
      factory =
        PnpPayViewModel.Factory(
          repo = prefsRepo,
          firestoreRepo = firestoreRepo,
          marketplaceRepo = marketplaceRepo,
          proofImageStorage = proofImageStorage,
          connectivityFlow = connectivityMonitor.isOnline,
          phoneAuthGateway = phoneAuthManager,
          firebaseAuthProvider = { runCatching { FirebaseInitializer.getAuth(context) }.getOrNull() },
        )
    )

  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val latestIntent by latestIntentFlow.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val credentialManagerLazy = remember(activityContext) { lazy { CredentialManager.create(activityContext) } }
  var firebaseUser by remember { mutableStateOf<FirebaseUser?>(null) }
  var paymentCurrencyOverride by remember { mutableStateOf<CurrencyType?>(null) }
  var showPaymentHistory by remember { mutableStateOf(false) }
  var authDraftCountryCode by remember { mutableStateOf("+91") }
  var authDraftMobile by remember { mutableStateOf("") }
  var showSplash by remember { mutableStateOf(true) }
  var startupPopupStage by rememberSaveable { mutableStateOf(StartupPopupStage.ACCOUNT_SECURITY) }
  var hasShownOrderMoneySafeAlert by rememberSaveable { mutableStateOf(false) }
  var hasAttemptedOneTapAutoSignIn by remember { mutableStateOf(false) }
  var autoSignInJob by remember { mutableStateOf<Job?>(null) }

  DisposableEffect(connectivityMonitor) {
    connectivityMonitor.start()
    onDispose { connectivityMonitor.stop() }
  }

  LaunchedEffect(firebaseConfigured) {
    if (!firebaseConfigured) return@LaunchedEffect
    yield()
    val authInstance =
      withContext(Dispatchers.IO) {
        runCatching { FirebaseInitializer.getAuth(context) }.getOrNull()
      } ?: return@LaunchedEffect
    val listener = FirebaseAuth.AuthStateListener { auth ->
      if (!phoneAuthManager.isSuppressingAuthStateChanges) {
        firebaseUser = auth.currentUser
      }
    }

    authInstance.addAuthStateListener(listener)
    try {
      val existing = authInstance.currentUser
      if (!phoneAuthManager.isSuppressingAuthStateChanges) {
        firebaseUser = existing
        if (existing != null) {
          val snapshot = AccountSnapshot(
            userId = existing.uid,
            normalizedMobile = existing.phoneNumber.orEmpty(),
            email = existing.email.orEmpty()
          )
          firestoreRepo?.ensureUserAccountInitialized(snapshot)
          viewModel.onFirebaseUserAuthenticated(existing)
        }
      }

      awaitCancellation()
    } finally {
      authInstance.removeAuthStateListener(listener)
    }
  }

  LaunchedEffect(latestIntent) {
    val attrFromIntent = ReferralAttributionHelper.extractReferralFromIntent(latestIntent)
    if (attrFromIntent != null) {
      viewModel.captureReferralAttribution(
        referralCode = attrFromIntent.referralCode,
        source = attrFromIntent.source,
        apkDownloaded = attrFromIntent.apkDownloaded,
      )
    }
  }

  LaunchedEffect(Unit) {
    yield()
    if (!state.isAuthenticated && state.pendingReferralAttribution == null) {
      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      val clipText = runCatching { cm?.primaryClip?.getItemAt(0)?.text?.toString() }.getOrNull()
      val clipAttr = ReferralAttributionHelper.parseClipboardReferralToken(clipText)
      if (clipAttr != null) {
        viewModel.captureReferralAttribution(
          referralCode = clipAttr.referralCode,
          source = clipAttr.source,
          apkDownloaded = clipAttr.apkDownloaded,
        )
      }
    }
  }

  LaunchedEffect(showSplash, startupPopupStage, firebaseConfigured) {
    if (
      firebaseConfigured &&
        !showSplash &&
        startupPopupStage == StartupPopupStage.DISMISSED &&
        !hasAttemptedOneTapAutoSignIn &&
        firebaseUser == null
    ) {
      hasAttemptedOneTapAutoSignIn = true
      autoSignInJob =
        scope.launch {
          attemptAutoSignIn(
            context = activityContext,
            credentialManager = credentialManagerLazy.value,
            onAuthSuccess = { user ->
              firebaseUser = user
              if (user != null) {
                viewModel.onFirebaseUserAuthenticated(user)
              }
            },
            onUnauthenticated = {},
            scope = this,
          )
        }
    }
  }

  LaunchedEffect(firebaseUser?.uid) {
    paymentCurrencyOverride = null
    showPaymentHistory = false
    val currentUser = firebaseUser
    if (currentUser != null) {
      viewModel.onFirebaseUserAuthenticated(currentUser)
    }
  }

  fun showToastMessage(msg: String) {
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(msg)
    }
  }

  val authRoutes = setOf(PnpRoutes.LOGIN, PnpRoutes.REGISTER, PnpRoutes.FORGOT_PASSWORD)

  LaunchedEffect(state.isAuthenticated, currentRoute) {
    if (state.isAuthenticated && currentRoute in authRoutes) {
      navController.navigate(PnpRoutes.HOME) {
        popUpTo(PnpRoutes.LOGIN) { inclusive = true }
        launchSingleTop = true
      }
    } else if (!state.isAuthenticated && currentRoute != null && currentRoute !in authRoutes) {
      navController.navigate(PnpRoutes.LOGIN) {
        popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
        launchSingleTop = true
      }
    }
  }

  val topLevelRoutes =
    setOf(
      PnpRoutes.HOME,
      PnpRoutes.PAYMENT,
      PnpRoutes.ORDER,
      PnpRoutes.STATISTICS,
      PnpRoutes.ACCOUNT,
    )

  fun navigateTopLevel(route: String) {
    navController.navigate(route) {
      popUpTo(PnpRoutes.HOME) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  fun navigateTo(route: String) {
    if (route in topLevelRoutes) {
      navigateTopLevel(route)
    } else {
      navController.navigate(route) { launchSingleTop = true }
    }
  }

  fun signOut() {
    scope.launch {
      autoSignInJob?.cancel()
      autoSignInJob = null
      runCatching { signOutFromFirebase(context) }
      firebaseUser = null
      viewModel.signOut()
    }
  }

  LaunchedEffect(state.isAuthenticated, currentRoute) {
    if (state.isAuthenticated && currentRoute == PnpRoutes.LOGIN) {
      navController.navigate(PnpRoutes.HOME) {
        popUpTo(PnpRoutes.LOGIN) { inclusive = true }
        launchSingleTop = true
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWideScreen = maxWidth >= 700.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (state.isAuthenticated && !isWideScreen) {
          PnpBottomBar(
            currentRoute = currentRoute,
            onNavigate = ::navigateTopLevel,
          )
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (state.isAuthenticated && isWideScreen) {
          PnpNavigationRail(
            currentRoute = currentRoute,
            onNavigate = ::navigateTopLevel,
          )
        }

        Box(
          modifier = Modifier
            .fillMaxSize()
            .weight(1f),
        ) {
          NavHost(
            navController = navController,
            startDestination = PnpRoutes.LOGIN,
            modifier = Modifier.fillMaxSize(),
          ) {

            composable(PnpRoutes.LOGIN) {
              LoginScreen(
                state = state,
                initialCountryCode = authDraftCountryCode,
                initialMobile = authDraftMobile,
                onSendLoginOtp = { fullMobile, onDone ->
                  viewModel.sendAuthOtp(fullMobile, OtpPurpose.LOGIN, onDone)
                },
                onRefreshLoginPuzzle = viewModel::refreshLoginPuzzle,
                onNavigateToForgotPassword = { code, mobile ->
                  authDraftCountryCode = code
                  authDraftMobile = mobile
                  viewModel.clearTransientOtpState()
                  viewModel.refreshForgotPasswordPuzzle()
                  navController.navigate(PnpRoutes.FORGOT_PASSWORD) { launchSingleTop = true }
                },
                onNavigateToRegister = { code, mobile ->
                  authDraftCountryCode = code
                  authDraftMobile = mobile
                  viewModel.clearTransientOtpState()
                  navController.navigate(PnpRoutes.REGISTER) { launchSingleTop = true }
                },
                onShowMessage = ::showToastMessage,
                onGoogleSignInSuccess = { user ->
                  firebaseUser = user
                  if (user != null) {
                    viewModel.onFirebaseUserAuthenticated(user)
                    showToastMessage("Signed in as ${user.displayName ?: user.email ?: "Google User"}")
                  } else {
                    showToastMessage("Google Sign-In did not return a Firebase user session.")
                  }
                },
                signInScope = scope,
                onBeforeGoogleSignIn = {
                  autoSignInJob?.cancel()
                  autoSignInJob = null
                },
                firebaseInitError =
                  (firebaseInitResult as? FirebaseInitializer.InitResult.Failed)?.reason,
              )
            }

            composable(PnpRoutes.REGISTER) {
              RegistrationScreen(
                state = state,
                initialCountryCode = authDraftCountryCode,
                initialMobile = authDraftMobile,
                onCheckMobileExists = viewModel::checkMobileRegistered,
                onSendRegisterOtp = { fullMobile, onDone ->
                  viewModel.sendAuthOtp(fullMobile, OtpPurpose.REGISTRATION, onDone)
                },
                onRefreshRegisterPuzzle = viewModel::refreshRegisterPuzzle,
                onRegisterAccount = viewModel::registerAccount,
                onAlreadyRegisteredNavigateToLogin = { code, mobile ->
                  authDraftCountryCode = code
                  authDraftMobile = mobile
                  viewModel.clearTransientOtpState()
                  navController.popBackStack(PnpRoutes.LOGIN, inclusive = false)
                },
                onBackToLogin = {
                  viewModel.clearTransientOtpState()
                  navController.popBackStack()
                },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.FORGOT_PASSWORD) {
              ForgotPasswordScreen(
                state = state,
                initialCountryCode = authDraftCountryCode,
                initialMobile = authDraftMobile,
                onRequestForgotOtp = viewModel::requestForgotPasswordOtp,
                onResendForgotOtp = { fullMobile, onDone ->
                  viewModel.sendAuthOtp(fullMobile, OtpPurpose.PASSWORD_RESET, onDone)
                },
                onVerifyForgotOtp = viewModel::verifyForgotPasswordOtp,
                onCompletePasswordReset = viewModel::completePasswordReset,
                onRefreshForgotPasswordPuzzle = viewModel::refreshForgotPasswordPuzzle,
                onResetCompleteToLogin = { code, mobile, message ->
                  authDraftCountryCode = code
                  authDraftMobile = mobile
                  showToastMessage(message)
                  navController.popBackStack(PnpRoutes.LOGIN, inclusive = false)
                },
                onBackToLogin = {
                  viewModel.clearTransientOtpState()
                  navController.popBackStack()
                },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.HOME) {
              HomeScreen(
                state = state,
                onNavigate = ::navigateTo,
                onOpenUsdtPayments = {
                  viewModel.clearSelectedUsdtDeposit()
                  navigateTo(PnpRoutes.USDT_DEPOSIT)
                },
                onOpenWallet = { navigateTo(PnpRoutes.WALLET) },
                onOpenPayment = { navigateTo(PnpRoutes.PAYMENT) },
                onOpenOrders = { navigateTo(PnpRoutes.ORDER) },
                onOpenAccount = { navigateTo(PnpRoutes.ACCOUNT) },
                onOpenMessages = { navigateTo(PnpRoutes.MESSAGES) },
                onOpenStatistics = { navigateTo(PnpRoutes.STATISTICS) },
                onOpenTaskReward = { navigateTo(PnpRoutes.TASK_REWARD) },
                onOpenCashback = { navigateTo(PnpRoutes.CASHBACK) },
                onOpenTeam = { navigateTo(PnpRoutes.TEAM) },
                onOpenTutorial = { navigateTo(PnpRoutes.TUTORIAL) },
                onOpenScore = { navigateTo(PnpRoutes.SCORE) },
                onOpenAdmin = { navigateTo(PnpRoutes.ADMIN_PANEL) },
                onSignOut = ::signOut,
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.PAYMENT) {
              if (showPaymentHistory || paymentCurrencyOverride != null) {
                BackHandler {
                  paymentCurrencyOverride = null
                  showPaymentHistory = false
                }
                PaymentHistoryScreen(
                  state = state,
                  initialCurrency = paymentCurrencyOverride ?: state.preferredCurrency,
                  onCurrencySelected = viewModel::setPreferredCurrency,
                  onOpenOrderByCode = { code ->
                    when {
                      viewModel.selectOrderByCode(code) -> navigateTo(PnpRoutes.ORDER_DETAIL)
                      viewModel.selectUsdtDepositByCode(code) -> navigateTo(PnpRoutes.USDT_DEPOSIT)
                      else -> showToastMessage("Reference $code is an archived entry")
                    }
                  },
                  onOpenUsdtDeposit = {
                    viewModel.clearSelectedUsdtDeposit()
                    navigateTo(PnpRoutes.USDT_DEPOSIT)
                  },
                  onOpenWallet = { navigateTo(PnpRoutes.WALLET) },
                  onShowMessage = ::showToastMessage,
                  onBack = {
                    paymentCurrencyOverride = null
                    showPaymentHistory = false
                  },
                )
              } else {
                PaymentSectionScreen(
                  state = state,
                  onReceiveOrder = { paymentOrder ->
                    viewModel.receivePaymentSectionOrder(paymentOrder) { msg ->
                      showToastMessage(msg)
                      navigateTo(PnpRoutes.ORDER_DETAIL)
                    }
                  },
                  onOpenHistory = { showPaymentHistory = true },
                  onShowMessage = ::showToastMessage,
                )
              }
            }

            composable(PnpRoutes.ORDER) {
              OrderHistoryScreen(
                state = state,
                onOpenOrderDetail = { navigateTo(PnpRoutes.ORDER_DETAIL) },
                onOpenMessages = { navigateTo(PnpRoutes.MESSAGES) },
                onOpenProfile = { navigateTopLevel(PnpRoutes.ACCOUNT) },
                onSelectOrderByCode = viewModel::selectOrderByCode,
                onSelectUsdtOrderByCode = viewModel::selectUsdtDepositByCode,
                onOpenUsdtOrderDetail = { navigateTo(PnpRoutes.USDT_DEPOSIT) },
                onCopyOrderId = { code -> showToastMessage("Order ID $code copied") },
              )
            }

            composable(PnpRoutes.ORDER_DETAIL) {
              OrderScreen(
                state = state,
                onSelectOrder = viewModel::selectOrder,
                onAttachReceipt = viewModel::attachOrderReceipt,
                onCancelOrder = { code ->
                  viewModel.cancelOrder(code, ::showToastMessage)
                },
                onContinueOrder = { code ->
                  viewModel.continueOrderPreview(code, ::showToastMessage)
                },
                onShowMessage = ::showToastMessage,
                onBack = { navController.popBackStack() },
                initialShowMoneySafeDialog = !hasShownOrderMoneySafeAlert,
                onMoneySafeAlertShown = { hasShownOrderMoneySafeAlert = true },
                onUpdatePayoutWallet = viewModel::updateOrderPayoutWalletName,
                onUploadScreenshot = viewModel::uploadOrderScreenshot,
              )
            }

            composable(PnpRoutes.BUY_ORDERS) {
              BuyOrdersHistoryScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.STATISTICS) {
              StatisticsScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.ACCOUNT) {
              MyAccountScreen(
                state = state,
                onSignOut = ::signOut,
                onOpenWallet = { navigateTo(PnpRoutes.WALLET) },
                onOpenMessages = { navigateTo(PnpRoutes.MESSAGES) },
                onOpenTutorial = { navigateTo(PnpRoutes.TUTORIAL) },
                onOpenTeam = { navigateTo(PnpRoutes.TEAM) },
                onUploadProfilePhoto = { uri, onDone ->
                  viewModel.uploadProfilePhoto(uri, photoStorage, onDone)
                },
                onRemoveProfilePhoto = { onDone ->
                  viewModel.removeProfilePhoto(photoStorage, onDone)
                },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.WALLET) {
              WalletScreen(
                state = state,
                onAddUpi = viewModel::addUpiAccount,
                onDeleteUpi = viewModel::deleteUpiAccount,
                onToggleUpiEnabled = { id, enabled, onDone ->
                  viewModel.toggleUpiAccountEnabled(id, enabled) { ok, msg ->
                    showToastMessage(msg)
                    onDone(ok, msg)
                  }
                },
                onVerifyUpi = { id, onDone ->
                  viewModel.verifyUpiAccount(id) { ok, msg ->
                    showToastMessage(msg)
                    onDone(ok, msg)
                  }
                },
                onSubmitDeposit = { amountInr, onDone ->
                  viewModel.submitWalletDeposit(
                    amountInr = amountInr,
                    onRedirectUrl = { url ->
                      runCatching {
                        val intent =
                          Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                          }
                        context.startActivity(intent)
                      }.onFailure {
                        showToastMessage("Unable to open payment gateway URL on this device.")
                      }
                    },
                    onDone = { ok, msg ->
                      if (ok) showToastMessage(msg)
                      onDone(ok, msg)
                    },
                  )
                },
                onSubmitPayout = { amountInr, upiId, onDone ->
                  viewModel.submitWalletPayout(amountInr, upiId) { ok, msg ->
                    if (ok) showToastMessage(msg)
                    onDone(ok, msg)
                  }
                },
                onOpenNotifications = { navigateTo(PnpRoutes.MESSAGES) },
                onOpenFullHistory = {
                  paymentCurrencyOverride = CurrencyType.INR
                  showPaymentHistory = true
                  navigateTopLevel(PnpRoutes.PAYMENT)
                },
                onOpenUsdtDeposit = {
                  viewModel.clearSelectedUsdtDeposit()
                  navigateTo(PnpRoutes.USDT_DEPOSIT)
                },
                onOpenWithdrawal = { navigateTo(PnpRoutes.WITHDRAWAL) },
                onSaveUsdtWallet = { network, address, label, editingWalletId, onDone ->
                  viewModel.addOrUpdateUsdtWallet(network, address, label, editingWalletId) { ok, msg ->
                    if (ok) showToastMessage(msg)
                    onDone(ok, msg)
                  }
                },
                onDeleteUsdtWallet = { walletId, onDone ->
                  viewModel.deleteUsdtWallet(walletId) { ok, msg ->
                    showToastMessage(msg)
                    onDone(ok, msg)
                  }
                },
                onBack = { navController.popBackStack() },
              )
            }

            composable(PnpRoutes.WITHDRAWAL) {
              WithdrawalScreen(
                state = state,
                onSelectUsdtNetwork = viewModel::selectUsdtNetwork,
                onSubmitWithdrawal = { mode, amount, destination, network, onDone ->
                  viewModel.submitPremiumWithdrawalRequest(
                    mode = mode,
                    amount = amount,
                    destination = destination,
                    usdtNetwork = network,
                    onDone = onDone,
                  )
                },
                onOpenWallet = { navigateTo(PnpRoutes.WALLET) },
                onOpenNotifications = { navigateTo(PnpRoutes.MESSAGES) },
                onShowMessage = ::showToastMessage,
                onBack = { navController.popBackStack() },
              )
            }

            composable(PnpRoutes.ADMIN_PANEL) {
              BackHandler { navController.popBackStack() }
              AdminPanelScreen(
                state = state,
                onSearchOrder = viewModel::adminSearchOrderById,
                onApproveWithdrawal = viewModel::adminApproveManagedWithdrawal,
                onRejectWithdrawal = viewModel::adminRejectManagedWithdrawal,
                onCompleteWithdrawal = viewModel::adminCompleteManagedWithdrawal,
                onApproveDeposit = viewModel::adminApproveDeposit,
                onRejectDeposit = viewModel::adminRejectDeposit,
                onVerifyPublicPayment = viewModel::adminVerifyPublicOrderPayment,
                onApproveUsdtDeposit = viewModel::adminApproveUsdtDeposit,
                onRejectUsdtDeposit = viewModel::adminRejectUsdtDeposit,
                onSearchUser = viewModel::adminSearchUser,
                onShowMessage = ::showToastMessage,
                onBack = { navController.popBackStack() },
              )
            }

            composable(PnpRoutes.USDT_DEPOSIT) {
              UsdtDepositScreen(
                state = state,
                onSelectNetwork = viewModel::selectUsdtNetwork,
                onSubmitDeposit = viewModel::submitUsdtDeposit,
                onBack = { navController.popBackStack() },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.MESSAGES) {
              MessageScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.TASK_REWARD) {
              TaskRewardScreen(
                state = state,
                onClaimReward = viewModel::claimTaskReward,
                onBack = { navController.popBackStack() },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.CASHBACK) {
              CashbackScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.TEAM) {
              TeamScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.TUTORIAL) {
              TutorialScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.SCORE) {
              ScoreScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onShowMessage = ::showToastMessage,
              )
            }
          }
        }
      }
    }

    if (showSplash) {
      LaunchSplashOverlay(onSplashFinished = { showSplash = false })
    }
  }
}
