package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.MathPuzzle
import com.example.ui.i18n.t
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpBackgroundSecondary
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenDeep
import com.example.ui.theme.PnpGreenLight
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary
import com.example.ui.theme.TurqBackground
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardShadow
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqHeaderEnd
import com.example.ui.theme.TurqHeaderStart
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqLight
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary
import com.example.ui.theme.TurqWalletStart
import kotlin.math.cos
import kotlin.math.sin

val AuthCountryCodes =
  listOf(
    "+91" to "IN",
    "+1" to "US",
    "+44" to "UK",
    "+971" to "AE",
    "+65" to "SG",
  )

@Composable
fun FintechAuthBackground(
  modifier: Modifier = Modifier,
  useTurquoiseTheme: Boolean = false,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(if (useTurquoiseTheme) TurqBackground else PnpBackground)
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Top soft gradient wash
      drawRect(
        brush =
          Brush.verticalGradient(
            colors = listOf(Color(0xFFEBF3FF), Color(0xFFF5F9FF), Color(0xFFFFFFFF)),
            startY = 0f,
            endY = size.height * 0.45f,
          ),
        size = Size(size.width, size.height * 0.45f),
      )

      // Top-right soft decorative circle
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0x281D6CF6), Color(0x001D6CF6)),
            center = Offset(size.width * 0.92f, size.height * 0.08f),
            radius = size.width * 0.48f,
          ),
        radius = size.width * 0.48f,
        center = Offset(size.width * 0.92f, size.height * 0.08f),
      )

      // Top-left geometric pill & accent ring
      drawCircle(
        color = Color(0x1E1565D8),
        radius = size.width * 0.22f,
        center = Offset(size.width * 0.08f, size.height * 0.14f),
      )
      drawCircle(
        color = Color(0x300D47A1),
        radius = size.width * 0.09f,
        center = Offset(size.width * 0.16f, size.height * 0.06f),
        style = Stroke(width = 3.dp.toPx()),
      )

      // Small floating rounded squares on lower corners
      drawRoundRect(
        color = Color(0x171D6CF6),
        topLeft = Offset(size.width * 0.80f, size.height * 0.86f),
        size = Size(72.dp.toPx(), 72.dp.toPx()),
        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
      )
      drawCircle(
        color = Color(0x140D47A1),
        radius = size.width * 0.28f,
        center = Offset(size.width * 0.06f, size.height * 0.94f),
      )
    }
    content()
  }
}

@Composable
fun UsdtAbstractLogo(
  size: Dp = 76.dp,
  modifier: Modifier = Modifier,
  useTurquoiseTheme: Boolean = false,
) {
  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = this.size.width / 2f
      val cy = this.size.height / 2f
      val outerR = this.size.minDimension * 0.47f

      // Subtle halo ring
      drawCircle(
        color = Color(0x281D6CF6),
        radius = this.size.minDimension * 0.49f,
        center = Offset(cx, cy),
      )

      // Hexagonal fintech badge
      val hexPath = Path()
      for (i in 0 until 6) {
        val angleRad = Math.toRadians((60.0 * i) - 90.0)
        val px = cx + (outerR * cos(angleRad)).toFloat()
        val py = cy + (outerR * sin(angleRad)).toFloat()
        if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
      }
      hexPath.close()

      drawPath(
        path = hexPath,
        brush =
          Brush.linearGradient(
            if (useTurquoiseTheme) listOf(TurqHeaderEnd, TurqWalletStart, TurqHeaderStart)
            else listOf(PnpGreen, PnpGreenDark, PnpGreenDeep)
          ),
      )
      drawPath(
        path = hexPath,
        color = Color.White.copy(alpha = 0.35f),
        style = Stroke(width = 2.dp.toPx()),
      )

      // Stylized USDT '₮' bar & stem + orbital arc
      val topBarY = cy - outerR * 0.32f
      val barHalfW = outerR * 0.40f
      drawLine(
        color = Color.White,
        start = Offset(cx - barHalfW, topBarY),
        end = Offset(cx + barHalfW, topBarY),
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color.White,
        start = Offset(cx, topBarY),
        end = Offset(cx, cy + outerR * 0.44f),
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawArc(
        color = TurqLight,
        startAngle = 165f,
        sweepAngle = 210f,
        useCenter = false,
        topLeft = Offset(cx - outerR * 0.46f, cy - outerR * 0.14f),
        size = Size(outerR * 0.92f, outerR * 0.36f),
        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
      )
    }
  }
}

@Composable
fun AnimatedGreenButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  testTag: String? = null,
  useTurquoiseTheme: Boolean = false,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.96f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "green_button_scale",
    )

  val shadowColor = if (useTurquoiseTheme) TurqCardShadow.copy(alpha = 0.40f) else PnpGreen.copy(alpha = 0.35f)
  val enabledColors =
    if (useTurquoiseTheme) listOf(TurqPrimary, TurqPrimary)
    else listOf(PnpGreen, PnpGreenDark)
  val disabledColors =
    if (useTurquoiseTheme) listOf(TurqBorder, TurqBorder)
    else listOf(PnpGreenBorder, PnpGreenBorder)

  Surface(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interactionSource,
    shape = RoundedCornerShape(15.dp),
    color = Color.Transparent,
    modifier =
      modifier
        .fillMaxWidth()
        .height(52.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .shadow(
          elevation = if (isPressed) 2.dp else 8.dp,
          shape = RoundedCornerShape(15.dp),
          ambientColor = shadowColor,
          spotColor = shadowColor,
        )
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Brush.linearGradient(if (enabled) enabledColors else disabledColors)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
      )
    }
  }
}

@Composable
fun CountryCodeMobileField(
  selectedCountryCode: String,
  onCountryCodeChange: (String) -> Unit,
  mobileNumber: String,
  onMobileNumberChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  isError: Boolean = false,
  testTag: String = "auth_mobile_input",
  useTurquoiseTheme: Boolean = false,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  val cardBg = if (useTurquoiseTheme) TurqCardWhite else PnpCardWhite
  val border = if (useTurquoiseTheme) TurqBorder else PnpGreenBorder
  val focusColor = if (useTurquoiseTheme) TurqPrimary else PnpGreen
  val iconTint = if (useTurquoiseTheme) TurqIcon else PnpGreen
  val codeTint = if (useTurquoiseTheme) TurqIcon else PnpGreenDark
  val textPrimary = if (useTurquoiseTheme) TurqTextPrimary else PnpTextPrimary
  val textSecondary = if (useTurquoiseTheme) TurqTextSecondary else PnpTextSecondary

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box {
      Surface(
        onClick = { menuExpanded = true },
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.2.dp, border),
        shadowElevation = 1.dp,
        modifier = Modifier.height(56.dp).testTag("${testTag}_country_code"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = selectedCountryCode,
            style =
              MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
              ),
            color = codeTint,
          )
          Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = t("Select country code", "देश कोड चुनें"),
            tint = codeTint,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
        containerColor = cardBg,
      ) {
        AuthCountryCodes.forEach { (code, region) ->
          DropdownMenuItem(
            text = {
              Text(
                text = "$code ($region)",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                color = textPrimary,
              )
            },
            onClick = {
              onCountryCodeChange(code)
              menuExpanded = false
            },
          )
        }
      }
    }

    OutlinedTextField(
      value = mobileNumber,
      onValueChange = { input ->
        val filtered = input.filter { it.isDigit() }.take(12)
        onMobileNumberChange(filtered)
      },
      label = { Text(t("Mobile Number", "मोबाइल नंबर")) },
      placeholder = { Text(t("Enter mobile number", "मोबाइल नंबर दर्ज करें"), color = textSecondary) },
      leadingIcon = {
        Icon(
          imageVector = Icons.Default.PhoneAndroid,
          contentDescription = null,
          tint = iconTint,
        )
      },
      singleLine = true,
      isError = isError,
      shape = RoundedCornerShape(14.dp),
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = focusColor,
          unfocusedBorderColor = border,
          focusedContainerColor = cardBg,
          unfocusedContainerColor = cardBg,
          focusedLabelColor = codeTint,
          unfocusedLabelColor = textSecondary,
          focusedTextColor = textPrimary,
          unfocusedTextColor = textPrimary,
        ),
      modifier = Modifier.weight(1f).testTag(testTag),
    )
  }
}

@Composable
fun FintechPasswordField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  placeholder: String,
  modifier: Modifier = Modifier,
  isError: Boolean = false,
  testTag: String = "auth_password_input",
  useTurquoiseTheme: Boolean = false,
) {
  var visible by remember { mutableStateOf(false) }

  val cardBg = if (useTurquoiseTheme) TurqCardWhite else PnpCardWhite
  val border = if (useTurquoiseTheme) TurqBorder else PnpGreenBorder
  val focusColor = if (useTurquoiseTheme) TurqPrimary else PnpGreen
  val iconTint = if (useTurquoiseTheme) TurqIcon else PnpGreen
  val toggleTint = if (useTurquoiseTheme) TurqIcon else PnpGreenDark
  val textPrimary = if (useTurquoiseTheme) TurqTextPrimary else PnpTextPrimary
  val textSecondary = if (useTurquoiseTheme) TurqTextSecondary else PnpTextSecondary

  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    placeholder = { Text(placeholder, color = textSecondary) },
    leadingIcon = {
      Icon(
        imageVector = Icons.Default.Lock,
        contentDescription = null,
        tint = iconTint,
      )
    },
    trailingIcon = {
      IconButton(
        onClick = { visible = !visible },
        modifier = Modifier.size(48.dp).testTag("${testTag}_toggle"),
      ) {
        Icon(
          imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
          contentDescription = if (visible) t("Hide password", "पासवर्ड छुपाएं") else t("Show password", "पासवर्ड दिखाएं"),
          tint = toggleTint,
        )
      }
    },
    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
    singleLine = true,
    isError = isError,
    shape = RoundedCornerShape(14.dp),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = focusColor,
        unfocusedBorderColor = border,
        focusedContainerColor = cardBg,
        unfocusedContainerColor = cardBg,
        focusedLabelColor = toggleTint,
        unfocusedLabelColor = textSecondary,
        focusedTextColor = textPrimary,
        unfocusedTextColor = textPrimary,
      ),
    modifier = modifier.fillMaxWidth().testTag(testTag),
  )
}

@Composable
fun MathPuzzleCard(
  puzzle: MathPuzzle,
  answerInput: String,
  onAnswerChange: (String) -> Unit,
  onRefresh: () -> Unit,
  testTagPrefix: String,
  modifier: Modifier = Modifier,
  useTurquoiseTheme: Boolean = false,
) {
  var spinCount by remember { mutableStateOf(0) }
  val rotation by
    animateFloatAsState(
      targetValue = spinCount * 360f,
      animationSpec = spring(stiffness = Spring.StiffnessMedium),
      label = "puzzle_refresh_spin",
    )

  val softBg = if (useTurquoiseTheme) TurqSoft else PnpGreenSoft
  val lightBg = if (useTurquoiseTheme) TurqLight else PnpGreenLight
  val border = if (useTurquoiseTheme) TurqBorder else PnpGreenBorder
  val cardBg = if (useTurquoiseTheme) TurqCardWhite else PnpCardWhite
  val iconTint = if (useTurquoiseTheme) TurqIcon else PnpGreen
  val deepColor = if (useTurquoiseTheme) TurqTextPrimary else PnpGreenDeep
  val focusColor = if (useTurquoiseTheme) TurqPrimary else PnpGreen
  val textPrimary = if (useTurquoiseTheme) TurqTextPrimary else PnpTextPrimary
  val textSecondary = if (useTurquoiseTheme) TurqTextSecondary else PnpTextSecondary

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = softBg,
    border = BorderStroke(1.2.dp, border),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(lightBg),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Calculate,
              contentDescription = null,
              tint = iconTint,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = t("Math Puzzle Verification", "गणित पहेली सत्यापन"),
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = textPrimary,
            )
            Text(
              text = t("Solve quick math check (+, −, ×, ÷)", "त्वरित गणित जांच हल करें (+, −, ×, ÷)"),
              style = MaterialTheme.typography.labelSmall,
              color = textSecondary,
            )
          }
        }

        IconButton(
          onClick = {
            spinCount += 1
            onRefresh()
          },
          modifier =
            Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(cardBg)
              .border(1.dp, border, CircleShape)
              .testTag("${testTagPrefix}_refresh_puzzle"),
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = t("Refresh math puzzle", "गणित पहेली रीफ्रेश करें"),
            tint = iconTint,
            modifier = Modifier.rotate(rotation),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = cardBg,
          border = BorderStroke(1.2.dp, focusColor.copy(alpha = 0.45f)),
          modifier = Modifier.weight(1.1f).height(54.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = puzzle.question,
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                ),
              color = deepColor,
              modifier = Modifier.testTag("${testTagPrefix}_puzzle_question"),
            )
          }
        }

        OutlinedTextField(
          value = answerInput,
          onValueChange = { input ->
            onAnswerChange(input.filter { it.isDigit() || it == '-' }.take(6))
          },
          label = { Text(t("Answer", "उत्तर")) },
          placeholder = { Text("?", color = textSecondary) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = focusColor,
              unfocusedBorderColor = border,
              focusedContainerColor = cardBg,
              unfocusedContainerColor = cardBg,
              focusedLabelColor = iconTint,
              unfocusedLabelColor = textSecondary,
              focusedTextColor = textPrimary,
              unfocusedTextColor = textPrimary,
            ),
          modifier = Modifier.weight(0.9f).testTag("${testTagPrefix}_puzzle_answer"),
        )
      }
    }
  }
}
