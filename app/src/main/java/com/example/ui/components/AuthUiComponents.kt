package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BengaliBodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.AuthTab
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Luxury Dark E-Commerce Auth Palette (Explicit colors — immune to light/dark system overrides)
val AuthBgDeepDark = Color(0xFF080A0F)
val AuthCardDark = Color(0xFF121722)
val AuthInputBgDark = Color(0xFF0D121B)
val AuthPrimaryOrange = Color(0xFFFF6500)
val AuthSecondaryOrange = Color(0xFFFF8A00)
val AuthDarkOrange = Color(0xFFC2410C)
val AuthMainText = Color(0xFFFFFFFF)
val AuthSecondaryText = Color(0xFFA6AAB4)
val AuthBorderDark = Color(0xFF303744)

@Composable
fun LuxuryAuthBackdropGlow(
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val orbit = if (reducedMotion) {
        0f
    } else {
        val infinite = rememberInfiniteTransition(label = "auth_ambient_glow")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glow_orbit"
        ).value
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val x1 = w * 0.5f + cos(orbit) * (w * 0.12f)
        val y1 = h * 0.11f + sin(orbit) * (h * 0.03f)
        val x2 = w * 0.86f + sin(orbit * 0.7f) * (w * 0.08f)
        val y2 = h * 0.42f + cos(orbit * 0.7f) * (h * 0.04f)
        val x3 = w * 0.14f - cos(orbit * 0.6f) * (w * 0.07f)
        val y3 = h * 0.78f + sin(orbit * 0.6f) * (h * 0.04f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AuthPrimaryOrange.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(x1, y1),
                radius = w * 0.65f
            ),
            center = Offset(x1, y1),
            radius = w * 0.65f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AuthSecondaryOrange.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(x2, y2),
                radius = w * 0.52f
            ),
            center = Offset(x2, y2),
            radius = w * 0.52f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AuthPrimaryOrange.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(x3, y3),
                radius = w * 0.45f
            ),
            center = Offset(x3, y3),
            radius = w * 0.45f
        )
    }
}

@Composable
fun LuxuryAuthTopBrandSection(
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { entered = true }

    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.55f,
        animationSpec = if (reducedMotion) tween(1) else spring(
            dampingRatio = 0.58f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sn_logo_scale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 1 else 360),
        label = "sn_logo_alpha"
    )
    val glowPulse = if (reducedMotion) {
        1f
    } else {
        val infinite = rememberInfiniteTransition(label = "logo_glow_pulse")
        infinite.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "logo_glow_scale"
        ).value
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, bottom = 14.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Animated SN logo inside orange rounded-square container with subtle orange glow
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(logoScale)
                .alpha(logoAlpha)
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .scale(glowPulse)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                AuthPrimaryOrange.copy(alpha = 0.45f),
                                AuthSecondaryOrange.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(17.dp),
                        ambientColor = AuthPrimaryOrange,
                        spotColor = AuthPrimaryOrange
                    )
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(AuthPrimaryOrange, AuthSecondaryOrange)
                        )
                    )
                    .border(1.2.dp, AuthMainText.copy(alpha = 0.28f), RoundedCornerShape(17.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SN",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = AuthMainText,
                    letterSpacing = (-1).sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedVisibility(
            visible = entered,
            enter = if (reducedMotion) fadeIn(tween(1))
            else fadeIn(tween(340, delayMillis = 70)) + slideInVertically(tween(340, delayMillis = 70)) { 18 }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SAIDIA ",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        color = AuthMainText,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "SN",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        color = AuthPrimaryOrange,
                        letterSpacing = 1.4.sp
                    )
                }
                Text(
                    text = "Your Shopping, Your Choice.",
                    fontFamily = DisplayFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = AuthSecondaryText,
                    letterSpacing = 0.3.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Welcome Back!",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = AuthMainText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "আপনার পছন্দের শপিং অভিজ্ঞতায় ফিরে আসুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = AuthSecondaryText
                )
            }
        }
    }
}

@Composable
fun LuxuryAuthTabBar(
    activeTab: AuthTab,
    reducedMotion: Boolean,
    onSelectTab: (AuthTab) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AuthInputBgDark)
            .border(1.dp, AuthBorderDark, RoundedCornerShape(16.dp))
            .padding(4.dp)
    ) {
        val segmentWidth = (maxWidth - 4.dp) / 2
        val indicatorOffset by animateDpAsState(
            targetValue = if (activeTab == AuthTab.LOGIN) 0.dp else segmentWidth + 4.dp,
            animationSpec = if (reducedMotion) tween(1) else spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "luxury_tab_slide"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(12.dp),
                    ambientColor = AuthPrimaryOrange,
                    spotColor = AuthPrimaryOrange
                )
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(AuthPrimaryOrange, AuthSecondaryOrange)
                    )
                )
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LuxuryTabLabel(
                title = "LOGIN",
                selected = activeTab == AuthTab.LOGIN,
                onClick = { onSelectTab(AuthTab.LOGIN) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("tab_login")
            )
            LuxuryTabLabel(
                title = "SIGN UP",
                selected = activeTab == AuthTab.SIGNUP,
                onClick = { onSelectTab(AuthTab.SIGNUP) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("tab_signup")
            )
        }
    }
}

@Composable
private fun LuxuryTabLabel(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor by animateColorAsState(
        targetValue = if (selected) AuthMainText else AuthSecondaryText,
        animationSpec = tween(200),
        label = "luxury_tab_text"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontFamily = DisplayFontFamily,
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            letterSpacing = 0.9.sp,
            maxLines = 1
        )
    }
}

@Composable
fun LuxuryDarkAuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    isPasswordField: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    passwordToggleTestTag: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    reducedMotion: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }
    val hasError = !errorText.isNullOrBlank()

    // Error horizontal shake animation
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(errorText) {
        if (!errorText.isNullOrBlank() && !reducedMotion) {
            val steps = listOf(-12f, 12f, -9f, 9f, -5f, 5f, 0f)
            for (target in steps) {
                shakeOffset.animateTo(target, tween(42))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            hasError -> ErrorRed
            isFocused -> AuthPrimaryOrange
            else -> AuthBorderDark
        },
        animationSpec = tween(200),
        label = "input_border_color"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused || hasError) 1.7.dp else 1.2.dp,
        animationSpec = tween(180),
        label = "input_border_width"
    )
    val glowElevation by animateDpAsState(
        targetValue = if (isFocused && !hasError) 8.dp else 0.dp,
        animationSpec = tween(220),
        label = "input_glow_elevation"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            hasError -> ErrorRed
            isFocused -> AuthPrimaryOrange
            else -> AuthSecondaryText
        },
        animationSpec = tween(200),
        label = "input_icon_tint"
    )
    val eyeRotation by animateFloatAsState(
        targetValue = if (passwordVisible) 180f else 0f,
        animationSpec = if (reducedMotion) tween(1) else spring(dampingRatio = 0.65f),
        label = "luxury_eye_rotation"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
    ) {
        Text(
            text = label,
            fontFamily = BengaliBodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = if (hasError) ErrorRed else AuthMainText.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
        )

        Surface(
            color = AuthInputBgDark,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .shadow(
                    elevation = glowElevation,
                    shape = RoundedCornerShape(14.dp),
                    ambientColor = AuthPrimaryOrange,
                    spotColor = AuthPrimaryOrange
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusRequester.requestFocus()
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = if (isPasswordField) 4.dp else 14.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    interactionSource = interactionSource,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = BengaliBodyFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = AuthMainText
                    ),
                    cursorBrush = SolidColor(AuthPrimaryOrange),
                    visualTransformation = if (isPasswordField && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    fontFamily = BengaliBodyFontFamily,
                                    fontSize = 14.sp,
                                    color = AuthSecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag(testTag)
                )
                if (isPasswordField && onTogglePasswordVisibility != null) {
                    IconButton(
                        onClick = onTogglePasswordVisibility,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .let { m -> if (passwordToggleTestTag != null) m.testTag(passwordToggleTestTag) else m }
                    ) {
                        AnimatedContent(
                            targetState = passwordVisible,
                            transitionSpec = {
                                if (reducedMotion) fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                else (scaleIn(initialScale = 0.72f) + fadeIn(tween(180))) togetherWith
                                    (scaleOut(targetScale = 0.72f) + fadeOut(tween(120)))
                            },
                            label = "luxury_password_eye_anim"
                        ) { visible ->
                            Icon(
                                imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "পাসওয়ার্ড দেখুন বা লুকান",
                                tint = if (visible) AuthSecondaryOrange else AuthSecondaryText,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(if (visible) eyeRotation - 180f else eyeRotation)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = hasError,
            enter = if (reducedMotion) fadeIn(tween(1)) else fadeIn(tween(180)) + expandVertically(),
            exit = if (reducedMotion) fadeOut(tween(1)) else fadeOut(tween(140)) + shrinkVertically()
        ) {
            Text(
                text = errorText.orEmpty(),
                color = ErrorRed,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp, top = 5.dp)
            )
        }
    }
}

@Composable
fun LuxuryFeedbackBanner(
    message: String?,
    isError: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(message, isError) {
        if (!message.isNullOrBlank() && isError && !reducedMotion) {
            val steps = listOf(-10f, 10f, -7f, 7f, -4f, 4f, 0f)
            for (target in steps) {
                shakeOffset.animateTo(target, tween(40))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = if (reducedMotion) fadeIn(tween(1)) else fadeIn(tween(220)) + expandVertically(),
        exit = if (reducedMotion) fadeOut(tween(1)) else fadeOut(tween(160)) + shrinkVertically(),
        modifier = modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
    ) {
        val accent = if (isError) ErrorRed else SuccessGreen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = isError,
                transitionSpec = {
                    if (reducedMotion) fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    else (scaleIn(spring(dampingRatio = 0.52f)) + fadeIn()) togetherWith fadeOut()
                },
                label = "feedback_icon_anim"
            ) { err ->
                Icon(
                    imageVector = if (err) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message.orEmpty(),
                color = AuthMainText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun LuxuryOrangeGradientButton(
    text: String,
    loadingText: String,
    isLoading: Boolean,
    gradientColors: List<Color>,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion && !isLoading) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "orange_btn_scale"
    )
    val glowAlpha = if (reducedMotion) {
        0.55f
    } else {
        val infinite = rememberInfiniteTransition(label = "orange_btn_glow")
        infinite.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "btn_glow_alpha"
        ).value
    }
    val glowDp by animateDpAsState(
        targetValue = when {
            isLoading -> 4.dp
            pressed || hovered -> 16.dp
            else -> 12.dp
        },
        animationSpec = tween(200),
        label = "orange_btn_shadow"
    )

    Surface(
        onClick = { if (!isLoading) onClick() },
        enabled = !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .minimumInteractiveComponentSize()
            .scale(scale)
            .shadow(
                elevation = glowDp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = AuthPrimaryOrange.copy(alpha = glowAlpha),
                spotColor = AuthPrimaryOrange.copy(alpha = glowAlpha)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = if (isLoading) gradientColors.map { it.copy(alpha = 0.72f) } else gradientColors
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = isLoading,
                transitionSpec = {
                    if (reducedMotion) fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    else (fadeIn(tween(200)) + scaleIn(initialScale = 0.92f)) togetherWith fadeOut(tween(140))
                },
                label = "luxury_btn_loading"
            ) { loading ->
                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = AuthMainText,
                            strokeWidth = 2.2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = loadingText,
                            color = AuthMainText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = text,
                            color = AuthMainText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = AuthMainText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LuxuryDarkGoogleSignInButton(
    isLoading: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion && !isLoading) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dark_google_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed || hovered || isLoading) AuthSecondaryOrange else AuthBorderDark,
        animationSpec = tween(200),
        label = "dark_google_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed || hovered) Color(0xFF1A2233) else Color.White.copy(alpha = 0.04f),
        animationSpec = tween(200),
        label = "dark_google_bg"
    )

    Surface(
        onClick = { if (!isLoading) onClick() },
        enabled = !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .minimumInteractiveComponentSize()
            .scale(scale)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AnimatedContent(
                targetState = isLoading,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "dark_google_icon"
            ) { loading ->
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = AuthPrimaryOrange,
                        strokeWidth = 2.dp
                    )
                } else {
                    OfficialGoogleGIcon(modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Google দিয়ে সাইন ইন করুন",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = AuthMainText
            )
        }
    }
}

@Composable
private fun OfficialGoogleGIcon(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(AuthMainText),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(15.dp)) {
            val strokeWidth = size.minDimension * 0.24f
            val arcInset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(arcInset, arcInset)

            // Red top arc
            drawArc(
                color = Color(0xFFEA4335),
                startAngle = 215f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            // Yellow left arc
            drawArc(
                color = Color(0xFFFBBC05),
                startAngle = 135f,
                sweepAngle = 82f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            // Green bottom arc
            drawArc(
                color = Color(0xFF34A853),
                startAngle = 35f,
                sweepAngle = 102f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            // Blue right arc
            drawArc(
                color = Color(0xFF4285F4),
                startAngle = -5f,
                sweepAngle = 45f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            // Blue horizontal bar of G
            drawLine(
                color = Color(0xFF4285F4),
                start = Offset(size.width * 0.50f, size.height * 0.50f),
                end = Offset(size.width * 0.94f, size.height * 0.50f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Butt
            )
        }
    }
}
