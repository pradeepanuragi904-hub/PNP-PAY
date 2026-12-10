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
              .background(Brush.linearGradient(listOf(PnpGreen, PnpGreenDark)))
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
                  contentDescription = "Back to Login",
                  tint = Color.White,
                )
              }
            }
            DemoBadge(text = "ACCOUNT RECOVERY", darkBackdrop = true)
          }

          UsdtAbstractLogo(size = 64.dp, modifier = Modifier.testTag("forgot_usdt_logo"))

          Text(
            text = "Forgot Password",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.testTag("forgot_heading"),
          )
          Text(
            text = "Recover your existing PNP Pay account securely via OTP",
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
        RecoveryStepPill("1. Mobile", active = step == 1, done = step > 1, Modifier.weight(1f))
        RecoveryStepPill("2. Verify OTP", active = step == 2, done = step > 2, Modifier.weight(1f))
        RecoveryStepPill("3. New Password", active = step == 3, done = false, Modifier.weight(1f))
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
                    state.otpStatusMessage
                      ?: "SMS OTP provider is not configured. Configure a server-side SMS provider (Twilio Verify, MSG91, or Firebase Phone Auth) behind AUTH_API_BASE_URL.",
                  style = MaterialTheme.typography.bodySmall,
                  color = PnpTextPrimary,
                )
              }
            }
          }

          when (step) {
            1 -> {
              Text(
                text = "Enter your registered mobile number",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = PnpTextPrimary,
              )
              Text(
                text = "We will send a 6-digit verification code to reset your password without changing your account ID or saved data.",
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
                RecoveryErrorBanner(errorMessage!!, "forgot_error_banner")
              }

              AnimatedGreenButton(
                text = if (state.otpSendingInProgress) "Sending OTP..." else "Send Recovery OTP",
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
                text = "Verify SMS OTP",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = PnpTextPrimary,
              )
              Text(
                text = "Enter the 6-digit code sent to ${normalizedMobile ?: "$countryCode${mobileNumber.trim()}"}.",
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
                    text = infoMessage!!,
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
                  label = { Text("6-Digit OTP") },
                  placeholder = { Text("Enter OTP", color = PnpTextSecondary) },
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
                  border = BorderStroke(1.2.dp, PnpGreen),
                  colors =
                    ButtonDefaults.outlinedButtonColors(
                      containerColor = PnpGreenSoft,
                      contentColor = PnpGreenDark,
                    ),
                  contentPadding = PaddingValues(horizontal = 14.dp),
                  modifier = Modifier.height(54.dp).testTag("forgot_resend_otp_button"),
                ) {
                  val resendLabel =
                    when {
                      state.otpSendingInProgress -> "Sending..."
                      isRecoveryOtpCooldownActive -> "Resend (${state.otpResendCooldownSeconds}s)"
                      else -> "Resend OTP"
                    }
                  Text(resendLabel, style = MaterialTheme.typography.labelLarge)
                }
              }

              if (errorMessage != null) {
                RecoveryErrorBanner(errorMessage!!, "forgot_error_banner")
              }

              AnimatedGreenButton(
                text = "Verify OTP",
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
                Text("Change Mobile Number", color = PnpGreenDark)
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
                  text = "Create New Password",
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
                    text = "OTP verified for ${normalizedMobile ?: "$countryCode${mobileNumber.trim()}"}",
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
                label = "New Password",
                placeholder = "Min 8 chars (letter + number)",
                testTag = "forgot_new_password_input",
              )

              FintechPasswordField(
                value = confirmPassword,
                onValueChange = {
                  confirmPassword = it
                  errorMessage = null
                },
                label = "Confirm New Password",
                placeholder = "Re-enter new password",
                testTag = "forgot_confirm_password_input",
              )

              Text(
                text = "Password must be at least 8 characters with both letters and numbers.",
                style = MaterialTheme.typography.labelSmall,
                color = PnpTextSecondary,
              )

              if (errorMessage != null) {
                RecoveryErrorBanner(errorMessage!!, "forgot_error_banner")
              }

              AnimatedGreenButton(
                text = "Reset Password",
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
              text = "Remembered your password?",
              style = MaterialTheme.typography.bodyMedium,
              color = PnpTextSecondary,
            )
            Spacer(modifier = Modifier.width(6.dp))
            TextButton(
              onClick = onBackToLogin,
              modifier = Modifier.testTag("forgot_back_to_login_link"),
            ) {
              Text(
                text = "Back to Login",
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
