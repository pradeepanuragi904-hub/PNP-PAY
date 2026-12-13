package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AuthCrypto
import com.example.firebase.GoogleSignInButton
import com.example.model.PnpUiState
import com.example.model.USDT_RATE_DISPLAY_LABEL
import com.example.ui.components.AnimatedGreenButton
import com.example.ui.components.CountryCodeMobileField
import com.example.ui.components.DemoBadge
import com.example.ui.components.FintechAuthBackground
import com.example.ui.components.FintechPasswordField
import com.example.ui.components.MathPuzzleCard
import com.example.ui.components.UsdtAbstractLogo
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizeRuntimeMessage
import com.example.ui.i18n.t
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import com.example.ui.theme.BlackCard
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
import com.example.ui.theme.RedBorder
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardShadow
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqHeaderEnd
import com.example.ui.theme.TurqHeaderStart
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqPending
import com.example.ui.theme.TurqPendingBg
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary
import com.example.ui.theme.WhiteText

@Composable
fun LoginScreen(
  state: PnpUiState,
  initialCountryCode: String = "+91",
  initialMobile: String = "",
  onLoginWithPassword: (fullMobile: String, password: String, puzzleAnswer: String, (Boolean, String) -> Unit) -> Unit,
  onLoginWithOtp: (fullMobile: String, otpCode: String, puzzleAnswer: String, (Boolean, String) -> Unit) -> Unit,
  onSendLoginOtp: (fullMobile: String, (Boolean, String) -> Unit) -> Unit,
  onRefreshLoginPuzzle: () -> Unit,
  onNavigateToForgotPassword: (countryCode: String, mobile: String) -> Unit,
  onNavigateToRegister: (countryCode: String, mobile: String) -> Unit,
  onShowMessage: (String) -> Unit,
  onGoogleSignInSuccess: (FirebaseUser?) -> Unit = {},
  signInScope: CoroutineScope? = null,
  onBeforeGoogleSignIn: () -> Unit = {},
  firebaseInitError: String? = null,
) {
  var countryCode by remember { mutableStateOf(initialCountryCode.ifBlank { "+91" }) }
  var mobileNumber by remember { mutableStateOf(initialMobile) }
  var password by remember { mutableStateOf("") }
  var otpCode by remember { mutableStateOf("") }
  var puzzleAnswer by remember { mutableStateOf("") }
  var useOtpLogin by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(initialCountryCode, initialMobile) {
    if (initialCountryCode.isNotBlank()) countryCode = initialCountryCode
    if (initialMobile.isNotBlank()) mobileNumber = initialMobile
  }

  val normalizedCurrentMobile = AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
  val isOtpCooldownActive =
    state.otpResendCooldownSeconds > 0L &&
      state.otpPurpose == "LOGIN" &&
      normalizedCurrentMobile != null &&
      state.otpTargetMobile == normalizedCurrentMobile

  LaunchedEffect(state.autoVerifiedOtpCode, state.otpPurpose) {
    val detected = state.autoVerifiedOtpCode?.filter { it.isDigit() }?.take(6).orEmpty()
    if (detected.length == 6 && state.otpPurpose == "LOGIN" && useOtpLogin) {
      otpCode = detected
      errorMessage = null
    }
  }

  FintechAuthBackground(useTurquoiseTheme = true) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Welcome Header with Abstract USDT Logo
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 0.dp,
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(
              elevation = 10.dp,
              shape = RoundedCornerShape(24.dp),
              ambientColor = TurqCardShadow.copy(alpha = 0.35f),
              spotColor = TurqCardShadow.copy(alpha = 0.35f),
            ),
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(Brush.linearGradient(listOf(TurqHeaderStart, TurqHeaderEnd)))
              .padding(horizontal = 20.dp, vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            DemoBadge(text = "PNP PAY", darkBackdrop = true)
          }

          UsdtAbstractLogo(
            size = 76.dp,
            modifier = Modifier.testTag("login_usdt_logo"),
            useTurquoiseTheme = true,
          )

          Text(
            text = t("Welcome Back", "वापसी पर स्वागत है"),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.testTag("login_heading"),
          )
          Text(
            text = t("Login to your account", "अपने खाते में लॉग इन करें"),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.testTag("login_subtitle"),
          )

          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
          ) {
            Text(
              text =
                t(
                  "Configured App Rate: $USDT_RATE_DISPLAY_LABEL",
                  "निर्धारित ऐप दर: $USDT_RATE_DISPLAY_LABEL",
                ),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = Color.White,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
          }
        }
      }

      // Rounded White Login Card
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = TurqCardWhite,
        border = BorderStroke(1.dp, TurqBorder),
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(
              elevation = 10.dp,
              shape = RoundedCornerShape(24.dp),
              ambientColor = TurqCardShadow.copy(alpha = 0.25f),
              spotColor = TurqCardShadow.copy(alpha = 0.25f),
            ),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (!firebaseInitError.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = PnpErrorBg,
              border = BorderStroke(1.dp, PnpError.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("login_firebase_init_error_banner"),
            ) {
              Text(
                text =
                  t(
                    "Firebase unavailable: $firebaseInitError",
                    "Firebase उपलब्ध नहीं है: $firebaseInitError",
                  ),
                style = MaterialTheme.typography.bodySmall,
                color = PnpError,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          // Login Mode Tabs: Password vs Login with OTP
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LoginModePill(
              label = t("Password Login", "पासवर्ड लॉग इन"),
              selected = !useOtpLogin,
              tag = "login_mode_password",
              modifier = Modifier.weight(1f),
              onClick = {
                useOtpLogin = false
                errorMessage = null
              },
            )
            LoginModePill(
              label = t("Login with OTP", "OTP से लॉग इन"),
              selected = useOtpLogin,
              tag = "login_mode_otp",
              modifier = Modifier.weight(1f),
              onClick = {
                useOtpLogin = true
                errorMessage = null
              },
            )
          }

          CountryCodeMobileField(
            selectedCountryCode = countryCode,
            onCountryCodeChange = {
              countryCode = it
              errorMessage = null
            },
            mobileNumber = mobileNumber,
            onMobileNumberChange = {
              mobileNumber = it
              errorMessage = null
            },
            testTag = "login_mobile_input",
            useTurquoiseTheme = true,
          )

          if (!useOtpLogin) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              FintechPasswordField(
                value = password,
                onValueChange = {
                  password = it
                  errorMessage = null
                },
                label = t("Password", "पासवर्ड"),
                placeholder = t("Enter your password", "अपना पासवर्ड दर्ज करें"),
                testTag = "login_password_input",
                useTurquoiseTheme = true,
              )

              // Clearly visible Forgot Password? link directly below the password field
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  onClick = {
                    useOtpLogin = true
                    errorMessage = null
                  },
                  modifier = Modifier.testTag("login_with_otp_link"),
                ) {
                  Text(
                    text = t("Login with OTP", "OTP से लॉग इन"),
                    color = TurqPrimary,
                    style = MaterialTheme.typography.labelLarge,
                  )
                }

                TextButton(
                  onClick = {
                    onNavigateToForgotPassword(countryCode, mobileNumber.trim())
                  },
                  modifier = Modifier.testTag("login_forgot_password_link"),
                ) {
                  Text(
                    text = t("Forgot Password?", "पासवर्ड भूल गए?"),
                    color = TurqIcon,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  )
                }
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = otpCode,
                onValueChange = { input ->
                  otpCode = input.filter { it.isDigit() }.take(6)
                  errorMessage = null
                },
                label = { Text(t("OTP Code", "OTP कोड")) },
                placeholder = { Text(t("6-digit OTP", "6-अंकीय OTP"), color = TurqTextSecondary) },
                leadingIcon = {
                  Icon(Icons.Default.Sms, contentDescription = null, tint = TurqIcon)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TurqPrimary,
                    unfocusedBorderColor = TurqBorder,
                    focusedContainerColor = TurqCardWhite,
                    unfocusedContainerColor = TurqCardWhite,
                    focusedLabelColor = TurqIcon,
                    unfocusedLabelColor = TurqTextSecondary,
                    focusedTextColor = TurqTextPrimary,
                    unfocusedTextColor = TurqTextPrimary,
                  ),
                modifier = Modifier.weight(1f).testTag("login_otp_input"),
              )

              OutlinedButton(
                onClick = {
                  val fullMobile =
                    AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
                      ?: "$countryCode${mobileNumber.trim()}"
                  onSendLoginOtp(fullMobile) { ok, msg ->
                    if (!ok) errorMessage = msg else errorMessage = null
                    onShowMessage(msg)
                  }
                },
                enabled = !state.otpSendingInProgress && !isOtpCooldownActive,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, RedBorder),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = BlackCard,
                    contentColor = WhiteText,
                  ),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.height(54.dp).testTag("login_send_otp_button"),
              ) {
                val otpButtonLabel =
                  when {
                    state.otpSendingInProgress -> t("Sending...", "भेजा जा रहा है...")
                    isOtpCooldownActive ->
                      t(
                        "Resend (${state.otpResendCooldownSeconds}s)",
                        "पुनः भेजें (${state.otpResendCooldownSeconds}s)",
                      )
                    else -> t("Send OTP", "OTP भेजें")
                  }
                Text(otpButtonLabel, style = MaterialTheme.typography.labelLarge)
              }
            }

            if (!state.isSmsOtpConfigured || !state.otpStatusMessage.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (state.isSmsOtpConfigured) TurqSoft else TurqPendingBg,
                border =
                  BorderStroke(
                    1.dp,
                    if (state.isSmsOtpConfigured) TurqBorder else TurqPending.copy(alpha = 0.45f),
                  ),
                modifier = Modifier.fillMaxWidth().testTag("login_otp_status_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = if (state.isSmsOtpConfigured) TurqIcon else TurqPending,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text =
                      state.otpStatusMessage?.let {
                        localizeRuntimeMessage(it, LocalAppLanguage.current)
                      }
                        ?: t(
                          "SMS OTP requires a configured server-side SMS provider.",
                          "SMS OTP के लिए कॉन्फ़िगर किया गया सर्वर-साइड SMS प्रदाता आवश्यक है।",
                        ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.isSmsOtpConfigured) TurqIcon else TurqTextPrimary,
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TextButton(
                onClick = {
                  useOtpLogin = false
                  errorMessage = null
                },
                modifier = Modifier.testTag("login_with_otp_link"),
              ) {
                Text(
                  text = t("Use Password Instead", "पासवर्ड का उपयोग करें"),
                  color = TurqPrimary,
                  style = MaterialTheme.typography.labelLarge,
                )
              }

              TextButton(
                onClick = {
                  onNavigateToForgotPassword(countryCode, mobileNumber.trim())
                },
                modifier = Modifier.testTag("login_forgot_password_link"),
              ) {
                Text(
                  text = t("Forgot Password?", "पासवर्ड भूल गए?"),
                  color = TurqIcon,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
              }
            }
          }

          MathPuzzleCard(
            puzzle = state.loginPuzzle,
            answerInput = puzzleAnswer,
            onAnswerChange = {
              puzzleAnswer = it
              errorMessage = null
            },
            onRefresh = {
              puzzleAnswer = ""
              onRefreshLoginPuzzle()
            },
            testTagPrefix = "login",
            useTurquoiseTheme = true,
          )

          val displayedError = errorMessage ?: state.authErrorMessage
          if (displayedError != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = PnpErrorBg,
              border = BorderStroke(1.dp, PnpError.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("login_error_banner"),
            ) {
              Text(
                text = localizeRuntimeMessage(displayedError, LocalAppLanguage.current),
                style = MaterialTheme.typography.bodySmall,
                color = PnpError,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          AnimatedGreenButton(
            text =
              when {
                state.authLoading -> t("Loading Account...", "खाता लोड हो रहा है...")
                useOtpLogin -> t("Verify OTP & Login", "OTP सत्यापित करें और लॉग इन करें")
                else -> t("Login", "लॉग इन")
              },
            testTag = "login_submit_button",
            useTurquoiseTheme = true,
            enabled = !state.authLoading,
            onClick = {
              val fullMobile =
                AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
                  ?: "$countryCode${mobileNumber.trim()}"
              if (useOtpLogin) {
                onLoginWithOtp(fullMobile, otpCode, puzzleAnswer) { ok, msg ->
                  if (!ok) {
                    errorMessage = msg
                    puzzleAnswer = ""
                  } else {
                    errorMessage = null
                  }
                  onShowMessage(msg)
                }
              } else {
                onLoginWithPassword(fullMobile, password, puzzleAnswer) { ok, msg ->
                  if (!ok) {
                    errorMessage = msg
                    puzzleAnswer = ""
                  } else {
                    errorMessage = null
                  }
                  onShowMessage(msg)
                }
              }
            },
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = TurqBorder)
            Text(
              text = t("OR", "या"),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = TurqTextSecondary,
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = TurqBorder)
          }

          GoogleSignInButton(
            onAuthSuccess = { user ->
              errorMessage = null
              onGoogleSignInSuccess(user)
            },
            onAuthError = { msg ->
              errorMessage = msg
              onShowMessage(msg)
            },
            scope = signInScope,
            onBeforeLaunch = onBeforeGoogleSignIn,
          )

          HorizontalDivider(color = TurqBorder)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = t("New to PNP Pay?", "PNP Pay पर नए हैं?"),
              style = MaterialTheme.typography.bodyMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.width(6.dp))
            TextButton(
              onClick = { onNavigateToRegister(countryCode, mobileNumber.trim()) },
              modifier = Modifier.testTag("login_create_account_link"),
            ) {
              Text(
                text = t("Create New Account", "नया खाता बनाएँ"),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TurqPrimary,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun LoginModePill(
  label: String,
  selected: Boolean,
  tag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (selected) TurqPrimary else TurqSoft,
    border = BorderStroke(1.dp, if (selected) TurqPrimary else TurqBorder),
    modifier =
      modifier
        .height(44.dp)
        .clickable(onClick = onClick)
        .testTag(tag),
  ) {
    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = if (selected) Color.White else TurqIcon,
      )
    }
  }
}
