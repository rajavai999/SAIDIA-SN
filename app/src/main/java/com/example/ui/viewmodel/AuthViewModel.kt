package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PasswordStrength
import com.example.core.ValidationUtils
import com.example.data.model.UserProfile
import com.example.data.repository.PendingRegistration
import com.example.data.repository.UserRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthTab { LOGIN, SIGNUP }

data class AuthUiState(
    val activeTab: AuthTab = AuthTab.LOGIN,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,

    // Login tab
    val loginIdentifier: String = "",
    val loginPassword: String = "",
    val showLoginPassword: Boolean = false,

    // Sign up tab (exact 6 fields order)
    val firstName: String = "",
    val lastName: String = "",
    val signUpEmail: String = "",
    val signUpPhone: String = "",
    val signUpPassword: String = "",
    val confirmPassword: String = "",
    val showSignUpPassword: Boolean = false,
    val showConfirmPassword: Boolean = false,

    // Field errors
    val firstNameError: String? = null,
    val lastNameError: String? = null,
    val signUpEmailError: String? = null,
    val signUpPhoneError: String? = null,
    val signUpPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val passwordStrength: PasswordStrength = PasswordStrength.EMPTY,

    // Pending registration waiting for Google link/auth completion
    val pendingRegistration: PendingRegistration? = null,
    val requiresGoogleLinkForLogin: Boolean = false,
    val syncedProfile: UserProfile? = null
)

class AuthViewModel(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AuthTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                errorMessage = null,
                successMessage = null,
                requiresGoogleLinkForLogin = false
            )
        }
    }

    fun onLoginIdentifierChange(value: String) {
        _uiState.update { it.copy(loginIdentifier = value, errorMessage = null) }
    }

    fun onLoginPasswordChange(value: String) {
        _uiState.update { it.copy(loginPassword = value, errorMessage = null) }
    }

    fun toggleLoginPasswordVisibility() {
        _uiState.update { it.copy(showLoginPassword = !it.showLoginPassword) }
    }

    fun onFirstNameChange(value: String) {
        _uiState.update { it.copy(firstName = value, firstNameError = null, errorMessage = null) }
    }

    fun onLastNameChange(value: String) {
        _uiState.update { it.copy(lastName = value, lastNameError = null, errorMessage = null) }
    }

    fun onSignUpEmailChange(value: String) {
        _uiState.update { it.copy(signUpEmail = value, signUpEmailError = null, errorMessage = null) }
    }

    fun onSignUpPhoneChange(value: String) {
        _uiState.update { it.copy(signUpPhone = value, signUpPhoneError = null, errorMessage = null) }
    }

    fun onSignUpPasswordChange(value: String) {
        val strength = ValidationUtils.evaluatePasswordStrength(value)
        _uiState.update {
            it.copy(
                signUpPassword = value,
                passwordStrength = strength,
                signUpPasswordError = null,
                errorMessage = null
            )
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, errorMessage = null) }
    }

    fun toggleSignUpPasswordVisibility() {
        _uiState.update { it.copy(showSignUpPassword = !it.showSignUpPassword) }
    }

    fun toggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(showConfirmPassword = !it.showConfirmPassword) }
    }

    fun setLoading(loading: Boolean) {
        _uiState.update { it.copy(isLoading = loading) }
    }

    fun setError(message: String?) {
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    /**
     * Validates the 6-field Bengali registration form and prepares PendingRegistration
     * to be bound to the Google Sign-In Firebase account.
     */
    fun validateAndPrepareSignUp(): Boolean {
        val s = _uiState.value
        val result = ValidationUtils.validateSignUp(
            firstName = s.firstName,
            lastName = s.lastName,
            email = s.signUpEmail,
            phone = s.signUpPhone,
            password = s.signUpPassword,
            confirmPassword = s.confirmPassword
        )
        if (!result.isValid) {
            _uiState.update {
                it.copy(
                    firstNameError = result.firstNameError,
                    lastNameError = result.lastNameError,
                    signUpEmailError = result.emailError,
                    signUpPhoneError = result.phoneError,
                    signUpPasswordError = result.passwordError,
                    confirmPasswordError = result.confirmPasswordError,
                    errorMessage = "অনুগ্রহ করে সকল তথ্য সঠিকভাবে পূরণ করুন।"
                )
            }
            return false
        }
        val pending = PendingRegistration(
            firstName = s.firstName.trim(),
            lastName = s.lastName.trim(),
            email = s.signUpEmail.trim(),
            phone = ValidationUtils.normalizeBangladeshPhone(s.signUpPhone),
            password = s.signUpPassword
        )
        _uiState.update {
            it.copy(
                pendingRegistration = pending,
                isLoading = true,
                errorMessage = null
            )
        }
        return true
    }

    /**
     * Validates Email/Phone + Password input on the Login tab before triggering
     * Google Credential verification (since Email/Password provider requires manual console enablement).
     */
    fun validateLoginInput(): Boolean {
        val s = _uiState.value
        val id = s.loginIdentifier.trim()
        if (id.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "ইমেইল অথবা মোবাইল নাম্বার লিখুন।") }
            return false
        }
        val isEmail = id.contains("@")
        if (isEmail && !ValidationUtils.isValidEmail(id)) {
            _uiState.update { it.copy(errorMessage = "সঠিক ইমেইল ঠিকানা লিখুন।") }
            return false
        }
        if (!isEmail && !ValidationUtils.isValidBangladeshPhone(id)) {
            _uiState.update { it.copy(errorMessage = "সঠিক বাংলাদেশি মোবাইল নাম্বার লিখুন (01XXXXXXXXX)।") }
            return false
        }
        if (s.loginPassword.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "পাসওয়ার্ড লিখুন।") }
            return false
        }
        _uiState.update {
            it.copy(
                isLoading = true,
                requiresGoogleLinkForLogin = true,
                errorMessage = null
            )
        }
        return true
    }

    fun onGoogleFirebaseAuthenticated(user: FirebaseUser, onComplete: () -> Unit) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            if (state.requiresGoogleLinkForLogin) {
                val verifyRes = userRepository.verifyUserLoginWithSignedInAccount(
                    emailOrPhone = state.loginIdentifier,
                    password = state.loginPassword
                )
                if (verifyRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            requiresGoogleLinkForLogin = false,
                            errorMessage = verifyRes.exceptionOrNull()?.message ?: "লগইন ব্যর্থ হয়েছে।"
                        )
                    }
                    return@launch
                }
            }

            val syncRes = userRepository.syncGoogleUserProfile(user, state.pendingRegistration)
            if (syncRes.isSuccess) {
                if (state.pendingRegistration != null && !user.isEmailVerified) {
                    userRepository.sendEmailVerification()
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        pendingRegistration = null,
                        requiresGoogleLinkForLogin = false,
                        syncedProfile = syncRes.getOrNull(),
                        successMessage = "সফলভাবে লগইন সম্পন্ন হয়েছে!"
                    )
                }
                onComplete()
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        pendingRegistration = null,
                        requiresGoogleLinkForLogin = false,
                        errorMessage = syncRes.exceptionOrNull()?.message ?: "প্রোফাইল সংরক্ষণ করা যায়নি।"
                    )
                }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val res = userRepository.sendPasswordResetEmail(email)
            _uiState.update {
                if (res.isSuccess) {
                    it.copy(
                        isLoading = false,
                        successMessage = "পাসওয়ার্ড রিসেট লিংক আপনার ইমেইলে পাঠানো হয়েছে।"
                    )
                } else {
                    it.copy(
                        isLoading = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage
                            ?: "পাসওয়ার্ড রিসেট ইমেইল পাঠানো যায়নি।"
                    )
                }
            }
        }
    }

    fun sendVerificationEmail() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = userRepository.sendEmailVerification()
            _uiState.update {
                if (res.isSuccess) {
                    it.copy(isLoading = false, successMessage = "ভেরিফিকেশন ইমেইল পাঠানো হয়েছে। ইনবক্স দেখুন।")
                } else {
                    it.copy(
                        isLoading = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage
                            ?: "ভেরিফিকেশন ইমেইল পাঠানো যায়নি।"
                    )
                }
            }
        }
    }

    fun reloadVerificationStatus(onVerified: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = userRepository.reloadEmailVerificationStatus()
            if (res.getOrDefault(false)) {
                _uiState.update {
                    it.copy(isLoading = false, successMessage = "ইমেইল সফলভাবে ভেরিফাই হয়েছে!")
                }
                onVerified()
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "ইমেইল এখনো ভেরিফাই হয়নি। অনুগ্রহ করে ইমেইলের লিংকে ক্লিক করে আবার চেষ্টা করুন।"
                    )
                }
            }
        }
    }
}
