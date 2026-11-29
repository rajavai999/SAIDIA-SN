package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.PasswordStrength
import com.example.data.firebase.GoogleCredentialHelper
import com.example.ui.components.AuthBgDeepDark
import com.example.ui.components.AuthBorderDark
import com.example.ui.components.AuthCardDark
import com.example.ui.components.AuthDarkOrange
import com.example.ui.components.AuthMainText
import com.example.ui.components.AuthPrimaryOrange
import com.example.ui.components.AuthSecondaryOrange
import com.example.ui.components.AuthSecondaryText
import com.example.ui.components.LuxuryAuthBackdropGlow
import com.example.ui.components.LuxuryAuthTabBar
import com.example.ui.components.LuxuryAuthTopBrandSection
import com.example.ui.components.LuxuryDarkAuthTextField
import com.example.ui.components.LuxuryDarkGoogleSignInButton
import com.example.ui.components.LuxuryFeedbackBanner
import com.example.ui.components.LuxuryOrangeGradientButton
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.AuthTab
import com.example.ui.viewmodel.AuthViewModel

@Composable
fun AuthScreen(
    authViewModel: AuthViewModel,
    onAuthenticated: () -> Unit,
    onOpenAdminLogin: () -> Unit
) {
    val state by authViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val reducedMotion = rememberReducedMotionEnabled()

    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var cardEntered by remember { mutableStateOf(reducedMotion) }

    LaunchedEffect(Unit) { cardEntered = true }

    // Ensure status bar & nav bar icons stay light on deep #080A0F background
    DisposableEffect(view, context) {
        val window = (context as? Activity)?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
        val prevLightStatus = controller?.isAppearanceLightStatusBars
        val prevLightNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
            if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    fun launchGoogleAuth() {
        authViewModel.setLoading(true)
        GoogleCredentialHelper.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { user ->
                authViewModel.onGoogleFirebaseAuthenticated(user, onAuthenticated)
            },
            onAuthError = { msg -> authViewModel.setError(msg) },
            scope = scope,
            onAuthCancelled = { authViewModel.setLoading(false) }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthBgDeepDark)
    ) {
        // Animated subtle ambient orange glows on deep #080A0F backdrop
        LuxuryAuthBackdropGlow(reducedMotion = reducedMotion)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compact Top Brand Section: Animated SN Logo, SAIDIA SN, Tagline, Welcome Back!
            LuxuryAuthTopBrandSection(reducedMotion = reducedMotion)

            // Main Dark Glass Card (#121722)
            AnimatedVisibility(
                visible = cardEntered,
                enter = if (reducedMotion) fadeIn(tween(1))
                else fadeIn(tween(300, delayMillis = 80)) + slideInVertically(tween(340, delayMillis = 80)) { 30 }
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = AuthCardDark.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    AuthMainText.copy(alpha = 0.14f),
                                    AuthBorderDark,
                                    AuthBorderDark.copy(alpha = 0.7f)
                                )
                            )
                        ),
                        shadowElevation = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = if (reducedMotion) tween(1) else spring(
                                    dampingRatio = 0.86f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Modern LOGIN | SIGN UP sliding gradient tabs
                            LuxuryAuthTabBar(
                                activeTab = state.activeTab,
                                reducedMotion = reducedMotion,
                                onSelectTab = authViewModel::selectTab
                            )

                            // Error / Success Animated Feedback Banner
                            LuxuryFeedbackBanner(
                                message = state.errorMessage ?: state.successMessage,
                                isError = state.errorMessage != null,
                                reducedMotion = reducedMotion
                            )

                            AnimatedContent(
                                targetState = state.activeTab,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                    } else {
                                        val toSignUp = targetState == AuthTab.SIGNUP
                                        (fadeIn(tween(240)) + slideInHorizontally(tween(260)) {
                                            if (toSignUp) it / 5 else -it / 5
                                        }) togetherWith (fadeOut(tween(160)) + slideOutHorizontally(tween(180)) {
                                            if (toSignUp) -it / 5 else it / 5
                                        })
                                    }
                                },
                                label = "luxury_auth_tab_transition"
                            ) { tab ->
                                when (tab) {
                                    AuthTab.LOGIN -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                                            Text(
                                                text = "আপনার অ্যাকাউন্টে লগইন করুন",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = AuthMainText
                                            )

                                            LuxuryDarkAuthTextField(
                                                value = state.loginIdentifier,
                                                onValueChange = authViewModel::onLoginIdentifierChange,
                                                label = "Email অথবা মোবাইল নাম্বার",
                                                placeholder = "আপনার Gmail অথবা মোবাইল নাম্বার লিখুন",
                                                leadingIcon = Icons.Default.AlternateEmail,
                                                testTag = "login_identifier_input",
                                                reducedMotion = reducedMotion
                                            )

                                            LuxuryDarkAuthTextField(
                                                value = state.loginPassword,
                                                onValueChange = authViewModel::onLoginPasswordChange,
                                                label = "Password",
                                                placeholder = "আপনার পাসওয়ার্ড লিখুন",
                                                leadingIcon = Icons.Default.Lock,
                                                testTag = "login_password_input",
                                                isPasswordField = true,
                                                passwordVisible = state.showLoginPassword,
                                                onTogglePasswordVisibility = authViewModel::toggleLoginPasswordVisibility,
                                                passwordToggleTestTag = "login_password_toggle",
                                                reducedMotion = reducedMotion
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(
                                                    onClick = {
                                                        resetEmail = if (state.loginIdentifier.contains("@")) state.loginIdentifier else ""
                                                        showForgotDialog = true
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("forgot_password_button")
                                                ) {
                                                    Text(
                                                        text = "পাসওয়ার্ড ভুলে গেছেন?",
                                                        color = AuthSecondaryOrange,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp
                                                    )
                                                }
                                            }

                                            LuxuryOrangeGradientButton(
                                                text = "লগইন করুন",
                                                loadingText = "যাচাই হচ্ছে...",
                                                isLoading = state.isLoading,
                                                gradientColors = listOf(AuthPrimaryOrange, AuthSecondaryOrange),
                                                reducedMotion = reducedMotion,
                                                onClick = {
                                                    if (authViewModel.validateLoginInput()) {
                                                        launchGoogleAuth()
                                                    }
                                                },
                                                modifier = Modifier.testTag("login_submit_button")
                                            )
                                        }
                                    }

                                    AuthTab.SIGNUP -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Column {
                                                Text(
                                                    text = "Create Account",
                                                    fontFamily = DisplayFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 20.sp,
                                                    color = AuthMainText
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "নতুন অ্যাকাউন্ট তৈরি করুন এবং কেনাকাটা শুরু করুন।",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = AuthSecondaryText
                                                )
                                            }

                                            // Side-by-side on wide screens (>= 420dp), stacked vertically on narrow mobile screens
                                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                                if (maxWidth >= 420.dp) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Box(modifier = Modifier.weight(1f)) {
                                                            LuxuryDarkAuthTextField(
                                                                value = state.firstName,
                                                                onValueChange = authViewModel::onFirstNameChange,
                                                                label = "ফাস্ট নেম",
                                                                placeholder = "ফাস্ট নেম লিখুন",
                                                                leadingIcon = Icons.Default.Person,
                                                                testTag = "signup_first_name",
                                                                errorText = state.firstNameError,
                                                                reducedMotion = reducedMotion
                                                            )
                                                        }
                                                        Box(modifier = Modifier.weight(1f)) {
                                                            LuxuryDarkAuthTextField(
                                                                value = state.lastName,
                                                                onValueChange = authViewModel::onLastNameChange,
                                                                label = "লাস্ট নেম",
                                                                placeholder = "লাস্ট নেম লিখুন",
                                                                leadingIcon = Icons.Default.PersonOutline,
                                                                testTag = "signup_last_name",
                                                                errorText = state.lastNameError,
                                                                reducedMotion = reducedMotion
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                        LuxuryDarkAuthTextField(
                                                            value = state.firstName,
                                                            onValueChange = authViewModel::onFirstNameChange,
                                                            label = "ফাস্ট নেম",
                                                            placeholder = "আপনার ফাস্ট নেম লিখুন",
                                                            leadingIcon = Icons.Default.Person,
                                                            testTag = "signup_first_name",
                                                            errorText = state.firstNameError,
                                                            reducedMotion = reducedMotion
                                                        )
                                                        LuxuryDarkAuthTextField(
                                                            value = state.lastName,
                                                            onValueChange = authViewModel::onLastNameChange,
                                                            label = "লাস্ট নেম",
                                                            placeholder = "আপনার লাস্ট নেম লিখুন",
                                                            leadingIcon = Icons.Default.PersonOutline,
                                                            testTag = "signup_last_name",
                                                            errorText = state.lastNameError,
                                                            reducedMotion = reducedMotion
                                                        )
                                                    }
                                                }
                                            }

                                            // 3. Email Address
                                            LuxuryDarkAuthTextField(
                                                value = state.signUpEmail,
                                                onValueChange = authViewModel::onSignUpEmailChange,
                                                label = "ইমেইল ঠিকানা",
                                                placeholder = "আপনার Gmail ঠিকানা লিখুন",
                                                leadingIcon = Icons.Default.Email,
                                                testTag = "signup_email",
                                                errorText = state.signUpEmailError,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                                reducedMotion = reducedMotion
                                            )

                                            // 4. Mobile Number
                                            LuxuryDarkAuthTextField(
                                                value = state.signUpPhone,
                                                onValueChange = authViewModel::onSignUpPhoneChange,
                                                label = "মোবাইল নাম্বার",
                                                placeholder = "01XXXXXXXXX লিখুন",
                                                leadingIcon = Icons.Default.Phone,
                                                testTag = "signup_phone",
                                                errorText = state.signUpPhoneError,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                reducedMotion = reducedMotion
                                            )

                                            // 5. Password
                                            LuxuryDarkAuthTextField(
                                                value = state.signUpPassword,
                                                onValueChange = authViewModel::onSignUpPasswordChange,
                                                label = "পাসওয়ার্ড",
                                                placeholder = "শক্তিশালী পাসওয়ার্ড লিখুন",
                                                leadingIcon = Icons.Default.Lock,
                                                testTag = "signup_password",
                                                errorText = state.signUpPasswordError,
                                                isPasswordField = true,
                                                passwordVisible = state.showSignUpPassword,
                                                onTogglePasswordVisibility = authViewModel::toggleSignUpPasswordVisibility,
                                                passwordToggleTestTag = "signup_password_toggle",
                                                reducedMotion = reducedMotion
                                            )

                                            AnimatedVisibility(
                                                visible = state.passwordStrength != PasswordStrength.EMPTY
                                            ) {
                                                val barColor = when (state.passwordStrength) {
                                                    PasswordStrength.WEAK -> ErrorRed
                                                    PasswordStrength.MEDIUM -> WarningAmber
                                                    PasswordStrength.STRONG -> SuccessGreen
                                                    PasswordStrength.EMPTY -> AuthSecondaryText
                                                }
                                                Column {
                                                    LinearProgressIndicator(
                                                        progress = { state.passwordStrength.score },
                                                        color = barColor,
                                                        trackColor = AuthBorderDark,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(5.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                    )
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(
                                                        text = state.passwordStrength.labelBn,
                                                        color = barColor,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }

                                            // 6. Confirm Password
                                            LuxuryDarkAuthTextField(
                                                value = state.confirmPassword,
                                                onValueChange = authViewModel::onConfirmPasswordChange,
                                                label = "কনফার্ম পাসওয়ার্ড",
                                                placeholder = "পুনরায় পাসওয়ার্ড লিখুন",
                                                leadingIcon = Icons.Default.Lock,
                                                testTag = "signup_confirm_password",
                                                errorText = state.confirmPasswordError,
                                                isPasswordField = true,
                                                passwordVisible = state.showConfirmPassword,
                                                onTogglePasswordVisibility = authViewModel::toggleConfirmPasswordVisibility,
                                                passwordToggleTestTag = "signup_confirm_password_toggle",
                                                reducedMotion = reducedMotion
                                            )

                                            Spacer(modifier = Modifier.height(2.dp))

                                            // Large dark-orange gradient Sign Up button
                                            LuxuryOrangeGradientButton(
                                                text = "সাইন আপ ও ভেরিফাই করুন",
                                                loadingText = "অ্যাকাউন্ট তৈরি হচ্ছে...",
                                                isLoading = state.isLoading,
                                                gradientColors = listOf(AuthDarkOrange, AuthPrimaryOrange),
                                                reducedMotion = reducedMotion,
                                                onClick = {
                                                    if (authViewModel.validateAndPrepareSignUp()) {
                                                        launchGoogleAuth()
                                                    }
                                                },
                                                modifier = Modifier.testTag("signup_submit_button")
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = AuthBorderDark)
                                Text(
                                    text = "অথবা",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AuthSecondaryText,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f), color = AuthBorderDark)
                            }

                            LuxuryDarkGoogleSignInButton(
                                isLoading = state.isLoading,
                                reducedMotion = reducedMotion,
                                onClick = { launchGoogleAuth() },
                                modifier = Modifier.testTag("google_sign_in_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Small discreet AD PN admin access below auth card (centered, readable, no large button)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onOpenAdminLogin)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("ad_pn_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Admin Portal",
                            tint = AuthSecondaryOrange.copy(alpha = 0.8f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "AD PN",
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AuthSecondaryText,
                            letterSpacing = 0.9.sp
                        )
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = AuthCardDark,
            titleContentColor = AuthMainText,
            textContentColor = AuthSecondaryText,
            title = { Text("পাসওয়ার্ড রিসেট", fontWeight = FontWeight.Bold, color = AuthMainText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "আপনার নিবন্ধিত ইমেইল ঠিকানা দিন, আমরা রিসেট লিংক পাঠাব।",
                        color = AuthSecondaryText
                    )
                    LuxuryDarkAuthTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = "ইমেইল",
                        placeholder = "example@gmail.com",
                        leadingIcon = Icons.Default.Email,
                        testTag = "forgot_password_email_input",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        reducedMotion = reducedMotion
                    )
                }
            },
            confirmButton = {
                SnBouncyButton(
                    onClick = {
                        authViewModel.sendPasswordReset(resetEmail)
                        showForgotDialog = false
                    },
                    containerColor = AuthPrimaryOrange
                ) {
                    Text("লিংক পাঠান", fontWeight = FontWeight.Bold, color = AuthMainText)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("বাতিল", color = AuthSecondaryText)
                }
            }
        )
    }
}
