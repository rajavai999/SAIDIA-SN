package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.PasswordStrength
import com.example.core.ValidationUtils
import com.example.data.firebase.GoogleCredentialHelper
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.SnBrandLogo
import com.example.ui.components.SnFeedbackBanner
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.AdminDeepSlate
import com.example.ui.theme.AdminIndigoAccent
import com.example.ui.theme.AdminMidnightNavy
import com.example.ui.theme.AdminTealAccent
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VibrantOrange
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.AdminViewModel

@Composable
fun AdminLoginScreen(
    adminViewModel: AdminViewModel,
    isNormalUserSignedIn: Boolean,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val state by adminViewModel.sessionState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val reducedMotion = rememberReducedMotionEnabled()

    // Stage 0: Security Code Gate
    var securityCodeInput by remember { mutableStateOf("") }
    var showSecurityCode by remember { mutableStateOf(false) }

    // 0 = Login, 1 = Seller Admin Sign Up
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // Login inputs (Email or Phone + Password)
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }
    var saveToGoogleOnLogin by remember { mutableStateOf(true) }

    // Sign Up inputs (Admin Name, Email, Phone, Password, Confirm Password)
    var signUpName by remember { mutableStateOf("") }
    var signUpEmail by remember { mutableStateOf("") }
    var signUpPhone by remember { mutableStateOf("") }
    var signUpPassword by remember { mutableStateOf("") }
    var signUpConfirmPassword by remember { mutableStateOf("") }
    var showSignUpPassword by remember { mutableStateOf(false) }
    var saveToGoogleOnSignUp by remember { mutableStateOf(true) }

    var showForgotDialog by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    // Auto-prefill email if Google is already connected on Secondary Auth
    LaunchedEffect(state.secondaryAdminEmail) {
        val mail = state.secondaryAdminEmail.orEmpty()
        if (mail.isNotBlank()) {
            if (signUpEmail.isBlank()) signUpEmail = mail
            if (loginIdentifier.isBlank()) loginIdentifier = mail
        }
    }

    // Subtle executive ambient aura animation
    val infiniteTransition = rememberInfiniteTransition(label = "admin_aura")
    val auraShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_shift"
    )
    val effectiveShift = if (reducedMotion) 0.4f else auraShift

    // Entrance spring for the central card
    var cardVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { cardVisible = true }
    val cardScale by animateFloatAsState(
        targetValue = if (cardVisible || reducedMotion) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "admin_card_scale"
    )

    val savePasswordPrompt: suspend (String, String) -> Unit = { id, pw ->
        GoogleCredentialHelper.savePasswordToGoogleManager(
            context = context,
            credentialManager = credentialManager,
            identifier = id,
            password = pw
        )
    }

    fun executeLogin(identifier: String, password: String) {
        val cleanId = identifier.trim()
        if (!ValidationUtils.isValidEmailOrBangladeshPhone(cleanId)) {
            localError = "সঠিক ইমেইল অথবা বাংলাদেশি ফোন নাম্বার লিখুন।"
            return
        }
        if (password.isEmpty()) {
            localError = "পাসওয়ার্ড লিখুন।"
            return
        }
        localError = null
        if (state.isSecondaryGoogleVerified) {
            adminViewModel.loginSellerAdmin(
                emailOrPhone = cleanId,
                password = password,
                offerSaveCredential = saveToGoogleOnLogin,
                onSaveCredentialsPrompt = savePasswordPrompt
            )
        } else {
            adminViewModel.setLoading(true)
            GoogleCredentialHelper.onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                targetAuth = adminViewModel.getSecondaryAuth(),
                onAuthSuccess = {
                    adminViewModel.refreshSecondaryAuthState()
                    adminViewModel.loginSellerAdmin(
                        emailOrPhone = cleanId,
                        password = password,
                        offerSaveCredential = saveToGoogleOnLogin,
                        onSaveCredentialsPrompt = savePasswordPrompt
                    )
                },
                onAuthError = { msg -> adminViewModel.setError(msg) },
                scope = scope,
                onAuthCancelled = { adminViewModel.setLoading(false) }
            )
        }
    }

    fun executeSignUp() {
        val check = ValidationUtils.validateSellerAdminSignUp(
            adminName = signUpName,
            email = signUpEmail,
            phone = signUpPhone,
            password = signUpPassword,
            confirmPassword = signUpConfirmPassword
        )
        if (!check.isValid) {
            localError = check.adminNameError ?: check.emailError ?: check.phoneError
                ?: check.passwordError ?: check.confirmPasswordError ?: "সব তথ্য সঠিকভাবে পূরণ করুন।"
            return
        }
        localError = null
        val promptIfEnabled: suspend (String, String) -> Unit = { id, pw ->
            if (saveToGoogleOnSignUp) savePasswordPrompt(id, pw)
        }
        if (state.isSecondaryGoogleVerified) {
            adminViewModel.signUpSellerAdmin(
                adminName = signUpName,
                email = signUpEmail,
                phone = signUpPhone,
                password = signUpPassword,
                confirmPassword = signUpConfirmPassword,
                onSaveCredentialsPrompt = promptIfEnabled
            )
        } else {
            adminViewModel.setLoading(true)
            GoogleCredentialHelper.onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                targetAuth = adminViewModel.getSecondaryAuth(),
                onAuthSuccess = {
                    adminViewModel.refreshSecondaryAuthState()
                    adminViewModel.signUpSellerAdmin(
                        adminName = signUpName,
                        email = signUpEmail,
                        phone = signUpPhone,
                        password = signUpPassword,
                        confirmPassword = signUpConfirmPassword,
                        onSaveCredentialsPrompt = promptIfEnabled
                    )
                },
                onAuthError = { msg -> adminViewModel.setError(msg) },
                scope = scope,
                onAuthCancelled = { adminViewModel.setLoading(false) }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        AdminMidnightNavy,
                        AdminDeepSlate,
                        Color(0xFF172554)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Animated Ambient Executive Aura
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VibrantOrange.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(
                        x = size.width * (0.15f + 0.2f * effectiveShift),
                        y = size.height * 0.14f
                    ),
                    radius = size.width * 0.65f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AdminTealAccent.copy(alpha = 0.2f),
                        Color.Transparent
                    ),
                    center = Offset(
                        x = size.width * (0.85f - 0.15f * effectiveShift),
                        y = size.height * 0.85f
                    ),
                    radius = size.width * 0.7f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .scale(cardScale),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_login_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = PureWhite
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = if (state.isSecurityGateUnlocked) "SAIDIA SN SELLER & ADMIN PORTAL"
                            else "SECURITY GATE",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = VibrantOrange,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = if (state.isSecurityGateUnlocked) "সেলার ও অ্যাডমিন অ্যাকাউন্ট পোর্টাল"
                            else "সিকিউরিটি কোড যাচাই",
                            color = PureWhite.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isNormalUserSignedIn && state.isSecurityGateUnlocked,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        color = AdminTealAccent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AdminTealAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.VerifiedUser, null, tint = Color(0xFF5EEAD4), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "আপনার সাধারণ কাস্টমার সেশন নিরাপদে আলাদা থাকবে।",
                                color = PureWhite,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PureWhite.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                ) {
                    AnimatedContent(
                        targetState = state.isSecurityGateUnlocked,
                        transitionSpec = {
                            if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            else (fadeIn(tween(260)) + slideInHorizontally { it / 6 }) togetherWith
                                (fadeOut(tween(180)) + slideOutHorizontally { -it / 6 })
                        },
                        label = "admin_security_gate_transition"
                    ) { gateUnlocked ->
                        if (!gateUnlocked) {
                            // STAGE 0: 812921 Security Gate — zero login/signup UI until verified
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(AdminMidnightNavy, AdminIndigoAccent))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Shield,
                                        contentDescription = "সিকিউরিটি গেট",
                                        tint = VibrantOrange,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Text(
                                    text = "অ্যাডমিন পোর্টাল সিকিউরিটি কোড",
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    color = AdminMidnightNavy,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "লগইন ও সেলার সাইন আপ অপশন দেখতে অনুগ্রহ করে সিকিউরিটি কোড লিখুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedGray,
                                    textAlign = TextAlign.Center
                                )

                                SnFeedbackBanner(
                                    message = localError ?: state.errorMessage,
                                    isError = true
                                )

                                OutlinedTextField(
                                    value = securityCodeInput,
                                    onValueChange = {
                                        if (it.length <= 12) {
                                            securityCodeInput = it
                                            localError = null
                                            adminViewModel.clearStatus()
                                        }
                                    },
                                    label = { Text("সিকিউরিটি কোড") },
                                    placeholder = { Text("৬ সংখ্যার সিকিউরিটি কোড লিখুন") },
                                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showSecurityCode = !showSecurityCode },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = if (showSecurityCode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "সিকিউরিটি কোড দেখুন বা লুকান"
                                            )
                                        }
                                    },
                                    visualTransformation = if (showSecurityCode) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.NumberPassword,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (adminViewModel.verifySecurityGateCode(securityCodeInput)) {
                                                securityCodeInput = ""
                                                localError = null
                                            }
                                        }
                                    ),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_security_code_input")
                                )

                                SnBouncyButton(
                                    onClick = {
                                        if (adminViewModel.verifySecurityGateCode(securityCodeInput)) {
                                            securityCodeInput = ""
                                            localError = null
                                        }
                                    },
                                    containerColor = AdminMidnightNavy,
                                    contentColor = PureWhite,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_security_code_submit")
                                ) {
                                    Text(
                                        text = "সিকিউরিটি কোড যাচাই করুন",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        } else {
                            // STAGE 1 & 2: Seller Admin Login & Sign Up Portal
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SnBrandLogo(size = 48.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "SAIDIA SN ADMIN",
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 19.sp,
                                            color = AdminMidnightNavy
                                        )
                                        Text(
                                            text = "সেলার ও অ্যাডমিন অ্যাক্সেস",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AdminTealAccent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Surface(
                                        color = AdminIndigoAccent.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "PRO",
                                            color = AdminIndigoAccent,
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                // Animated Segmented Switcher: লগইন | সাইন আপ
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(4.dp)
                                ) {
                                    listOf(0 to "লগইন", 1 to "সাইন আপ").forEach { (index, title) ->
                                        val isSelected = selectedTab == index
                                        val tabBg by animateColorAsState(
                                            targetValue = if (isSelected) AdminMidnightNavy else Color.Transparent,
                                            animationSpec = tween(if (reducedMotion) 0 else 220),
                                            label = "admin_tab_bg_$index"
                                        )
                                        val tabFg by animateColorAsState(
                                            targetValue = if (isSelected) PureWhite else MutedGray,
                                            animationSpec = tween(if (reducedMotion) 0 else 220),
                                            label = "admin_tab_fg_$index"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(tabBg)
                                                .clickable {
                                                    selectedTab = index
                                                    localError = null
                                                    adminViewModel.clearStatus()
                                                }
                                                .minimumInteractiveComponentSize()
                                                .padding(vertical = 10.dp)
                                                .testTag(if (index == 0) "admin_tab_login" else "admin_tab_signup"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = title,
                                                color = tabFg,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }

                                SnFeedbackBanner(
                                    message = localError ?: state.errorMessage ?: state.statusMessage,
                                    isError = (localError ?: state.errorMessage) != null
                                )

                                // Secondary Google Status Pill (isolated from user session)
                                Surface(
                                    color = if (state.isSecondaryGoogleVerified) {
                                        AdminTealAccent.copy(alpha = 0.1f)
                                    } else {
                                        AdminIndigoAccent.copy(alpha = 0.08f)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (state.isSecondaryGoogleVerified) Icons.Default.CheckCircle else Icons.Default.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = if (state.isSecondaryGoogleVerified) AdminTealAccent else AdminIndigoAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (state.isSecondaryGoogleVerified) {
                                                "Google সংযুক্ত: ${state.secondaryAdminEmail ?: "Verified"}"
                                            } else {
                                                "সাইন আপ/লগইন বাটনে ট্যাপ করলে Google অ্যাকাউন্ট সংযুক্ত হবে"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = {
                                                if (state.isSecondaryGoogleVerified) {
                                                    adminViewModel.switchSecondaryAdminGoogleAccount()
                                                } else {
                                                    adminViewModel.setLoading(true)
                                                    GoogleCredentialHelper.onGoogleSignInClicked(
                                                        context = context,
                                                        credentialManager = credentialManager,
                                                        targetAuth = adminViewModel.getSecondaryAuth(),
                                                        onAuthSuccess = {
                                                            adminViewModel.setLoading(false)
                                                            adminViewModel.refreshSecondaryAuthState()
                                                        },
                                                        onAuthError = { msg -> adminViewModel.setError(msg) },
                                                        scope = scope,
                                                        onAuthCancelled = { adminViewModel.setLoading(false) }
                                                    )
                                                }
                                            },
                                            modifier = Modifier.testTag("admin_secondary_google_button")
                                        ) {
                                            Text(
                                                text = if (state.isSecondaryGoogleVerified) "পরিবর্তন" else "সংযুক্ত করুন",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Animated Tab Content (Login vs Seller Admin Sign Up)
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                        } else {
                                            val dir = if (targetState > initialState) 1 else -1
                                            (fadeIn(tween(240)) + slideInHorizontally { dir * it / 4 }) togetherWith
                                                (fadeOut(tween(180)) + slideOutHorizontally { -dir * it / 4 })
                                        }
                                    },
                                    label = "admin_auth_tab_content"
                                ) { tabIndex ->
                                    if (tabIndex == 0) {
                                        // LOGIN TAB: ইমেইল বা ফোন নাম্বার + পাসওয়ার্ড + Google Password Manager
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = loginIdentifier,
                                                onValueChange = {
                                                    loginIdentifier = it
                                                    localError = null
                                                    adminViewModel.clearStatus()
                                                },
                                                label = { Text("ইমেইল বা ফোন নাম্বার") },
                                                placeholder = { Text("example@gmail.com বা 017XXXXXXXX") },
                                                leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null) },
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Email,
                                                    imeAction = ImeAction.Next
                                                ),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_login_identifier_input")
                                            )

                                            OutlinedTextField(
                                                value = loginPassword,
                                                onValueChange = {
                                                    loginPassword = it
                                                    localError = null
                                                    adminViewModel.clearStatus()
                                                },
                                                label = { Text("পাসওয়ার্ড") },
                                                placeholder = { Text("আপনার পাসওয়ার্ড লিখুন") },
                                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                                trailingIcon = {
                                                    IconButton(
                                                        onClick = { showLoginPassword = !showLoginPassword },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("admin_login_password_toggle")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (showLoginPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                            contentDescription = "পাসওয়ার্ড দেখুন বা লুকান"
                                                        )
                                                    }
                                                },
                                                visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Password,
                                                    imeAction = ImeAction.Done
                                                ),
                                                keyboardActions = KeyboardActions(
                                                    onDone = { executeLogin(loginIdentifier, loginPassword) }
                                                ),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_login_password_input")
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { saveToGoogleOnLogin = !saveToGoogleOnLogin }
                                            ) {
                                                Checkbox(
                                                    checked = saveToGoogleOnLogin,
                                                    onCheckedChange = { saveToGoogleOnLogin = it },
                                                    colors = CheckboxDefaults.colors(checkedColor = AdminTealAccent)
                                                )
                                                Text(
                                                    text = "ভবিষ্যতের জন্য Google-এ ইমেইল ও পাসওয়ার্ড সেভ করুন",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MutedGray
                                                )
                                            }

                                            SnBouncyButton(
                                                onClick = { executeLogin(loginIdentifier, loginPassword) },
                                                enabled = !state.isLoading,
                                                containerColor = VibrantOrange,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_login_submit_button")
                                            ) {
                                                if (state.isLoading) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(22.dp),
                                                        color = PureWhite,
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    Text(
                                                        text = "অ্যাডমিন লগইন করুন",
                                                        fontFamily = DisplayFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp
                                                    )
                                                }
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    localError = null
                                                    GoogleCredentialHelper.getSavedPasswordFromGoogleManager(
                                                        context = context,
                                                        credentialManager = credentialManager,
                                                        scope = scope,
                                                        onSuccess = { savedId, savedPw ->
                                                            loginIdentifier = savedId
                                                            loginPassword = savedPw
                                                            executeLogin(savedId, savedPw)
                                                        },
                                                        onCancelledOrEmpty = {
                                                            localError = "কোনো সেভ করা পাসওয়ার্ড নির্বাচন করা হয়নি।"
                                                        },
                                                        onError = { err -> localError = err }
                                                    )
                                                },
                                                enabled = !state.isLoading,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("admin_use_saved_password_button")
                                            ) {
                                                Icon(Icons.Default.Key, contentDescription = null, tint = AdminIndigoAccent, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Google সেভ করা পাসওয়ার্ড দিয়ে লগইন",
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AdminMidnightNavy,
                                                    fontSize = 13.sp
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = {
                                                        showForgotDialog = true
                                                        localError = null
                                                    },
                                                    modifier = Modifier.testTag("admin_forgot_password_button")
                                                ) {
                                                    Text("পাসওয়ার্ড ভুলে গেছেন?", fontSize = 12.sp)
                                                }
                                                TextButton(
                                                    onClick = {
                                                        selectedTab = 1
                                                        localError = null
                                                        adminViewModel.clearStatus()
                                                    }
                                                ) {
                                                    Text("নতুন সেলার? সাইন আপ করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    } else {
                                        // SIGN UP TAB: অ্যাডমিন নাম, ইমেইল, ফোন নাম্বার, পাসওয়ার্ড, কনফার্ম পাসওয়ার্ড
                                        val strength = ValidationUtils.evaluatePasswordStrength(signUpPassword)
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = signUpName,
                                                onValueChange = {
                                                    signUpName = it
                                                    localError = null
                                                    adminViewModel.clearStatus()
                                                },
                                                label = { Text("অ্যাডমিন নাম") },
                                                placeholder = { Text("আপনার বা শপের অ্যাডমিন নাম লিখুন") },
                                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_signup_name_input")
                                            )

                                            OutlinedTextField(
                                                value = signUpEmail,
                                                onValueChange = {
                                                    signUpEmail = it
                                                    localError = null
                                                    adminViewModel.clearStatus()
                                                },
                                                label = { Text("ইমেইল") },
                                                placeholder = { Text("example@gmail.com") },
                                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Email,
                                                    imeAction = ImeAction.Next
                                                ),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_signup_email_input")
                                            )

                                            OutlinedTextField(
                                                value = signUpPhone,
                                                onValueChange = {
                                                    signUpPhone = it
                                                    localError = null
                                                    adminViewModel.clearStatus()
                                                },
                                                label = { Text("ফোন নাম্বার") },
                                                placeholder = { Text("017XXXXXXXX") },
                                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Phone,
                                                    imeAction = ImeAction.Next
                                                ),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_signup_phone_input")
                                            )

                                            OutlinedTextField(
                                                value = signUpPassword,
                                                onValueChange = {
                                                    signUpPassword = it
                                                    localError = null
                                                    adminViewModel.clearStatus()
                                                },
                                                label = { Text("পাসওয়ার্ড") },
                                                placeholder = { Text("কমপক্ষে ৮ অক্ষর (অক্ষর + সংখ্যা)") },
                                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                                trailingIcon = {
                                                    IconButton(
                                                        onClick = { showSignUpPassword = !showSignUpPassword },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("admin_signup_password_toggle")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (showSignUpPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                            contentDescription = "পাসওয়ার্ড দেখুন বা লুকান"
                                                        )
                                                    }
                                                },
                                                visualTransformation = if (showSignUpPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Password,
                                                    imeAction = ImeAction.Next
                                                ),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_signup_password_input")
                                            )

                                            AnimatedVisibility(visible = signUpPassword.isNotEmpty()) {
                                                val barColor by animateColorAsState(
                                                    targetValue = when (strength) {
                                                        PasswordStrength.STRONG -> SuccessGreen
                                                        PasswordStrength.MEDIUM -> WarningAmber
                                                        else -> ErrorRed
                                                    },
                                                    label = "pw_strength_color"
                                                )
                                                val barProgress by animateFloatAsState(
                                                    targetValue = strength.score,
                                                    animationSpec = tween(250),
                                                    label = "pw_strength_progress"
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    LinearProgressIndicator(
                                                        progress = { barProgress },
                                                        color = barColor,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                    )
                                                    Text(strength.labelBn, fontSize = 11.sp, color = barColor)
                                                }
                                            }

                                            OutlinedTextField(
                                                value = signUpConfirmPassword,
                                                onValueChange = {
                                                    signUpConfirmPassword = it
                                                    localError = null
                                                    adminViewModel.clearStatus()
                                                },
                                                label = { Text("কনফার্ম পাসওয়ার্ড") },
                                                placeholder = { Text("পাসওয়ার্ডটি পুনরায় লিখুন") },
                                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                                visualTransformation = if (showSignUpPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Password,
                                                    imeAction = ImeAction.Done
                                                ),
                                                keyboardActions = KeyboardActions(onDone = { executeSignUp() }),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_signup_confirm_password_input")
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { saveToGoogleOnSignUp = !saveToGoogleOnSignUp }
                                            ) {
                                                Checkbox(
                                                    checked = saveToGoogleOnSignUp,
                                                    onCheckedChange = { saveToGoogleOnSignUp = it },
                                                    colors = CheckboxDefaults.colors(checkedColor = AdminTealAccent)
                                                )
                                                Text(
                                                    text = "Google পাসওয়ার্ড ম্যানেজারে ইমেইল ও পাসওয়ার্ড সেভ করুন",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MutedGray
                                                )
                                            }

                                            SnBouncyButton(
                                                onClick = { executeSignUp() },
                                                enabled = !state.isLoading,
                                                containerColor = AdminTealAccent,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_signup_submit_button")
                                            ) {
                                                if (state.isLoading) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(22.dp),
                                                        color = PureWhite,
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    Text(
                                                        text = "সেলার অ্যাডমিন সাইন আপ করুন",
                                                        fontFamily = DisplayFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        var resetIdentifier by remember { mutableStateOf(loginIdentifier) }
        var resetNewPw by remember { mutableStateOf("") }
        var resetConfirmPw by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("অ্যাডমিন পাসওয়ার্ড রিসেট", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "আপনার নিবন্ধিত ইমেইল বা ফোন নাম্বার এবং নতুন পাসওয়ার্ড দিন। (প্রয়োজনে Google অ্যাকাউন্ট যাচাই হবে)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
                    )
                    OutlinedTextField(
                        value = resetIdentifier,
                        onValueChange = { resetIdentifier = it },
                        label = { Text("ইমেইল বা ফোন নাম্বার") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = resetNewPw,
                        onValueChange = { resetNewPw = it },
                        label = { Text("নতুন পাসওয়ার্ড") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = resetConfirmPw,
                        onValueChange = { resetConfirmPw = it },
                        label = { Text("কনফার্ম পাসওয়ার্ড") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showForgotDialog = false
                        if (state.isSecondaryGoogleVerified) {
                            adminViewModel.resetSellerAdminPassword(
                                emailOrPhone = resetIdentifier,
                                newPassword = resetNewPw,
                                confirmPassword = resetConfirmPw,
                                onSaveCredentialsPrompt = savePasswordPrompt
                            )
                        } else {
                            adminViewModel.setLoading(true)
                            GoogleCredentialHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                targetAuth = adminViewModel.getSecondaryAuth(),
                                onAuthSuccess = {
                                    adminViewModel.refreshSecondaryAuthState()
                                    adminViewModel.resetSellerAdminPassword(
                                        emailOrPhone = resetIdentifier,
                                        newPassword = resetNewPw,
                                        confirmPassword = resetConfirmPw,
                                        onSaveCredentialsPrompt = savePasswordPrompt
                                    )
                                },
                                onAuthError = { msg -> adminViewModel.setError(msg) },
                                scope = scope,
                                onAuthCancelled = { adminViewModel.setLoading(false) }
                            )
                        }
                    }
                ) {
                    Text("আপডেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text("বাতিল") }
            }
        )
    }
}
