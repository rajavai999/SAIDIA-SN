package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SnBrandLogo
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.DeepOrange
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VibrantOrange
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val logoScale = remember { Animatable(if (reducedMotion) 1f else 0.6f) }
    val textAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            textAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
            )
            delay(800)
        } else {
            delay(250)
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VibrantOrange, DeepOrange)
                )
            )
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            SnBrandLogo(
                size = 96.dp,
                modifier = Modifier.scale(logoScale.value)
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "SAIDIA SN",
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                letterSpacing = 1.5.sp,
                color = PureWhite,
                modifier = Modifier.alpha(textAlpha.value)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your Shopping, Your Choice.",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite.copy(alpha = 0.9f),
                modifier = Modifier.alpha(textAlpha.value)
            )
            Spacer(modifier = Modifier.height(36.dp))
            LinearProgressIndicator(
                color = PureWhite,
                trackColor = PureWhite.copy(alpha = 0.25f),
                modifier = Modifier
                    .width(160.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .alpha(textAlpha.value)
            )
        }
    }
}
