package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.PnpPreferencesRepository
import com.example.model.CurrencyType
import com.example.ui.components.LoadingOverlay
import com.example.ui.components.PnpBottomBar
import com.example.ui.components.PnpNavigationRail
import com.example.ui.components.PnpRoutes
import com.example.ui.screens.CashbackScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessageScreen
import com.example.ui.screens.MyAccountScreen
import com.example.ui.screens.OrderScreen
import com.example.ui.screens.PaymentHistoryScreen
import com.example.ui.screens.ScoreScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TeamScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpPayTheme
import com.example.viewmodel.PnpPayViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )
    setContent {
      PnpPayTheme {
        PnpPayApp()
      }
    }
  }
}

@Composable
fun PnpPayApp() {
  val context = LocalContext.current.applicationContext
  val prefsRepo = remember { PnpPreferencesRepository(context) }
  val viewModel: PnpPayViewModel = viewModel(factory = PnpPayViewModel.Factory(prefsRepo))

  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var paymentCurrencyOverride by remember { mutableStateOf<CurrencyType?>(null) }

  fun showToastMessage(msg: String) {
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(msg)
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
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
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

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpandedScreen = maxWidth >= 840.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = PnpBackground,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!isExpandedScreen && currentRoute in topLevelRoutes) {
          PnpBottomBar(
            currentRoute = currentRoute,
            onNavigate = { route ->
              if (route == PnpRoutes.PAYMENT) {
                paymentCurrencyOverride = null
              }
              navigateTopLevel(route)
            },
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isExpandedScreen) {
          PnpNavigationRail(
            currentRoute = currentRoute,
            onNavigate = { route ->
              if (route == PnpRoutes.PAYMENT) {
                paymentCurrencyOverride = null
              }
              navigateTopLevel(route)
            },
          )
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = PnpRoutes.HOME,
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
          ) {
            composable(PnpRoutes.HOME) {
              HomeScreen(
                state = state,
                onNavigate = ::navigateTo,
                onOpenUsdtPayments = {
                  paymentCurrencyOverride = CurrencyType.USDT
                  navigateTopLevel(PnpRoutes.PAYMENT)
                },
                onDeposit = { amount, method ->
                  viewModel.requestDepositPreview(amount, method, ::showToastMessage)
                },
                onWithdraw = { amount, target ->
                  viewModel.requestWithdrawalPreview(amount, target, ::showToastMessage)
                },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.PAYMENT) {
              PaymentHistoryScreen(
                state = state,
                initialCurrency = paymentCurrencyOverride ?: state.preferredCurrency,
                onCurrencySelected = viewModel::setPreferredCurrency,
                onOpenOrderByCode = { code ->
                  if (viewModel.selectOrderByCode(code)) {
                    navigateTopLevel(PnpRoutes.ORDER)
                  } else {
                    showToastMessage("Reference $code is a sample archived entry")
                  }
                },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.ORDER) {
              OrderScreen(
                state = state,
                onSelectOrder = viewModel::selectOrder,
                onCreateOrder = { amount ->
                  viewModel.createNewPreviewOrder(amount, ::showToastMessage)
                },
                onAttachReceipt = viewModel::attachOrderReceipt,
                onCancelOrder = { code ->
                  viewModel.cancelOrder(code, ::showToastMessage)
                },
                onContinueOrder = { code ->
                  viewModel.continueOrderPreview(code, ::showToastMessage)
                },
                onShowMessage = ::showToastMessage,
              )
            }

            composable(PnpRoutes.STATISTICS) {
              StatisticsScreen(
                state = state,
                onNavigate = ::navigateTo,
              )
            }

            composable(PnpRoutes.ACCOUNT) {
              MyAccountScreen(
                state = state,
                onNavigate = ::navigateTo,
                onCurrencyPreferenceChange = viewModel::setPreferredCurrency,
                onResetPreviewData = {
                  viewModel.resetPreviewData()
                  showToastMessage("Preview data reset to ₹200.00 defaults")
                },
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

            composable(PnpRoutes.CASHBACK) {
              CashbackScreen(
                state = state,
                onUpdateQuantity = viewModel::updateCashbackQuantity,
                onReceiveOffer = { offerId ->
                  viewModel.receiveCashbackOffer(offerId) { msg ->
                    showToastMessage(msg)
                    navigateTopLevel(PnpRoutes.ORDER)
                  }
                },
                onCancelOffer = { offerId ->
                  viewModel.cancelCashbackClaim(offerId, ::showToastMessage)
                },
                onConfirmBatch = {
                  viewModel.confirmCashbackBatch { msg ->
                    showToastMessage(msg)
                    navigateTopLevel(PnpRoutes.ORDER)
                  }
                },
                onBack = { navController.popBackStack() },
              )
            }

            composable(PnpRoutes.SCORE) {
              ScoreScreen(
                state = state,
                onChangeScoreTier = { tier, rate ->
                  viewModel.changeScoreTier(tier, rate)
                  showToastMessage("Score tier saved: $tier")
                },
                onRollOutScore = { pts ->
                  viewModel.rollOutScorePreview(pts, ::showToastMessage)
                },
                onBack = { navController.popBackStack() },
              )
            }

            composable(PnpRoutes.MESSAGES) {
              MessageScreen(
                state = state,
                onMarkRead = viewModel::markMessageRead,
                onMarkAllRead = {
                  viewModel.markAllMessagesRead()
                  showToastMessage("All messages marked read")
                },
                onBack = { navController.popBackStack() },
              )
            }

            composable(PnpRoutes.TUTORIALS) {
              TutorialScreen(
                state = state,
                onBack = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }

    LoadingOverlay(isLoading = state.isLoading, message = state.loadingMessage)
  }
}
