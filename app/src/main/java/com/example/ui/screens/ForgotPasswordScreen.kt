package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.PnpUiState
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
import com.example.ui.theme.BlackCard
import com.example.ui.theme.BlackPremium
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpPending
import com.example.ui.theme.PnpPendingBg
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary
import com.example.ui.theme.RedBorder
import com.example.ui.theme.RedDark
import com.example.ui.theme.WhiteText

@Composable
fun ForgotPasswordScreen(
  state: PnpUiState,
  initialCountryCode: String = "+91",
  initialMobile: String = "",
  onRequestForgotOtp: (fullMobile: String, puzzleAnswer: String, (Boolean, String) -> Unit) -> Unit,
  onResendForgotOtp: (fullMobile: String, (Boolean, String) -> Unit) -> Unit,
  onVerifyForgotOtp: (fullMobile: String, otpCode: String, (Boolean, String) -> Unit) -> Unit,
  onCompletePasswordReset: (
    fullMobile: String,
    newPassword: String,
    confirmPassword: String,
    (Boolean, String) -> Unit,
  ) -> Unit,
  onRefreshForgotPuzzle: () -> Unit,
  onResetCompleteToLogin: (countryCode: String, mobile: String, message: String) -> Unit,
  onBackToLogin: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  var countryCode by remember { mutableStateOf(initialCountryCode.ifBlank { "+91" }) }
  var mobileNumber by remember { mutableStateOf(initialMobile) }
  var puzzleAnswer by remember { mutableStateOf("") }
  var otpCode by remember { mutableStateOf("") }
  var newPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var step by remember { mutableIntStateOf(1) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var infoMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(initialCountryCode, initialMobile) {
    if (initialCountryCode.isNotBlank()) countryCode = initialCountryCode
    if (initialMobile.isNotBlank() && mobileNumber.isBlank()) mobileNumber = initialMobile
  }

  LaunchedEffect(state.autoVerifiedOtpCode, state.otpPurpose) {
    val detected = state.autoVerifiedOtpCode?.filter { it.isDigit() }?.take(6).orEmpty()
    if (detected.length == 6 && state.otpPurpose == "PASSWORD_RESET") {
      otpCode = detected
      errorMessage = null
    }
  }

  val normalizedMobile = AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
  val isRecoveryOtpCooldownActive =
    state.otpResendCooldownSeconds > 0L &&
      state.otpPurpose == "PASSWORD_RESET" &&
      normalizedMobile != null &&
      state.otpTargetMobile == normalizedMobile
  val isOtpVerifiedForCurrentMobile =
    !state.forgotPasswordResetToken.isNullOrBlank() &&
      normalizedMobile != null &&
      state.forgotPasswordVerifiedMobile == normalizedMobile

  LaunchedEffect(isOtpVerifiedForCurrentMobile) {
    if (isOtpVerifiedForCurrentMobile) {
      step = 3
    }
  }

  BackHandler {
    if (step > 1 && !isOtpVerifiedForCurrentMobile) {
      step -= 1
      errorMessage = null
    } else {
      onBackToLogin()
    }
  }

  FintechAuthBackground {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(Brush.linearGradient(listOf(BlackPremium, RedDark)))
              .padding(horizontal = 16.dp, vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = CircleShape,
              color = Color.White.copy(alpha = 0.2f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
            ) {
              IconButton(
                onClick = onBackToLogin,
                modifier = Modifier.size(48.dp).testTag("forgot_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = t("Back to Login", "लॉग इन पर वापस जाएँ"),
                  tint = Color.White,
                )
              }
            }
            DemoBadge(text = t("ACCOUNT RECOVERY", "खाता पुनर्प्राप्ति"), darkBackdrop = true)
          }

          UsdtAbstractLogo(size = 64.dp, modifier = Modifier.testTag("forgot_usdt_logo"))

          Text(
            text = t("Forgot Password", "पासवर्ड भूल गए"),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.testTag("forgot_heading"),
          )
          Text(
            text = t(
              "Recover your existing PNP Pay account securely via OTP",
              "OTP के माध्यम से अपना मौजूदा PNP Pay खाता सुरक्षित रूप से पुनर्प्राप्त करें",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f),
          )
        }
      }

      // Step Progress Card
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        RecoveryStepPill(t("1. Mobile", "1. मोबाइल"), active = step == 1, done = step > 1, Modifier.weight(1f))
        RecoveryStepPill(t("2. Verify OTP", "2. OTP सत्यापन"), active = step == 2, done = step > 2, Modifier.weight(1f))
        RecoveryStepPill(t("3. New Password", "3. नया पासवर्ड"), active = step == 3, done = false, Modifier.weight(1f))
      }

      Surface(
        shape = RoundedCornerShape(24.dp),
        color = PnpCardWhite,
        border = BorderStroke(1.dp, PnpGreenBorder),
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(
              elevation = 10.dp,
              shape = RoundedCornerShape(24.dp),
              ambientColor = PnpGreen.copy(alpha = 0.14f),
              spotColor = PnpGreen.copy(alpha = 0.14f),
            ),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (!state.isSmsOtpConfigured) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = PnpPendingBg,
              border = BorderStroke(1.dp, PnpPending.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("forgot_sms_config_notice"),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Icon(
                  imageVector = Icons.Default.Info,
                  contentDescription = null,
                  tint = PnpPending,
                  modifier = Modifier.size(18.dp),
                )
                  Text(
                    text =
                      state.otpStatusMessage?.let {
                        localizeRuntimeMessage(it, LocalAppLanguage.current)
                      }
                        ?: t(
                          "SMS OTP provider is not configured. Configure a server-side SMS provider (Twilio Verify, MSG91, or Firebase Phone Auth) behind AUTH_API_BASE_URL.",
                          "SMS OTP प्रदाता कॉन्फ़िगर नहीं है। AUTH_API_BASE_URL के पीछे एक सर्वर-साइड SMS प्रदाता कॉन्फ़िगर करें।",
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = PnpTextPrimary,
                  )
                }
              }
            }

          when (step) {
            1 -> {
              Text(
                text = t("Enter your registered mobile number", "अपना पंजीकृत मोबाइल नंबर दर्ज करें"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = PnpTextPrimary,
              )
              Text(
                text = t(
                  "We will send a 6-digit verification code to reset your password without changing your account ID or saved data.",
                  "हम आपकी खाता आईडी या सहेजे गए डेटा को बदले बिना पासवर्ड रीसेट करने के लिए 6-अंकीय सत्यापन कोड भेजेंगे।",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )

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
                testTag = "forgot_mobile_input",
              )

              MathPuzzleCard(
                puzzle = state.forgotPasswordPuzzle,
                answerInput = puzzleAnswer,
                onAnswerChange = {
                  puzzleAnswer = it
                  errorMessage = null
                },
                onRefresh = {
                  puzzleAnswer = ""
                  onRefreshForgotPuzzle()
                },
                testTagPrefix = "forgot",
              )

              if (errorMessage != null) {
                RecoveryErrorBanner(
                  localizeRuntimeMessage(errorMessage!!, LocalAppLanguage.current),
                  "forgot_error_banner",
                )
              }

              AnimatedGreenButton(
                text =
                  if (state.otpSendingInProgress) t("Sending OTP...", "OTP भेजा जा रहा है...")
                  else t("Send Recovery OTP", "रिकवरी OTP भेजें"),
                testTag = "forgot_send_otp_button",
                enabled = !state.otpSendingInProgress,
                onClick = {
                  val fullMobile =
                    AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
                      ?: "$countryCode${mobileNumber.trim()}"
                  onRequestForgotOtp(fullMobile, puzzleAnswer) { ok, msg ->
                    if (ok) {
                      errorMessage = null
                      infoMessage = msg
                      puzzleAnswer = ""
                      step = 2
                    } else {
                      errorMessage = msg
                      puzzleAnswer = ""
                    }
                    onShowMessage(msg)
                  }
                },
              )
            }

            2 -> {
              Text(
                text = t("Verify SMS OTP", "SMS OTP सत्यापित करें"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = PnpTextPrimary,
              )
              Text(
                text = t(
                  "Enter the 6-digit code sent to ${normalizedMobile ?: "$countryCode${mobileNumber.trim()}"}.",
                  "${normalizedMobile ?: "$countryCode${mobileNumber.trim()}"} पर भेजा गया 6-अंकीय कोड दर्ज करें।",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )

              if (!infoMessage.isNullOrBlank()) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = PnpGreenSoft,
                  border = BorderStroke(1.dp, PnpGreenBorder),
                  modifier = Modifier.fillMaxWidth().testTag("forgot_otp_status_banner"),
                ) {
                  Text(
                    text = localizeRuntimeMessage(infoMessage!!, LocalAppLanguage.current),
                    style = MaterialTheme.typography.bodySmall,
                    color = PnpGreenDark,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }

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
                  label = { Text(t("6-Digit OTP", "6-अंकीय OTP")) },
                  placeholder = { Text(t("Enter OTP", "OTP दर्ज करें"), color = PnpTextSecondary) },
                  leadingIcon = {
                    Icon(Icons.Default.Sms, contentDescription = null, tint = PnpGreen)
                  },
                  singleLine = true,
                  shape = RoundedCornerShape(14.dp),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = PnpGreen,
                      unfocusedBorderColor = PnpGreenBorder,
                      focusedContainerColor = PnpCardWhite,
                      unfocusedContainerColor = PnpCardWhite,
                    ),
                  modifier = Modifier.weight(1f).testTag("forgot_otp_input"),
                )

                OutlinedButton(
                  onClick = {
                    val fullMobile =
                      AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
                        ?: "$countryCode${mobileNumber.trim()}"
                    onResendForgotOtp(fullMobile) { ok, msg ->
                      if (ok) {
                        errorMessage = null
                        infoMessage = msg
                      } else {
                        errorMessage = msg
                      }
                      onShowMessage(msg)
                    }
                  },
                  enabled = !state.otpSendingInProgress && !isRecoveryOtpCooldownActive,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.2.dp, RedBorder),
                  colors =
                    ButtonDefaults.outlinedButtonColors(
                      containerColor = BlackCard,
                      contentColor = WhiteText,
                    ),
                  contentPadding = PaddingValues(horizontal = 14.dp),
                  modifier = Modifier.height(54.dp).testTag("forgot_resend_otp_button"),
                ) {
                  val resendLabel =
                    when {
                      state.otpSendingInProgress -> t("Sending...", "भेजा जा रहा है...")
                      isRecoveryOtpCooldownActive ->
                        t(
                          "Resend (${state.otpResendCooldownSeconds}s)",
                          "पुनः भेजें (${state.otpResendCooldownSeconds}s)",
                        )
                      else -> t("Resend OTP", "OTP पुनः भेजें")
                    }
                  Text(resendLabel, style = MaterialTheme.typography.labelLarge)
                }
              }

              if (errorMessage != null) {
                RecoveryErrorBanner(
                  localizeRuntimeMessage(errorMessage!!, LocalAppLanguage.current),
                  "forgot_error_banner",
                )
              }

              AnimatedGreenButton(
                text = t("Verify OTP", "OTP सत्यापित करें"),
                testTag = "forgot_verify_otp_button",
                onClick = {
                  val fullMobile =
                    AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
                      ?: "$countryCode${mobileNumber.trim()}"
                  onVerifyForgotOtp(fullMobile, otpCode) { ok, msg ->
                    if (ok) {
                      errorMessage = null
                      infoMessage = msg
                      step = 3
                    } else {
                      errorMessage = msg
                    }
                    onShowMessage(msg)
                  }
                },
              )

              TextButton(
                onClick = {
                  step = 1
                  errorMessage = null
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
              ) {
                Text(t("Change Mobile Number", "मोबाइल नंबर बदलें"), color = PnpGreenDark)
              }
            }

            else -> {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.LockReset,
                  contentDescription = null,
                  tint = PnpGreen,
                  modifier = Modifier.size(22.dp),
                )
                Text(
                  text = t("Create New Password", "नया पासवर्ड बनाएँ"),
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = PnpTextPrimary,
                )
              }

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = PnpGreenSoft,
                border = BorderStroke(1.dp, PnpGreenBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = PnpGreen,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = t(
                      "OTP verified for ${normalizedMobile ?: "$countryCode${mobileNumber.trim()}"}",
                      "${normalizedMobile ?: "$countryCode${mobileNumber.trim()}"} के लिए OTP सत्यापित",
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                    color = PnpGreenDark,
                  )
                }
              }

              FintechPasswordField(
                value = newPassword,
                onValueChange = {
                  newPassword = it
                  errorMessage = null
                },
                label = t("New Password", "नया पासवर्ड"),
                placeholder = t("Min 8 chars (letter + number)", "न्यूनतम 8 अक्षर (अक्षर + अंक)"),
                testTag = "forgot_new_password_input",
              )

              FintechPasswordField(
                value = confirmPassword,
                onValueChange = {
                  confirmPassword = it
                  errorMessage = null
                },
                label = t("Confirm New Password", "नए पासवर्ड की पुष्टि करें"),
                placeholder = t("Re-enter new password", "नया पासवर्ड फिर से दर्ज करें"),
                testTag = "forgot_confirm_password_input",
              )

              Text(
                text = t(
                  "Password must be at least 8 characters with both letters and numbers.",
                  "पासवर्ड कम से कम 8 अक्षरों का होना चाहिए जिसमें अक्षर और अंक दोनों हों।",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = PnpTextSecondary,
              )

              if (errorMessage != null) {
                RecoveryErrorBanner(
                  localizeRuntimeMessage(errorMessage!!, LocalAppLanguage.current),
                  "forgot_error_banner",
                )
              }

              AnimatedGreenButton(
                text = t("Reset Password", "पासवर्ड रीसेट करें"),
                testTag = "forgot_submit_button",
                onClick = {
                  val fullMobile =
                    AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
                      ?: "$countryCode${mobileNumber.trim()}"
                  onCompletePasswordReset(fullMobile, newPassword, confirmPassword) { ok, msg ->
                    if (ok) {
                      errorMessage = null
                      onResetCompleteToLogin(countryCode, mobileNumber.trim(), msg)
                    } else {
                      errorMessage = msg
                      onShowMessage(msg)
                    }
                  }
                },
              )
            }
          }

          HorizontalDivider(color = PnpGreenBorder)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = t("Remembered your password?", "क्या आपको पासवर्ड याद आ गया?"),
              style = MaterialTheme.typography.bodyMedium,
              color = PnpTextSecondary,
            )
            Spacer(modifier = Modifier.width(6.dp))
            TextButton(
              onClick = onBackToLogin,
              modifier = Modifier.testTag("forgot_back_to_login_link"),
            ) {
              Text(
                text = t("Back to Login", "लॉग इन पर वापस जाएँ"),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = PnpGreen,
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
private fun RecoveryStepPill(
  label: String,
  active: Boolean,
  done: Boolean,
  modifier: Modifier = Modifier,
) {
  val bg =
    when {
      active -> PnpGreen
      done -> PnpGreenSoft
      else -> PnpCardWhite
    }
  val border = if (active || done) PnpGreen else PnpGreenBorder
  val fg =
    when {
      active -> Color.White
      done -> PnpGreenDark
      else -> PnpTextSecondary
    }
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bg,
    border = BorderStroke(1.dp, border),
    modifier = modifier.height(38.dp),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = fg,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun RecoveryErrorBanner(message: String, testTag: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = PnpErrorBg,
    border = BorderStroke(1.dp, PnpError.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall,
      color = PnpError,
      modifier = Modifier.padding(12.dp),
    )
  }
}
