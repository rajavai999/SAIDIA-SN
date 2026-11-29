package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.firebase.GoogleCredentialHelper
import com.example.data.repository.AdminRepository
import com.example.data.repository.StorefrontRepository
import com.example.data.repository.UserRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EmailVerificationScreen
import com.example.ui.screens.MainShopShell
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.SaidiaAdminTheme
import com.example.ui.theme.SaidiaSnTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.StorefrontViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SaidiaSnTheme {
                SaidiaSnAppRoot()
            }
        }
    }
}

@Composable
fun SaidiaSnAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var showAdminPortal by rememberSaveable { mutableStateOf(false) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var emailVerifiedFlag by remember { mutableStateOf(Firebase.auth.currentUser?.isEmailVerified == true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            emailVerifiedFlag = auth.currentUser?.isEmailVerified == true
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AuthViewModel(UserRepository(db))
            }
        }
    )

    // AdminViewModel lives outside key(uid) so User sign-in/out & Admin login/out remain 100% independent
    val adminViewModel: AdminViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                AdminViewModel(AdminRepository(app))
            }
        }
    )
    val adminSessionState by adminViewModel.sessionState.collectAsStateWithLifecycle()

    if (showSplash) {
        LaunchedEffect(Unit) {
            GoogleCredentialHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { user ->
                    currentUser = user
                    emailVerifiedFlag = user.isEmailVerified
                    authViewModel.onGoogleFirebaseAuthenticated(user) {}
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    if (showAdminPortal) {
        SaidiaAdminTheme {
            if (adminSessionState.isAdminAuthenticated) {
                AdminDashboardScreen(
                    adminViewModel = adminViewModel,
                    isNormalUserSignedIn = currentUser != null,
                    onReturnToApp = { showAdminPortal = false },
                    onAdminLoggedOut = { showAdminPortal = false }
                )
            } else {
                AdminLoginScreen(
                    adminViewModel = adminViewModel,
                    isNormalUserSignedIn = currentUser != null,
                    onBack = {
                        adminViewModel.resetSecurityGate()
                        showAdminPortal = false
                    }
                )
            }
        }
        return
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            authViewModel = authViewModel,
            onAuthenticated = {
                currentUser = Firebase.auth.currentUser
                emailVerifiedFlag = Firebase.auth.currentUser?.isEmailVerified == true
            },
            onOpenAdminLogin = {
                if (!adminSessionState.isAdminAuthenticated) {
                    adminViewModel.resetSecurityGate()
                }
                showAdminPortal = true
            }
        )
    } else if (!emailVerifiedFlag) {
        EmailVerificationScreen(
            email = user.email ?: "",
            authViewModel = authViewModel,
            onVerified = { emailVerifiedFlag = true },
            onSignOut = {
                GoogleCredentialHelper.signOutUser(credentialManager, scope) {
                    currentUser = null
                    emailVerifiedFlag = false
                }
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val storefrontViewModel: StorefrontViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        StorefrontViewModel(
                            currentUserId = uid,
                            userRepository = UserRepository(db),
                            storefrontRepository = StorefrontRepository(db)
                        )
                    }
                }
            )
            MainShopShell(
                viewModel = storefrontViewModel,
                onSignOut = {
                    GoogleCredentialHelper.signOutUser(credentialManager, scope) {
                        currentUser = null
                        emailVerifiedFlag = false
                    }
                },
                onOpenAdminLogin = {
                    if (!adminSessionState.isAdminAuthenticated) {
                        adminViewModel.resetSecurityGate()
                    }
                    showAdminPortal = true
                }
            )
        }
    }
}
