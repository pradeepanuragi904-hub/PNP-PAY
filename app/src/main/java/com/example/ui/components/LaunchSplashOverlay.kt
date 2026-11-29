package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashBgStart = Color(0xFFEAFFFD)
private val SplashBgMid = Color(0xFFC9FFF7)
private val SplashBgEnd = Color(0xFFF4FFFE)

private val SplashLogoGradStart = Color(0xFF18DDC7)
private val SplashLogoGradEnd = Color(0xFF008F82)
private val SplashLogoShadow = Color(0xFF00BEAA)
private val SplashSymbolShadow = Color(0xFF00B4A0)

private val SplashTextNavy = Color(0xFF102B4B)
private val SplashTextTeal = Color(0xFF08BFAE)

private val SplashOrbitOneTop = Color(0xFF08CBB8)
private val SplashOrbitOneBottom = Color(0xFF65E9DC)
private val SplashOrbitTwoLeft = Color(0xFF50E1D3)
private val SplashOrbitTwoRight = Color(0xFF00B9A7)

private val SplashBubbleColor = Color(0xFF08CBB8)

@Composable
fun LaunchSplashOverlay(
  onSplashFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val logoScale = remember { Animatable(0.45f) }
  val logoAlpha = remember { Animatable(0f) }
  val screenAlpha = remember { Animatable(1f) }

  LaunchedEffect(Unit) {
    launch {
      logoScale.animateTo(
        targetValue = 1f,
        animationSpec =
          keyframes {
            durationMillis = 1500
            0.45f at 0 using FastOutSlowInEasing
            1.08f at 900 using FastOutSlowInEasing
            1.0f at 1500
          },
      )
    }
    launch {
      logoAlpha.animateTo(
        targetValue = 1f,
        animationSpec =
          keyframes {
            durationMillis = 1500
            0f at 0 using FastOutSlowInEasing
            1f at 900
            1f at 1500
          },
      )
    }
    launch {
      delay(1716L) // 78% of 2200ms
      screenAlpha.animateTo(
        targetValue = 0f,
        animationSpec = tween(durationMillis = 484, easing = FastOutSlowInEasing),
      )
      onSplashFinished()
    }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "splash_orbits_bubbles")

  val orbitOneRotation by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1600, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "orbit_one_rotation",
    )

  val orbitTwoRotation by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = -360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2200, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "orbit_two_rotation",
    )

  val bubbleOneOffsetY by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = -18f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "bubble_one_y",
    )

  val bubbleTwoOffsetY by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = -18f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
          initialStartOffset = StartOffset(500),
        ),
      label = "bubble_two_y",
    )

  val bubbleThreeOffsetY by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = -18f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
          initialStartOffset = StartOffset(800),
        ),
      label = "bubble_three_y",
    )

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .testTag("launch_splash_screen")
        .graphicsLayer { alpha = screenAlpha.value }
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Initial)
              if (screenAlpha.value > 0.05f) {
                event.changes.forEach { it.consume() }
              }
            }
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    // 145deg background gradient (#eafffd, #c9fff7, #f4fffe)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val start = Offset(size.width * 0.15f, 0f)
      val end = Offset(size.width * 0.85f, size.height)
      drawRect(
        brush =
          Brush.linearGradient(
            colors = listOf(SplashBgStart, SplashBgMid, SplashBgEnd),
            start = start,
            end = end,
          )
      )
    }

    // Floating Bubble 1: top 25%, left 22%, 15.dp
    Box(
      modifier =
        Modifier
          .align(Alignment.TopStart)
          .offset(
            x = maxWidth * 0.22f,
            y = maxHeight * 0.25f + bubbleOneOffsetY.dp,
          )
          .size(15.dp)
          .clip(CircleShape)
          .background(SplashBubbleColor)
    )

    // Floating Bubble 2: bottom 25%, right 20%, 15.dp
    Box(
      modifier =
        Modifier
          .align(Alignment.BottomEnd)
          .offset(
            x = -(maxWidth * 0.20f),
            y = -(maxHeight * 0.25f) + bubbleTwoOffsetY.dp,
          )
          .size(15.dp)
          .clip(CircleShape)
          .background(SplashBubbleColor)
    )

    // Floating Bubble 3: top 35%, right 15%, 9.dp
    Box(
      modifier =
        Modifier
          .align(Alignment.TopEnd)
          .offset(
            x = -(maxWidth * 0.15f),
            y = maxHeight * 0.35f + bubbleThreeOffsetY.dp,
          )
          .size(9.dp)
          .clip(CircleShape)
          .background(SplashBubbleColor)
    )

    // Orbit 1: 245.dp, 5.dp border top (#08cbb8) and bottom (#65e9dc), spinning clockwise 1.6s
    Canvas(
      modifier =
        Modifier
          .size(245.dp)
          .graphicsLayer { rotationZ = orbitOneRotation }
    ) {
      val strokePx = 5.dp.toPx()
      val inset = strokePx / 2f
      val arcSize = Size(size.width - strokePx, size.height - strokePx)
      val topLeft = Offset(inset, inset)

      drawArc(
        color = SplashOrbitOneTop,
        startAngle = 225f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Butt),
      )
      drawArc(
        color = SplashOrbitOneBottom,
        startAngle = 45f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Butt),
      )
    }

    // Orbit 2: 285.dp, 3.dp border left (#50e1d3) and right (#00b9a7), reverse spinning 2.2s
    Canvas(
      modifier =
        Modifier
          .size(285.dp)
          .graphicsLayer { rotationZ = orbitTwoRotation }
    ) {
      val strokePx = 3.dp.toPx()
      val inset = strokePx / 2f
      val arcSize = Size(size.width - strokePx, size.height - strokePx)
      val topLeft = Offset(inset, inset)

      drawArc(
        color = SplashOrbitTwoLeft,
        startAngle = 135f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Butt),
      )
      drawArc(
        color = SplashOrbitTwoRight,
        startAngle = -45f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Butt),
      )
    }

    // Launch Logo Card: 155.dp x 155.dp, radius 32.dp, white bg, soft teal shadow, logoOpen animation
    Column(
      modifier =
        Modifier
          .graphicsLayer {
            scaleX = logoScale.value
            scaleY = logoScale.value
            alpha = logoAlpha.value
          }
          .size(155.dp)
          .shadow(
            elevation = 16.dp,
            shape = RoundedCornerShape(32.dp),
            ambientColor = SplashLogoShadow.copy(alpha = 0.28f),
            spotColor = SplashLogoShadow.copy(alpha = 0.28f),
          )
          .clip(RoundedCornerShape(32.dp))
          .background(Color.White),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      // Logo Symbol: 85.dp x 85.dp, radius 23.dp, gradient #18ddc7 -> #008f82
      Box(
        modifier =
          Modifier
            .size(85.dp)
            .shadow(
              elevation = 10.dp,
              shape = RoundedCornerShape(23.dp),
              ambientColor = SplashSymbolShadow.copy(alpha = 0.35f),
              spotColor = SplashSymbolShadow.copy(alpha = 0.35f),
            )
            .clip(RoundedCornerShape(23.dp))
            .background(
              brush = Brush.linearGradient(
                colors = listOf(SplashLogoGradStart, SplashLogoGradEnd),
              )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "₮",
          color = Color.White,
          fontSize = 55.sp,
          fontWeight = FontWeight.Bold,
          lineHeight = 56.sp,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Logo Name: PNP Pay (23sp, ExtraBold, Italic)
      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(color = SplashTextNavy)) {
              append("PNP ")
            }
            withStyle(SpanStyle(color = SplashTextTeal)) {
              append("Pay")
            }
          },
        fontSize = 23.sp,
        fontWeight = FontWeight.ExtraBold,
        fontStyle = FontStyle.Italic,
        maxLines = 1,
      )
    }
  }
}
