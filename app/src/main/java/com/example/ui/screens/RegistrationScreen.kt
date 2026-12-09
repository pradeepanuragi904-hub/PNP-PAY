package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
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
import com.example.model.REGISTRATION_OTP_REQUIRED
import com.example.ui.components.AnimatedGreenButton
import com.example.ui.components.CountryCodeMobileField
import com.example.ui.components.DemoBadge
import com.example.ui.components.FintechAuthBackground
import com.example.ui.components.FintechPasswordField
import com.example.ui.components.MathPuzzleCard
import com.example.ui.components.UsdtAbstractLogo
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpErrorBg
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

@Composable
fun RegistrationScreen(
  state: PnpUiState,
  initialCountryCode: String = "+91",
  initialMobile: String = "",
  onCheckMobileExists: (fullMobile: String, (Boolean, String?) -> Unit) -> Unit,
  onSendRegisterOtp: (fullMobile: String, (Boolean, String) -> Unit) -> Unit,
  onRefreshRegisterPuzzle: () -> Unit,
  onRegisterAccount: (
    fullName: String,
    fullMobile: String,
    password: String,
    confirmPassword: String,
    otpCode: String,
    referralCode: String,
    puzzleAnswer: String,
    onAlreadyExists: (String) -> Unit,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit,
  onAlreadyRegisteredNavigateToLogin: (countryCode: String, mobile: String) -> Unit,
  onBackToLogin: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  var fullName by remember { mutableStateOf("") }
  var countryCode by remember { mutableStateOf(initialCountryCode.ifBlank { "+91" }) }
  var mobileNumber by remember { mutableStateOf(initialMobile) }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var otpCode by remember { mutableStateOf("") }
  var referralCode by remember {
    mutableStateOf(state.pendingReferralAttribution?.referralCode.orEmpty())
  }
  var puzzleAnswer by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var existingRegisteredMobile by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(state.pendingReferralAttribution?.referralCode) {
    val pendingRef = state.pendingReferralAttribution?.referralCode.orEmpty()
    if (pendingRef.isNotBlank() && referralCode.isBlank()) {
      referralCode = pendingRef
    }
  }

  LaunchedEffect(initialCountryCode, initialMobile) {
    if (initialCountryCode.isNotBlank()) countryCode = initialCountryCode
    if (initialMobile.isNotBlank() && mobileNumber.isBlank()) mobileNumber = initialMobile
  }

  LaunchedEffect(state.autoVerifiedOtpCode, state.otpPurpose) {
    val detected = state.autoVerifiedOtpCode?.filter { it.isDigit() }?.take(6).orEmpty()
    if (detected.length == 6 && state.otpPurpose == "REGISTRATION") {
      otpCode = detected
      errorMessage = null
    }
  }

  LaunchedEffect(countryCode, mobileNumber) {
    val cleanDigits = mobileNumber.filter { it.isDigit() }
    val formatted = AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
    if (cleanDigits.length >= 7 && formatted != null) {
      onCheckMobileExists(formatted) { exists, normalized ->
        existingRegisteredMobile = if (exists) normalized else null
      }
    } else {
      existingRegisteredMobile = null
    }
  }

  FintechAuthBackground(useTurquoiseTheme = true) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Turquoise Header Card with Back Navigation & Logo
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
                modifier = Modifier.size(48.dp).testTag("register_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back to Login",
                  tint = Color.White,
                )
              }
            }
            DemoBadge(text = "CREATE ACCOUNT", darkBackdrop = true)
          }

          UsdtAbstractLogo(
            size = 64.dp,
            modifier = Modifier.testTag("register_usdt_logo"),
            useTurquoiseTheme = true,
          )

          Text(
            text = "Create New Account",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.testTag("register_heading"),
          )
          Text(
            text = "Register your PNP Pay account",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f),
          )
        }
      }

      // White Rounded Registration Card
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
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // 1. Full Name
          OutlinedTextField(
            value = fullName,
            onValueChange = {
              fullName = it
              errorMessage = null
            },
            label = { Text("Full Name") },
            placeholder = { Text("Enter your full name", color = TurqTextSecondary) },
            leadingIcon = {
              Icon(Icons.Default.Person, contentDescription = null, tint = TurqIcon)
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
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
            modifier = Modifier.fillMaxWidth().testTag("register_name_input"),
          )

          // 2. Mobile Number with Country Code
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
            testTag = "register_mobile_input",
            useTurquoiseTheme = true,
          )

          if (existingRegisteredMobile != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = TurqSoft,
              border = BorderStroke(1.dp, TurqPrimary),
              modifier = Modifier.fillMaxWidth().testTag("register_existing_account_banner"),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = TurqIcon,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = "An account already exists for $existingRegisteredMobile. Log in to restore your account ID and saved data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TurqTextPrimary,
                  )
                }
                Button(
                  onClick = {
                    onAlreadyRegisteredNavigateToLogin(countryCode, mobileNumber.trim())
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = Color.White),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth().testTag("register_switch_to_login_button"),
                ) {
                  Text("Login to Existing Account")
                }
              }
            }
          }

          // 3. Password
          FintechPasswordField(
            value = password,
            onValueChange = {
              password = it
              errorMessage = null
            },
            label = "Password",
            placeholder = "Min 8 chars (letter + number)",
            testTag = "register_password_input",
            useTurquoiseTheme = true,
          )

          // 4. Confirm Password
          FintechPasswordField(
            value = confirmPassword,
            onValueChange = {
              confirmPassword = it
              errorMessage = null
            },
            label = "Confirm Password",
            placeholder = "Re-enter password",
            testTag = "register_confirm_password_input",
            useTurquoiseTheme = true,
          )

          // 5. OTP Verification (controlled by temporary REGISTRATION_OTP_REQUIRED switch)
          if (REGISTRATION_OTP_REQUIRED) {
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
                label = {
                  Text(
                    if (state.isSmsOtpConfigured) "OTP Verification"
                    else "OTP (Optional until SMS set)"
                  )
                },
                placeholder = { Text("6-digit OTP", color = TurqTextSecondary) },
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
                modifier = Modifier.weight(1f).testTag("register_otp_input"),
              )

              OutlinedButton(
                onClick = {
                  val fullMobile =
                    AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
                      ?: "$countryCode${mobileNumber.trim()}"
                  onSendRegisterOtp(fullMobile) { ok, msg ->
                    if (!ok) errorMessage = msg else errorMessage = null
                    onShowMessage(msg)
                  }
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, TurqPrimary),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = TurqSoft,
                    contentColor = TurqIcon,
                  ),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.height(54.dp).testTag("register_send_otp_button"),
              ) {
                Text("Send OTP", style = MaterialTheme.typography.labelLarge)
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
                modifier = Modifier.fillMaxWidth().testTag("register_otp_status_banner"),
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
                      state.otpStatusMessage
                        ?: "SMS OTP provider is not configured. Configure server-side SMS delivery before requiring SMS OTP.",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.isSmsOtpConfigured) TurqIcon else TurqTextPrimary,
                  )
                }
              }
            }
          }

          // 6. Optional Referral Code
          OutlinedTextField(
            value = referralCode,
            onValueChange = { referralCode = it },
            label = { Text("Referral Code (Optional)") },
            placeholder = { Text("e.g. PNP-8492-INV", color = TurqTextSecondary) },
            leadingIcon = {
              Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = TurqIcon)
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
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
            modifier = Modifier.fillMaxWidth().testTag("register_referral_input"),
          )

          // 7. Math Puzzle Verification
          MathPuzzleCard(
            puzzle = state.registerPuzzle,
            answerInput = puzzleAnswer,
            onAnswerChange = {
              puzzleAnswer = it
              errorMessage = null
            },
            onRefresh = {
              puzzleAnswer = ""
              onRefreshRegisterPuzzle()
            },
            testTagPrefix = "register",
            useTurquoiseTheme = true,
          )

          if (errorMessage != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = PnpErrorBg,
              border = BorderStroke(1.dp, PnpError.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("register_error_banner"),
            ) {
              Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = PnpError,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          // 8. Turquoise Register Button
          AnimatedGreenButton(
            text = "Register",
            testTag = "register_submit_button",
            useTurquoiseTheme = true,
            onClick = {
              val fullMobile =
                AuthCrypto.combineCountryCodeAndMobile(countryCode, mobileNumber)
                  ?: "$countryCode${mobileNumber.trim()}"
              onRegisterAccount(
                fullName,
                fullMobile,
                password,
                confirmPassword,
                otpCode,
                referralCode,
                puzzleAnswer,
                { _ ->
                  onAlreadyRegisteredNavigateToLogin(countryCode, mobileNumber.trim())
                },
              ) { ok, msg ->
                if (!ok) {
                  errorMessage = msg
                  puzzleAnswer = ""
                } else {
                  errorMessage = null
                }
                onShowMessage(msg)
              }
            },
          )

          HorizontalDivider(color = TurqBorder)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Already have an account?",
              style = MaterialTheme.typography.bodyMedium,
              color = TurqTextSecondary,
            )
            Spacer(modifier = Modifier.width(6.dp))
            TextButton(
              onClick = onBackToLogin,
              modifier = Modifier.testTag("register_login_link"),
            ) {
              Text(
                text = "Login",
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
