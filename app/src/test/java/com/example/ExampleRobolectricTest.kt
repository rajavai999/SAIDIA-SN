package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.firebase.FirebaseSecondaryAppManager
import com.example.data.repository.AdminRepository
import com.example.data.repository.UserRepository
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.SaidiaAdminTheme
import com.example.ui.theme.SaidiaSnTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
    }

    @Test
    fun `app name matches SAIDIA SN`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("SAIDIA SN", appName)
    }

    @Test
    fun `auth screen renders dark luxury login, visible placeholders, 6 signup fields, eye toggles, and AD PN`() {
        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        val authVm = AuthViewModel(UserRepository(db))
        var adminOpened = false

        composeTestRule.setContent {
            SaidiaSnTheme {
                AuthScreen(
                    authViewModel = authVm,
                    onAuthenticated = {},
                    onOpenAdminLogin = { adminOpened = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Verify Top Brand & Login controls + always-visible placeholders
        composeTestRule.onNodeWithText("Your Shopping, Your Choice.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Welcome Back!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_login").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_signup").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_identifier_input").assertIsDisplayed()
        composeTestRule.onNodeWithText("আপনার Gmail অথবা মোবাইল নাম্বার লিখুন").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_password_input").assertIsDisplayed()
        composeTestRule.onNodeWithText("আপনার পাসওয়ার্ড লিখুন").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_password_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("forgot_password_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_submit_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ad_pn_button").performScrollTo().assertIsDisplayed()

        // Switch to Sign Up tab and verify all 6 fields + separate eye toggles
        composeTestRule.onNodeWithTag("tab_signup").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create Account").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_first_name").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_last_name").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_email").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_phone").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_password").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_password_toggle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_confirm_password").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_confirm_password_toggle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_submit_button").performScrollTo().assertIsDisplayed()

        // Verify typing works into fields
        composeTestRule.onNodeWithTag("signup_first_name").performScrollTo().performTextInput("Rahim")
        composeTestRule.waitForIdle()

        // Tap AD PN secret button
        composeTestRule.onNodeWithTag("ad_pn_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, adminOpened)
    }

    @Test
    fun `admin portal enforces 812921 security code before showing login and secondary app is isolated`() {
        val secondaryAuth = FirebaseSecondaryAppManager.getAdminAuth(context)
        val primaryApp = FirebaseApp.getInstance()
        assertNotEquals(primaryApp.name, secondaryAuth.app.name)

        val adminVm = AdminViewModel(AdminRepository(context))

        composeTestRule.setContent {
            SaidiaAdminTheme {
                AdminLoginScreen(
                    adminViewModel = adminVm,
                    isNormalUserSignedIn = true,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_security_code_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_security_code_input").performTextInput("000000")
        composeTestRule.onNodeWithTag("admin_security_unlock_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("সিকিউরিটি কোড সঠিক নয়। অনুগ্রহ করে সঠিক কোড দিন।").assertIsDisplayed()
    }
}
